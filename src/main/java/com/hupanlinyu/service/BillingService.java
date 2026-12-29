package com.hupanlinyu.service;

import com.hupanlinyu.dao.BillingDao;
import com.hupanlinyu.dao.OwnerDao;
import com.hupanlinyu.model.Owner;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.Ctx;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 物业收费业务（v9）：账单总览/列表、收费标准、业主下拉、新增账单、批量生成物业费、缴费/收款、批量催缴。
 *
 * 口径：
 * - 逾期 = status=0 且 due_date &lt; CURDATE()（已缴账单即使过了应缴日也不算逾期）；
 * - 已收 = status=1 的 paid_amount 合计；欠费 = status=0 的 amount 合计；收缴率 = round(已收/应收*100)；
 * - 本期 = 当前数据中的最新账期（period 倒序第一条），无数据时回退到系统当前自然月；
 * - 生成物业费金额 = ROUND(area*1.8, 2)，应缴日 = 该账期最后一天；同业主+费用类型+账期已存在则跳过。
 */
public class BillingService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BillingService.class);

    private static final BigDecimal PROPERTY_RATE = new BigDecimal("1.8");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999.99");
    private static final DateTimeFormatter BILL_TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter BILL_TS_MS = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final BillingDao dao = new BillingDao();
    private final OwnerDao ownerDao = new OwnerDao();
    private final MessageService messageService = new MessageService();

    // ==================== 查询 ====================

    /** 管理端收费总览。 */
    public Map<String, Object> overview() {
        try {
            Map<String, Object> totals = dao.totals();
            if (totals == null) {
                totals = new LinkedHashMap<>();
            }
            List<String> periods = dao.listPeriods();
            String currentPeriod = periods.isEmpty() ? YearMonth.now().toString() : periods.get(0);
            Map<String, Object> cur = dao.periodSummary(currentPeriod);

            double totalAmount = round2(number(totals.get("totalAmount")));
            double paidAmount = round2(number(totals.get("paidAmount")));

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("totalAmount", totalAmount);
            out.put("paidAmount", paidAmount);
            out.put("unpaidAmount", round2(number(totals.get("unpaidAmount"))));
            out.put("overdueAmount", round2(number(totals.get("overdueAmount"))));
            out.put("billCount", intOf(totals.get("billCount")));
            out.put("paidCount", intOf(totals.get("paidCount")));
            out.put("unpaidCount", intOf(totals.get("unpaidCount")));
            out.put("overdueCount", intOf(totals.get("overdueCount")));
            out.put("collectionRate", totalAmount <= 0d ? 0 : (int) Math.round(paidAmount * 100d / totalAmount));
            out.put("currentPeriod", currentPeriod);
            out.put("currentPeriodAmount", cur == null ? 0d : round2(number(cur.get("amount"))));
            out.put("currentPeriodPaid", cur == null ? 0d : round2(number(cur.get("paid"))));
            out.put("periods", periods);
            out.put("byType", dao.byType());
            return out;
        } catch (SQLException e) {
            log.error("物业收费总览统计失败", e);
            throw new BizException(500, "收费统计加载失败");
        }
    }

    /**
     * 账单分页列表。admin（logistics/sysadmin）看全部；owner 强制只返回本人名下账单
     * （按 owner.user_id = Ctx.userId() 得到 owner.id，忽略前端任何越权过滤企图）。
     */
    public Map<String, Object> list(String status, String feeType, String period, String building,
                                    String keyword, int page, int pageSize) {
        int pageNo = Math.max(1, page);
        int size = pageSize <= 0 ? 10 : Math.min(pageSize, 100);
        Integer ownerId = null;
        if (Constants.ROLE_OWNER.equals(Ctx.role())) {
            Integer userId = Ctx.userId();
            if (userId == null) {
                throw new BizException(401, "未登录或登录已过期");
            }
            try {
                Owner me = ownerDao.findByUserId(userId);
                if (me == null || me.id == null) {
                    return emptyPage(pageNo, size);
                }
                ownerId = me.id;
            } catch (SQLException e) {
                log.error("物业收费列表：查询当前业主档案失败 userId={}", userId, e);
                throw new BizException(500, "账单查询失败");
            }
        }
        try {
            return dao.listBills(trim(status), trim(feeType), trim(period), trim(building), trim(keyword),
                    ownerId, pageNo, size);
        } catch (SQLException e) {
            log.error("物业收费账单列表查询失败", e);
            throw new BizException(500, "账单查询失败");
        }
    }

    /** 启用的收费标准（owner / admin 均可）。 */
    public List<Map<String, Object>> standards() {
        try {
            return dao.listStandards();
        } catch (SQLException e) {
            log.error("收费标准查询失败", e);
            throw new BizException(500, "收费标准加载失败");
        }
    }

    /** 业主下拉（admin，供新增账单）。 */
    public List<Map<String, Object>> owners() {
        try {
            return dao.listOwnersForSelect();
        } catch (SQLException e) {
            log.error("收费业主下拉查询失败", e);
            throw new BizException(500, "业主列表加载失败");
        }
    }

    // ==================== 新增账单 ====================

    /**
     * 单项新增账单（admin）。字段：ownerId / feeType / period / amount / dueDate / remark?。
     * 校验顺序：必填/格式/金额 → 业主存在 → 同业主+费用类型+账期查重(409) → 自动生成账单编号 → 插入。
     */
    public Map<String, Object> save(int ownerId, String feeTypeRaw, String periodRaw, String amountRaw,
                                    String dueDateRaw, String remarkRaw) {
        if (ownerId <= 0) {
            throw new BizException(400, "请选择业主");
        }
        String feeType = normalizeFeeType(feeTypeRaw);
        String period = normalizePeriod(periodRaw);
        BigDecimal amount = parseAmount(amountRaw);
        String dueDate = normalizeDate(dueDateRaw);
        String remark = remarkRaw == null ? "" : remarkRaw.trim();
        if (remark.length() > 200) {
            throw new BizException(400, "备注不能超过 200 个字符");
        }
        try {
            Map<String, Object> owner = dao.findOwnerById(ownerId);
            if (owner == null) {
                throw new BizException(404, "业主不存在，请重新选择");
            }
            if (dao.existsBill(ownerId, feeType, period)) {
                throw new BizException(409, "该业主该费用类型在该账期的账单已存在，请勿重复添加");
            }
            String billNo = nextBillNo();
            int communityId = intOf(owner.get("communityId"));
            if (communityId <= 0) {
                communityId = Ctx.communityId();
            }
            int id = dao.insertBill(billNo, ownerId, asStr(owner.get("name")), asStr(owner.get("building")),
                    asStr(owner.get("room")), feeType, period, amount, dueDate, remark, communityId);
            if (id <= 0) {
                throw new BizException(500, "账单保存失败，请稍后重试");
            }
            Map<String, Object> created = dao.findBillById(id);
            if (created == null) {
                throw new BizException(500, "账单保存失败，请稍后重试");
            }
            return created;
        } catch (SQLException e) {
            log.error("新增物业账单失败 ownerId={} feeType={} period={}", ownerId, feeType, period, e);
            throw new BizException(500, "账单保存失败，请稍后重试");
        }
    }

    // ==================== 批量生成物业费 ====================

    /**
     * 为当前小区范围内所有在住业主生成指定账期的物业费账单：
     * 金额 = ROUND(area*1.8,2)；同业主+费用类型+账期已存在则跳过。
     */
    public Map<String, Object> generate(String periodRaw, String feeTypeRaw) {
        String period = normalizePeriod(periodRaw);
        String feeType = hasText(feeTypeRaw) ? feeTypeRaw.trim() : "物业费";
        if (!"物业费".equals(feeType)) {
            throw new BizException(400, "生成账单仅支持物业费");
        }
        String dueDate;
        try {
            dueDate = YearMonth.parse(period).atEndOfMonth().toString();
        } catch (DateTimeParseException e) {
            throw new BizException(400, "账期格式不正确，应为 yyyy-MM");
        }
        String remark = "物业费 · 按建筑面积 1.8 元/㎡·月";
        try {
            List<Map<String, Object>> owners = dao.listOwnersForGenerate();
            int created = 0;
            int skipped = 0;
            for (Map<String, Object> owner : owners) {
                int ownerId = intOf(owner.get("id"));
                if (ownerId <= 0) {
                    skipped++;
                    continue;
                }
                if (dao.existsBill(ownerId, feeType, period)) {
                    skipped++;
                    continue;
                }
                BigDecimal area = owner.get("area") instanceof BigDecimal
                        ? (BigDecimal) owner.get("area") : BigDecimal.ZERO;
                BigDecimal amount = area.multiply(PROPERTY_RATE).setScale(2, RoundingMode.HALF_UP);
                if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                    skipped++;
                    continue;
                }
                int communityId = intOf(owner.get("communityId"));
                if (communityId <= 0) {
                    communityId = Ctx.communityId();
                }
                String billNo = nextBillNo();
                dao.insertBill(billNo, ownerId, asStr(owner.get("name")), asStr(owner.get("building")),
                        asStr(owner.get("room")), feeType, period, amount, dueDate, remark, communityId);
                created++;
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("created", created);
            out.put("skipped", skipped);
            out.put("period", period);
            out.put("feeType", feeType);
            return out;
        } catch (SQLException e) {
            log.error("批量生成物业费失败 period={}", period, e);
            throw new BizException(500, "生成账单失败，请稍后重试");
        }
    }

    // ==================== 缴费 / 收款 ====================

    /**
     * 缴费：owner 仅可缴本人账单（admin 任意，但受当前小区范围约束）；仅 status=0 可缴，已缴返回 409。
     * 缺省收费方式：owner → 微信，admin → 物业前台。
     */
    public Map<String, Object> pay(int id, String methodRaw) {
        if (id <= 0) {
            throw new BizException(400, "缺少账单编号");
        }
        String role = Ctx.role();
        boolean isOwner = Constants.ROLE_OWNER.equals(role);
        try {
            Map<String, Object> bill = dao.findBillById(id);
            if (bill == null) {
                throw new BizException(404, "账单不存在");
            }
            int billCommunityId = intOf(bill.get("communityId"));
            if (!Ctx.allCommunity() && billCommunityId != Ctx.communityId()) {
                throw new BizException(404, "账单不存在");
            }
            if (isOwner) {
                Integer userId = Ctx.userId();
                if (userId == null) {
                    throw new BizException(401, "未登录或登录已过期");
                }
                Owner me = ownerDao.findByUserId(userId);
                if (me == null || me.id == null) {
                    throw new BizException(403, "未找到您的业主档案，请联系物业服务中心");
                }
                if (me.id != intOf(bill.get("ownerId"))) {
                    throw new BizException(403, "无权操作他人账单");
                }
            }
            if (intOf(bill.get("status")) == 1) {
                throw new BizException(409, "该账单已缴清，请勿重复缴费");
            }
            String method = hasText(methodRaw) ? methodRaw.trim() : (isOwner ? "微信" : "物业前台");
            if (method.length() > 20) {
                throw new BizException(400, "收费方式不能超过 20 个字符");
            }
            int affected = dao.markPaid(id, method);
            if (affected == 0) {
                throw new BizException(409, "账单状态已变化，请刷新后重试");
            }
            Map<String, Object> updated = dao.findBillById(id);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("message", isOwner ? "缴费成功" : "收款成功");
            out.put("bill", updated == null ? bill : updated);
            return out;
        } catch (SQLException e) {
            log.error("物业账单缴费失败 id={}", id, e);
            throw new BizException(500, "缴费失败，请稍后重试");
        }
    }

    // ==================== 批量催缴 ====================

    /**
     * 批量催缴（admin）：ids 为空/不传 → 当前小区范围内全部待缴账单；否则仅提醒指定且仍待缴的账单。
     * 通过 MessageService.notifyUser 给业主（owner.user_id）发站内消息；返回提醒笔数与金额合计。
     */
    public Map<String, Object> remind(List<Integer> ids) {
        try {
            List<Map<String, Object>> bills = (ids == null || ids.isEmpty())
                    ? dao.listUnpaidBills() : dao.listUnpaidBillsByIds(ids);
            int count = 0;
            BigDecimal amountSum = BigDecimal.ZERO;
            for (Map<String, Object> bill : bills) {
                int ownerId = intOf(bill.get("ownerId"));
                if (ownerId <= 0) {
                    continue;
                }
                Map<String, Object> owner = dao.findOwnerById(ownerId);
                if (owner == null) {
                    continue;
                }
                int userId = intOf(owner.get("userId"));
                if (userId <= 0) {
                    continue;
                }
                BigDecimal amount = moneyOf(bill.get("amount"));
                boolean overdue = Boolean.TRUE.equals(bill.get("overdue"));
                String ownerName = asStr(owner.get("name"));
                String dueDate = bill.get("dueDate") == null ? "未设置" : String.valueOf(bill.get("dueDate"));
                String title = "账单催缴提醒";
                String content = "尊敬的" + ownerName + "业主：您位于" + asStr(bill.get("building")) + " "
                        + asStr(bill.get("room")) + " 的" + asStr(bill.get("feeType")) + "（账期 "
                        + asStr(bill.get("period")) + "）应缴 " + amount.toPlainString() + " 元，应缴日为 "
                        + dueDate + "。" + (overdue ? "该账单已逾期，请尽快缴纳。" : "请及时缴纳，感谢配合。");
                int billId = intOf(bill.get("id"));
                messageService.notifyUser(userId, Constants.ROLE_OWNER, Constants.MSG_SYSTEM, title, content,
                        "fee_bill", billId > 0 ? Integer.valueOf(billId) : null);
                count++;
                amountSum = amountSum.add(amount);
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("count", count);
            out.put("amount", amountSum.setScale(2, RoundingMode.HALF_UP).doubleValue());
            return out;
        } catch (SQLException e) {
            log.error("批量催缴失败", e);
            throw new BizException(500, "催缴失败，请稍后重试");
        }
    }

    // ==================== 参数校验 / 小工具 ====================

    private Map<String, Object> emptyPage(int page, int pageSize) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("list", new ArrayList<>());
        out.put("total", 0);
        out.put("page", page);
        out.put("pageSize", pageSize);
        return out;
    }

    /** 自动账单编号：MB + yyyyMMddHHmmss + 3 位随机数；碰撞时重试。 */
    private String nextBillNo() throws SQLException {
        String ts = LocalDateTime.now().format(BILL_TS);
        for (int i = 0; i < 30; i++) {
            String billNo = "MB" + ts + String.format(Locale.ROOT, "%03d",
                    ThreadLocalRandom.current().nextInt(1000));
            if (!dao.billNoExists(billNo)) {
                return billNo;
            }
        }
        // 极端碰撞兜底：增加到毫秒，仍保持 MB 前缀
        return "MB" + LocalDateTime.now().format(BILL_TS_MS) + String.format(Locale.ROOT, "%03d",
                ThreadLocalRandom.current().nextInt(1000));
    }

    private String normalizeFeeType(String raw) {
        if (!hasText(raw)) {
            throw new BizException(400, "请选择费用类型");
        }
        String value = raw.trim();
        if (value.length() > 30) {
            throw new BizException(400, "费用类型不能超过 30 个字符");
        }
        return value;
    }

    /** 账期必须为 yyyy-MM，且月份 01-12。 */
    private String normalizePeriod(String raw) {
        if (!hasText(raw)) {
            throw new BizException(400, "请选择账期");
        }
        String value = raw.trim();
        if (!value.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new BizException(400, "账期格式不正确，应为 yyyy-MM");
        }
        try {
            YearMonth.parse(value);
        } catch (DateTimeParseException e) {
            throw new BizException(400, "账期格式不正确，应为 yyyy-MM");
        }
        return value;
    }

    /** 应缴日必须为合法 yyyy-MM-dd。 */
    private String normalizeDate(String raw) {
        if (!hasText(raw)) {
            throw new BizException(400, "请选择应缴日期");
        }
        String value = raw.trim();
        if (!value.matches("\\d{4}-\\d{2}-\\d{2}")) {
            throw new BizException(400, "应缴日期格式不正确，应为 yyyy-MM-dd");
        }
        try {
            LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new BizException(400, "应缴日期格式不正确，应为 yyyy-MM-dd");
        }
        return value;
    }

    /** 金额必须 > 0，最多保留两位小数（四舍五入），上限与 DECIMAL(10,2) 对齐。 */
    private BigDecimal parseAmount(String raw) {
        if (!hasText(raw)) {
            throw new BizException(400, "请输入应缴金额");
        }
        BigDecimal parsed;
        try {
            parsed = new BigDecimal(raw.trim());
        } catch (NumberFormatException e) {
            throw new BizException(400, "应缴金额格式不正确");
        }
        BigDecimal amount = parsed.setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(400, "应缴金额必须大于 0");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new BizException(400, "应缴金额不能超过 99999999.99 元");
        }
        return amount;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static String asStr(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static int intOf(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private static double number(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : 0d;
    }

    private static BigDecimal moneyOf(Object value) {
        return BigDecimal.valueOf(number(value)).setScale(2, RoundingMode.HALF_UP);
    }

    private static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
