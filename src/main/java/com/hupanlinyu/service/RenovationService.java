package com.hupanlinyu.service;

import com.hupanlinyu.dao.OwnerDao;
import com.hupanlinyu.dao.RenovationDao;
import com.hupanlinyu.model.Owner;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.Ctx;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 装修备案业务（v9 小区综合治理）。
 *
 * <p>流程：业主提交备案（待审核 status=0）→ 后勤审核：通过（施工中 status=1）/ 驳回（status=3）
 * → 施工中完工验收（已完工 status=2）。施工中且 end_date 早于今天的备案标记为逾期（DAO 计算）。</p>
 *
 * <p>数据范围：owner 只能查询本人、提交本人备案（忽略传入的 ownerId，取登录账号绑定的业主档案）；
 * 管理类操作仅 logistics / sysadmin（由 Servlet 鉴权），列表/统计按当前小区收窄。</p>
 */
public class RenovationService {

    private static final Logger log = LoggerFactory.getLogger(RenovationService.class);

    private static final DateTimeFormatter APPLY_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter APPLY_TS = DateTimeFormatter.ofPattern("HHmmssSSS");
    private static final String BIZ_TYPE = "renovation";
    private static final BigDecimal MAX_DEPOSIT = new BigDecimal("99999999.99");

    private final RenovationDao dao = new RenovationDao();
    private final OwnerDao ownerDao = new OwnerDao();
    private final MessageService messageService = new MessageService();

    // ==================== 查询 ====================

    /**
     * 备案列表：admin 全部（按当前小区范围），owner 仅本人。
     * 筛选：status（0/1/2/3，另兼容 overdue=仅逾期）、building（楼栋编码）、keyword（模糊）。
     */
    public List<Map<String, Object>> list(String status, String building, String keyword) {
        try {
            Integer ownerIdFilter = null;
            if (Constants.ROLE_OWNER.equals(Ctx.role())) {
                Owner me = ownerDao.findByUserId(Ctx.userId() == null ? -1 : Ctx.userId());
                if (me == null) {
                    // 账号未绑定业主档案：不暴露任何数据
                    return new ArrayList<>();
                }
                ownerIdFilter = me.id;
            }
            String st = trim(status);
            if (st.isEmpty()) {
                st = null;
            }
            String b = trim(building);
            if (!b.isEmpty()) {
                b = b.toUpperCase(Locale.ROOT);
            } else {
                b = null;
            }
            String kw = trim(keyword);
            if (kw.isEmpty()) {
                kw = null;
            }
            return dao.list(st, b, kw, ownerIdFilter);
        } catch (SQLException e) {
            log.error("装修备案列表查询失败", e);
            throw new BizException(500, "装修备案查询失败，请稍后重试");
        }
    }

    /** 管理端概览：总数 / 待审核 / 施工中 / 已完工 / 已驳回 / 逾期。 */
    public Map<String, Object> overview() {
        try {
            Map<String, Object> data = dao.overview();
            if (data == null) {
                data = new LinkedHashMap<>();
            }
            for (String key : new String[]{"total", "pending", "doing", "done", "rejected", "overdue"}) {
                if (!data.containsKey(key)) {
                    data.put(key, 0);
                }
            }
            return data;
        } catch (SQLException e) {
            log.error("装修备案概览统计失败", e);
            throw new BizException(500, "装修备案统计失败，请稍后重试");
        }
    }

    // ==================== 提交备案 ====================

    /**
     * 提交装修备案。
     * <ul>
     *   <li>owner：忽略传入 ownerId，强制取当前登录账号绑定的业主档案；</li>
     *   <li>logistics / sysadmin：必须传 ownerId 并校验业主档案存在。</li>
     * </ul>
     * 必填：company、content、startDate、endDate；startDate &lt;= endDate；deposit 缺省 0。
     * 生成唯一备案编号，状态固定为 0（待审核）。
     */
    public Map<String, Object> save(Integer ownerId, String companyRaw, String contentRaw,
                                    String startDateRaw, String endDateRaw, String depositRaw, String phoneRaw) {
        try {
            boolean isOwner = Constants.ROLE_OWNER.equals(Ctx.role());
            int oid;
            String ownerName;
            String building;
            String room;
            String defaultPhone;
            int communityId;

            if (isOwner) {
                Owner me = ownerDao.findByUserId(Ctx.userId() == null ? -1 : Ctx.userId());
                if (me == null) {
                    throw new BizException(400, "未找到您的业主档案，请联系物业服务中心");
                }
                oid = me.id;
                ownerName = nvl(me.name);
                building = nvl(me.building);
                room = nvl(me.room);
                defaultPhone = nvl(me.phone);
                Integer cid = dao.findOwnerCommunityId(me.id);
                communityId = cid == null || cid <= 0 ? Ctx.communityId() : cid;
            } else {
                if (ownerId == null || ownerId <= 0) {
                    throw new BizException(400, "请选择业主");
                }
                Map<String, Object> owner = dao.findOwner(ownerId);
                if (owner == null) {
                    throw new BizException(400, "所选业主不存在");
                }
                oid = asInt(owner.get("id"), ownerId);
                ownerName = str(owner.get("name"));
                building = str(owner.get("building"));
                room = str(owner.get("room"));
                defaultPhone = str(owner.get("phone"));
                int ownerCommunity = asInt(owner.get("communityId"), Ctx.communityId());
                communityId = ownerCommunity > 0 ? ownerCommunity : Ctx.communityId();
            }

            String company = trim(companyRaw);
            if (company.isEmpty()) {
                throw new BizException(400, "请填写装修公司");
            }
            maxLen(company, 100, "装修公司");

            String content = trim(contentRaw);
            if (content.isEmpty()) {
                throw new BizException(400, "请填写装修内容");
            }
            maxLen(content, 500, "装修内容");

            LocalDate start = parseDate(startDateRaw, "开工日期");
            LocalDate end = parseDate(endDateRaw, "完工日期");
            if (end.isBefore(start)) {
                throw new BizException(400, "完工日期不能早于开工日期");
            }

            BigDecimal deposit = parseDeposit(depositRaw);

            String phone = trim(phoneRaw);
            if (phone.isEmpty()) {
                phone = trim(defaultPhone);
            }
            maxLen(phone, 20, "联系电话");

            // 唯一编号：RE-yyyyMMdd-001 递增；并发撞号由唯一键兜底并重试
            for (int attempt = 0; attempt < 5; attempt++) {
                String applyNo = nextApplyNo();
                try {
                    int id = dao.insert(applyNo, oid, ownerName, building, room, phone, company, content,
                            start.toString(), end.toString(), deposit, communityId);
                    if (id <= 0) {
                        throw new BizException(500, "装修备案保存失败，请稍后重试");
                    }
                    Map<String, Object> saved = dao.findById(id);
                    if (saved == null) {
                        throw new BizException(500, "装修备案保存失败，请稍后重试");
                    }
                    return saved;
                } catch (SQLException e) {
                    if (attempt < 4 && isDuplicateKey(e)) {
                        continue;
                    }
                    throw e;
                }
            }
            throw new BizException(500, "备案编号生成失败，请稍后重试");
        } catch (SQLException e) {
            log.error("装修备案提交失败", e);
            throw new BizException(500, "装修备案提交失败，请稍后重试");
        }
    }

    // ==================== 审核 ====================

    /**
     * 审核装修备案（仅待审核可操作）。
     * action=approve → 施工中(1)；action=reject → 已驳回(3)，驳回时 note 必填。
     * 记录审核人、审核时间、审核说明，并向业主发送站内消息（bizType=renovation, bizId=备案 id）。
     * 返回更新后的备案记录（附带 message 字段）。
     */
    public Map<String, Object> review(int id, String action, String noteRaw) {
        if (id <= 0) {
            throw new BizException(400, "缺少装修备案编号");
        }
        String act = trim(action).toLowerCase(Locale.ROOT);
        if (!"approve".equals(act) && !"reject".equals(act)) {
            throw new BizException(400, "审核动作不正确，仅支持 approve / reject");
        }
        String note = trim(noteRaw);
        maxLen(note, 500, "审核说明");
        if ("reject".equals(act) && note.isEmpty()) {
            throw new BizException(400, "驳回时必须填写驳回说明");
        }
        try {
            Map<String, Object> rec = dao.findById(id);
            if (rec == null) {
                throw new BizException(404, "装修备案不存在");
            }
            if (asInt(rec.get("status"), -1) != 0) {
                throw new BizException(409, "该装修备案已审核，请勿重复操作");
            }
            int newStatus = "approve".equals(act) ? 1 : 3;
            String reviewer = nvl(Ctx.name());
            int rows = dao.updateReview(id, newStatus, reviewer, note);
            if (rows == 0) {
                throw new BizException(409, "该装修备案状态已变更，请刷新后重试");
            }

            String applyNo = str(rec.get("applyNo"));
            String company = str(rec.get("company"));
            String title;
            StringBuilder content = new StringBuilder();
            content.append("您提交的装修备案（").append(applyNo).append("，").append(company).append("）");
            if (newStatus == 1) {
                title = "装修备案审核通过";
                content.append("已审核通过，施工工期 ").append(str(rec.get("startDate")))
                        .append(" 至 ").append(str(rec.get("endDate"))).append("。");
                content.append(note.isEmpty()
                        ? "请按备案内容文明施工，并遵守小区装修管理规定。"
                        : "审核说明：" + note);
            } else {
                title = "装修备案未通过审核";
                content.append("未通过审核。驳回原因：").append(note)
                        .append("。请根据审核说明调整后重新提交申请。");
            }
            notifyOwner(asInt(rec.get("ownerId"), 0), id, title, content.toString());

            Map<String, Object> updated = dao.findById(id);
            if (updated == null) {
                throw new BizException(404, "装修备案不存在");
            }
            updated.put("message", newStatus == 1 ? "审核通过" : "已驳回");
            return updated;
        } catch (SQLException e) {
            log.error("装修备案审核失败 id={}", id, e);
            throw new BizException(500, "装修备案审核失败，请稍后重试");
        }
    }

    // ==================== 完工验收 ====================

    /**
     * 完工验收（仅施工中可操作）：status 1→2，记录 finished_at，追加验收说明到 review_note。
     * 完成后向业主发送站内消息。返回更新后的备案记录（附带 message 字段）。
     */
    public Map<String, Object> finish(int id, String noteRaw) {
        if (id <= 0) {
            throw new BizException(400, "缺少装修备案编号");
        }
        String note = trim(noteRaw);
        maxLen(note, 500, "验收说明");
        try {
            Map<String, Object> rec = dao.findById(id);
            if (rec == null) {
                throw new BizException(404, "装修备案不存在");
            }
            int st = asInt(rec.get("status"), -1);
            if (st != 1) {
                if (st == 2) {
                    throw new BizException(409, "该装修备案已完工验收，请勿重复操作");
                }
                throw new BizException(409, "仅施工中的装修备案可以完工验收");
            }

            String oldNote = str(rec.get("reviewNote"));
            String mergedNote = oldNote;
            if (!note.isEmpty()) {
                mergedNote = oldNote.isEmpty() ? "完工验收：" + note : oldNote + "；完工验收：" + note;
                if (mergedNote.length() > 500) {
                    mergedNote = mergedNote.substring(0, 500);
                }
            }
            int rows = dao.updateFinish(id, mergedNote);
            if (rows == 0) {
                throw new BizException(409, "该装修备案状态已变更，请刷新后重试");
            }

            String content = "您提交的装修备案（" + str(rec.get("applyNo")) + "，"
                    + str(rec.get("company")) + "）已完成完工验收。"
                    + (note.isEmpty() ? "感谢您的配合，请按物业要求办理押金退还等后续手续。"
                    : "验收说明：" + note);
            notifyOwner(asInt(rec.get("ownerId"), 0), id, "装修备案完工验收完成", content);

            Map<String, Object> updated = dao.findById(id);
            if (updated == null) {
                throw new BizException(404, "装修备案不存在");
            }
            updated.put("message", "完工验收完成");
            return updated;
        } catch (SQLException e) {
            log.error("装修备案完工验收失败 id={}", id, e);
            throw new BizException(500, "装修备案完工验收失败，请稍后重试");
        }
    }

    // ==================== 删除 ====================

    /** 删除备案（管理端，按当前小区范围）；返回提示信息。 */
    public Map<String, Object> delete(int id) {
        if (id <= 0) {
            throw new BizException(400, "缺少装修备案编号");
        }
        try {
            int rows = dao.delete(id);
            if (rows == 0) {
                throw new BizException(404, "装修备案不存在");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("message", "已删除装修备案");
            return result;
        } catch (SQLException e) {
            log.error("装修备案删除失败 id={}", id, e);
            throw new BizException(500, "装修备案删除失败，请稍后重试");
        }
    }

    // ==================== 私有工具 ====================

    /** 生成当日递增的唯一备案编号：RE-yyyyMMdd-001；999 个用尽后改用时间戳 + 随机数。 */
    private String nextApplyNo() throws SQLException {
        String date = LocalDate.now().format(APPLY_DATE);
        String prefix = "RE-" + date + "-";
        for (int i = 1; i <= 999; i++) {
            String no = prefix + String.format("%03d", i);
            if (!dao.applyNoExists(no)) {
                return no;
            }
        }
        String ts = LocalDateTime.now().format(APPLY_TS);
        for (int i = 0; i < 20; i++) {
            String no = prefix + ts + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
            if (!dao.applyNoExists(no)) {
                return no;
            }
        }
        throw new BizException(500, "备案编号生成失败，请稍后重试");
    }

    /** 业主站内消息通知：失败不影响主流程（仅记录日志）。 */
    private void notifyOwner(int ownerId, int bizId, String title, String content) {
        try {
            if (ownerId <= 0) {
                return;
            }
            Owner owner = ownerDao.findById(ownerId);
            if (owner == null || owner.userId == null || owner.userId <= 0) {
                return;
            }
            messageService.notifyUser(owner.userId, Constants.ROLE_OWNER, Constants.MSG_SYSTEM,
                    clip(title, 100), clip(content, 500), BIZ_TYPE, bizId);
        } catch (Exception e) {
            log.warn("装修备案站内消息发送失败 ownerId={} bizId={}", ownerId, bizId, e);
        }
    }

    private static LocalDate parseDate(String raw, String label) {
        String s = trim(raw);
        if (s.isEmpty()) {
            throw new BizException(400, "请选择" + label);
        }
        try {
            return LocalDate.parse(s);
        } catch (Exception e) {
            throw new BizException(400, label + "格式不正确，应为 yyyy-MM-dd");
        }
    }

    private static BigDecimal parseDeposit(String raw) {
        String s = trim(raw);
        if (s.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal value;
        try {
            value = new BigDecimal(s);
        } catch (Exception e) {
            throw new BizException(400, "押金格式不正确，请输入不小于 0 的数字");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(400, "押金不能为负数");
        }
        if (value.compareTo(MAX_DEPOSIT) > 0) {
            throw new BizException(400, "押金金额不能超过 99999999.99 元");
        }
        try {
            return value.setScale(2, RoundingMode.HALF_UP);
        } catch (ArithmeticException e) {
            throw new BizException(400, "押金格式不正确，请输入不小于 0 的数字");
        }
    }

    private static boolean isDuplicateKey(SQLException e) {
        if (e instanceof SQLIntegrityConstraintViolationException) {
            return true;
        }
        String msg = e.getMessage();
        return msg != null && msg.toLowerCase(Locale.ROOT).contains("duplicate entry");
    }

    private static void maxLen(String value, int max, String label) {
        if (value != null && value.length() > max) {
            throw new BizException(400, label + "不能超过 " + max + " 个字符");
        }
    }

    private static String clip(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static int asInt(Object o, int def) {
        if (o instanceof Number) {
            return ((Number) o).intValue();
        }
        if (o != null) {
            try {
                return Integer.parseInt(String.valueOf(o).trim());
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        return def;
    }
}
