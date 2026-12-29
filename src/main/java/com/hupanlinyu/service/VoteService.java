package com.hupanlinyu.service;

import com.hupanlinyu.dao.OwnerDao;
import com.hupanlinyu.dao.VoteDao;
import com.hupanlinyu.model.Owner;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Ctx;
import com.hupanlinyu.util.DBUtil;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 业主议事投票业务（v9）。
 *
 * <p>状态口径：数据库 status=2 → 已结束；否则今天早于开始日期 → 未开始；今天晚于截止日期 → 已结束；
 * 其余为进行中（所以“到点自然结束”的议题即使 status 仍为 1，也按已结束处理并且不能投票）。</p>
 *
 * <p>可见范围按 Ctx 收窄小区；owner 列表额外标记本人投票与是否可投；写操作仅按角色由 Controller 放行。</p>
 */
public class VoteService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(VoteService.class);

    private static final String ROLE_OWNER = "owner";
    private static final String STATE_UPCOMING = "upcoming";
    private static final String STATE_ONGOING = "ongoing";
    private static final String STATE_ENDED = "ended";

    private static final int TITLE_MAX = 120;
    private static final int DESC_MAX = 1000;
    private static final int LABEL_MAX = 200;
    private static final int OPTIONS_MAX = 20;

    private final VoteDao dao = new VoteDao();
    private final OwnerDao ownerDao = new OwnerDao();

    // ==================== 列表 ====================

    /**
     * 议题列表：进行中 → 未开始 → 已结束；同状态按日期（进行中看截止日期升序，未开始看开始日期升序，
     * 已结束看截止日期降序），再按 id 升序。
     */
    public List<Map<String, Object>> list() {
        try {
            LocalDate today = LocalDate.now();
            boolean ownerRole = ROLE_OWNER.equals(Ctx.role());
            Owner owner = null;
            if (ownerRole) {
                Integer userId = Ctx.userId();
                owner = ownerDao.findByUserId(userId == null ? 0 : userId);
            }

            Map<Integer, Integer> myBallots = new HashMap<>();
            if (owner != null) {
                for (Map<String, Object> ballot : dao.listBallotsByOwner(owner.id)) {
                    myBallots.put(toInt(ballot.get("voteId")), toInt(ballot.get("optionId")));
                }
            }

            Map<Integer, List<Map<String, Object>>> optionsByVote = new LinkedHashMap<>();
            for (Map<String, Object> option : dao.listOptions()) {
                int voteId = toInt(option.get("voteId"));
                optionsByVote.computeIfAbsent(voteId, k -> new ArrayList<>()).add(option);
            }

            List<Map<String, Object>> items = new ArrayList<>();
            for (Map<String, Object> vote : dao.listVotes()) {
                int voteId = toInt(vote.get("id"));
                List<Map<String, Object>> optionRows = optionsByVote.containsKey(voteId)
                        ? optionsByVote.get(voteId) : Collections.emptyList();
                items.add(compose(vote, optionRows, ownerRole, owner != null,
                        myBallots.get(voteId), today));
            }
            items.sort(VOTE_ORDER);
            return items;
        } catch (SQLException e) {
            log.error("议事投票列表加载失败", e);
            throw new BizException(500, "议事列表加载失败");
        }
    }

    /** 列表排序：状态分组 + 组内日期 + id。 */
    private static final Comparator<Map<String, Object>> VOTE_ORDER = (a, b) -> {
        int sa = stateRank(str(a.get("state")));
        int sb = stateRank(str(b.get("state")));
        if (sa != sb) {
            return Integer.compare(sa, sb);
        }
        String da = str(a.get("startDate"));
        String db = str(b.get("startDate"));
        int cmp;
        if (STATE_ONGOING.equals(str(a.get("state")))) {
            // 进行中：先到期的排前面
            cmp = str(a.get("endDate")).compareTo(str(b.get("endDate")));
        } else if (STATE_UPCOMING.equals(str(a.get("state")))) {
            // 未开始：即将开始的排前面
            cmp = da.compareTo(db);
        } else {
            // 已结束：最近结束的排前面
            cmp = str(b.get("endDate")).compareTo(str(a.get("endDate")));
            if (cmp == 0) {
                cmp = da.compareTo(db);
            }
        }
        if (cmp != 0) {
            return cmp;
        }
        return Integer.compare(toInt(a.get("id")), toInt(b.get("id")));
    };

    private static int stateRank(String state) {
        if (STATE_ONGOING.equals(state)) {
            return 0;
        }
        if (STATE_UPCOMING.equals(state)) {
            return 1;
        }
        return 2;
    }

    /** 把议题基础行 + 选项行组装成接口返回结构。 */
    private Map<String, Object> compose(Map<String, Object> vote,
                                        List<Map<String, Object>> optionRows,
                                        boolean ownerRole, boolean hasOwner,
                                        Integer myOptionId, LocalDate today) {
        int voteId = toInt(vote.get("id"));
        String state = resolveState(vote, today);

        int totalBallots = 0;
        for (Map<String, Object> row : optionRows) {
            totalBallots += toInt(row.get("votes"));
        }

        List<Map<String, Object>> options = new ArrayList<>();
        for (Map<String, Object> row : optionRows) {
            int votes = toInt(row.get("votes"));
            Map<String, Object> option = new LinkedHashMap<>();
            option.put("id", toInt(row.get("id")));
            option.put("label", str(row.get("label")));
            option.put("votes", votes);
            option.put("percent", percent(votes, totalBallots));
            options.add(option);
        }

        boolean voted = ownerRole && myOptionId != null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", voteId);
        m.put("title", str(vote.get("title")));
        m.put("description", str(vote.get("description")));
        m.put("startDate", str(vote.get("startDate")));
        m.put("endDate", str(vote.get("endDate")));
        m.put("status", toInt(vote.get("status")));
        m.put("state", state);
        m.put("stateLabel", stateLabel(state));
        m.put("createdBy", str(vote.get("createdBy")));
        m.put("createdAt", str(vote.get("createdAt")));
        m.put("totalBallots", totalBallots);
        m.put("options", options);
        m.put("myOptionId", ownerRole ? myOptionId : null);
        m.put("voted", voted);
        m.put("canVote", ownerRole && hasOwner && STATE_ONGOING.equals(state) && !voted);
        return m;
    }

    /** 选项得票占比：票数 / 总票数 × 100，四舍五入保留 1 位小数；总票数为 0 时返回 0。 */
    private static double percent(int votes, int totalBallots) {
        if (totalBallots <= 0 || votes <= 0) {
            return 0.0;
        }
        return Math.round(votes * 1000.0 / totalBallots) / 10.0;
    }

    /**
     * 计算展示状态：status=2 → 已结束；否则今天 < 开始日期 → 未开始；今天 > 截止日期 → 已结束；
     * 其余 → 进行中。
     */
    private String resolveState(Map<String, Object> vote, LocalDate today) {
        if (toInt(vote.get("status")) == 2) {
            return STATE_ENDED;
        }
        try {
            LocalDate start = LocalDate.parse(str(vote.get("startDate")));
            LocalDate end = LocalDate.parse(str(vote.get("endDate")));
            if (today.isBefore(start)) {
                return STATE_UPCOMING;
            }
            if (today.isAfter(end)) {
                return STATE_ENDED;
            }
            return STATE_ONGOING;
        } catch (Exception e) {
            // 日期脏数据不放行投票，按已结束处理
            log.warn("议题日期格式异常 id={} start={} end={}", vote.get("id"),
                    vote.get("startDate"), vote.get("endDate"));
            return STATE_ENDED;
        }
    }

    private static String stateLabel(String state) {
        if (STATE_ONGOING.equals(state)) {
            return "进行中";
        }
        if (STATE_UPCOMING.equals(state)) {
            return "未开始";
        }
        return "已结束";
    }

    // ==================== 统计 ====================

    /**
     * 管理端总览：议题总数/进行中/未开始/已结束/累计投票/业主数/参与率。
     * 参与率 = 投过票的业主数（跨议题按 owner_id 去重） / 当前小区业主数 × 100，四舍五入取整。
     */
    public Map<String, Object> overview() {
        List<Map<String, Object>> items = list();
        int ongoing = 0;
        int upcoming = 0;
        int ended = 0;
        int totalBallots = 0;
        for (Map<String, Object> item : items) {
            String state = str(item.get("state"));
            if (STATE_ONGOING.equals(state)) {
                ongoing++;
            } else if (STATE_UPCOMING.equals(state)) {
                upcoming++;
            } else {
                ended++;
            }
            totalBallots += toInt(item.get("totalBallots"));
        }

        try {
            int ownerCount = dao.countOwners();
            int voters = dao.countDistinctVoters();
            int participationRate = ownerCount <= 0 ? 0
                    : (int) Math.round(voters * 100.0 / ownerCount);

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("total", items.size());
            m.put("ongoing", ongoing);
            m.put("upcoming", upcoming);
            m.put("ended", ended);
            m.put("totalBallots", totalBallots);
            m.put("ownerCount", ownerCount);
            m.put("participationRate", participationRate);
            return m;
        } catch (SQLException e) {
            log.error("议事投票统计加载失败", e);
            throw new BizException(500, "议事统计加载失败");
        }
    }

    // ==================== 发起 / 结束 / 删除 ====================

    /**
     * 发起议题：title 必填、options 至少 2 个非空项、日期合法且 endDate ≥ startDate；
     * status 仅由今天与开始日期决定（今天 < 开始日期 → 0，否则 1）。
     */
    public Map<String, Object> save(String title, String description, String startDate, String endDate,
                                    List<String> options) {
        String tt = nvl(title).trim();
        if (tt.isEmpty()) {
            throw new BizException("请填写议题标题");
        }
        checkLength(tt, TITLE_MAX, "议题标题");

        String desc = nvl(description).trim();
        checkLength(desc, DESC_MAX, "议题说明");

        if (!hasText(startDate)) {
            throw new BizException("请选择开始日期");
        }
        if (!hasText(endDate)) {
            throw new BizException("请选择截止日期");
        }
        String sd = parseDate(startDate.trim(), "开始日期");
        String ed = parseDate(endDate.trim(), "截止日期");
        if (LocalDate.parse(ed).isBefore(LocalDate.parse(sd))) {
            throw new BizException("截止日期不能早于开始日期");
        }

        List<String> labels = new ArrayList<>();
        if (options != null) {
            for (String raw : options) {
                String label = nvl(raw).trim();
                if (label.isEmpty()) {
                    continue;
                }
                checkLength(label, LABEL_MAX, "选项内容");
                labels.add(label);
            }
        }
        if (labels.size() < 2) {
            throw new BizException("请至少填写两个有效选项");
        }
        if (labels.size() > OPTIONS_MAX) {
            throw new BizException("选项数量不能超过 " + OPTIONS_MAX + " 个");
        }

        LocalDate today = LocalDate.now();
        int status = today.isBefore(LocalDate.parse(sd)) ? 0 : 1;
        String createdBy = nvl(Ctx.name()).trim();
        if (createdBy.isEmpty()) {
            createdBy = "物业服务中心";
        }
        // 系统管理员 allCommunity（communityId=0）发起时落到默认小区，避免写入 0 导致业主/后勤看不到
        int communityId = Ctx.communityId() > 0 ? Ctx.communityId() : 1;

        int newId;
        try {
            DBUtil.beginTx();
            try {
                newId = dao.insertVote(tt, desc, sd, ed, status, createdBy, communityId);
                if (newId <= 0) {
                    throw new BizException(500, "议题保存失败");
                }
                int sortNo = 1;
                for (String label : labels) {
                    dao.insertOption(newId, label, sortNo++);
                }
                DBUtil.commitTx();
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            log.error("保存议事议题失败", e);
            throw new BizException(500, "发起议题失败");
        }

        Map<String, Object> result = findInList(newId);
        result.put("message", "议题已发起");
        return result;
    }

    /** 结束投票：未结束（status != 2）的议题置 status=2；已结束返回 409。 */
    public Map<String, Object> close(int id) {
        if (id <= 0) {
            throw new BizException("请选择议题");
        }
        try {
            Map<String, Object> vote = dao.findVote(id);
            if (vote == null) {
                throw new BizException(404, "议题不存在");
            }
            if (toInt(vote.get("status")) == 2) {
                throw new BizException(409, "该议题已结束");
            }
            dao.updateVoteStatus(id, 2);
        } catch (SQLException e) {
            log.error("结束议事投票失败 id={}", id, e);
            throw new BizException(500, "结束投票失败");
        }
        Map<String, Object> result = findInList(id);
        result.put("message", "投票已结束");
        return result;
    }

    /** 删除议题：同时删除选项与全部投票记录（一个事务内完成）。 */
    public Map<String, Object> delete(int id) {
        if (id <= 0) {
            throw new BizException("请选择议题");
        }
        try {
            Map<String, Object> vote = dao.findVote(id);
            if (vote == null) {
                throw new BizException(404, "议题不存在");
            }
            DBUtil.beginTx();
            try {
                dao.deleteBallotsByVote(id);
                dao.deleteOptionsByVote(id);
                dao.deleteVote(id);
                DBUtil.commitTx();
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            log.error("删除议事议题失败 id={}", id, e);
            throw new BizException(500, "删除议题失败");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "议题已删除");
        result.put("id", id);
        return result;
    }

    // ==================== 投票 ====================

    /**
     * 业主投票：校验议题进行中、选项属于该议题、本人未投过；以当前业主档案写入 ballot。
     * 已投过（含并发唯一键冲突）返回 409「您已参与过本议题投票」。
     */
    public Map<String, Object> cast(int voteId, int optionId) {
        if (voteId <= 0) {
            throw new BizException("请选择议题");
        }
        if (optionId <= 0) {
            throw new BizException("请选择投票选项");
        }
        try {
            Integer userId = Ctx.userId();
            Owner owner = ownerDao.findByUserId(userId == null ? 0 : userId);
            if (owner == null) {
                throw new BizException("未找到当前业主档案，无法参与投票");
            }

            Map<String, Object> vote = dao.findVote(voteId);
            if (vote == null) {
                throw new BizException(404, "议题不存在");
            }
            String state = resolveState(vote, LocalDate.now());
            if (STATE_UPCOMING.equals(state)) {
                throw new BizException("投票尚未开始");
            }
            if (!STATE_ONGOING.equals(state)) {
                throw new BizException("投票已结束");
            }

            // 选项必须属于本议题（跨议题的 optionId 一律拒绝）
            boolean belongs = false;
            for (Map<String, Object> option : dao.listOptions()) {
                if (toInt(option.get("id")) == optionId) {
                    belongs = toInt(option.get("voteId")) == voteId;
                    break;
                }
            }
            if (!belongs) {
                throw new BizException("投票选项不存在或不属于该议题");
            }

            if (dao.findBallot(voteId, owner.id) != null) {
                throw new BizException(409, "您已参与过本议题投票");
            }

            // 投票记录跟随议题所属小区（业主端通常与议题同小区）；异常脏数据回退到当前上下文/默认小区
            int ballotCommunityId = toInt(vote.get("communityId"));
            if (ballotCommunityId <= 0) {
                ballotCommunityId = Ctx.communityId() > 0 ? Ctx.communityId() : 1;
            }
            try {
                dao.insertBallot(voteId, optionId, owner.id, nvl(owner.name),
                        nvl(owner.building), nvl(owner.room), ballotCommunityId);
            } catch (SQLException e) {
                // 并发下唯一键 (vote_id, owner_id) 兜底：重复投票统一返回 409
                if (e.getErrorCode() == 1062 || "23000".equals(e.getSQLState())) {
                    throw new BizException(409, "您已参与过本议题投票");
                }
                throw e;
            }
        } catch (SQLException e) {
            log.error("提交议事投票失败 voteId={} optionId={}", voteId, optionId, e);
            throw new BizException(500, "提交投票失败");
        }

        // 返回更新后的议题（含 optionId / message，兼容两种返回口径）
        Map<String, Object> result = findInList(voteId);
        result.put("optionId", optionId);
        result.put("message", "投票成功");
        return result;
    }

    // ==================== 工具 ====================

    /** 重新走一遍列表组装，按 id 找出议题（列表失败会转成 500 业务异常）。 */
    private Map<String, Object> findInList(int id) {
        for (Map<String, Object> item : list()) {
            if (toInt(item.get("id")) == id) {
                return item;
            }
        }
        throw new BizException(404, "议题不存在");
    }

    private String parseDate(String value, String label) {
        try {
            return LocalDate.parse(value).toString();
        } catch (Exception e) {
            throw new BizException(label + "格式不正确，应为 yyyy-MM-dd");
        }
    }

    private String checkLength(String value, int max, String label) {
        String v = value == null ? "" : value;
        if (v.length() > max) {
            throw new BizException(label + "不能超过 " + max + " 个字符");
        }
        return v;
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String nvl(String value) {
        return value == null ? "" : value;
    }

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static int toInt(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(String.valueOf(value).trim());
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }
}
