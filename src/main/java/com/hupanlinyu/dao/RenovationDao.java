package com.hupanlinyu.dao;

import com.hupanlinyu.util.Ctx;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 装修备案数据访问（表 renovation；owner 只读查询用于补全业主档案）。
 *
 * <p>列表 / 统计 / 单条 / 更新 / 删除均按当前小区（Ctx）收窄；
 * owner 角色“仅本人”的过滤由 Service 层按当前登录用户的 owner_id 追加。</p>
 *
 * <p>逾期口径：status = 1（施工中）且 end_date &lt; CURDATE()，由 SQL 统一计算，
 * 前端直接使用 overdue 布尔值，不在浏览器侧重复判定。</p>
 */
public class RenovationDao extends BaseDao {

    /** 单条/列表共用查询：附带逾期标记 overdue。表别名固定为 r。 */
    private static final String BASE_SELECT =
            "SELECT r.*, (r.status = 1 AND r.end_date IS NOT NULL AND r.end_date < CURDATE()) AS overdue"
                    + " FROM renovation r";

    private void appendCommunity(StringBuilder sql, List<Object> params, String alias) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(alias).append("community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    public static String statusLabel(int status) {
        switch (status) {
            case 0:
                return "待审核";
            case 1:
                return "施工中";
            case 2:
                return "已完工";
            case 3:
                return "已驳回";
            default:
                return "未知";
        }
    }

    private Map<String, Object> mapRow(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("applyNo", nvl(rs.getString("apply_no")));
        m.put("ownerId", rs.getInt("owner_id"));
        m.put("ownerName", nvl(rs.getString("owner_name")));
        m.put("building", nvl(rs.getString("building")));
        m.put("room", nvl(rs.getString("room")));
        m.put("phone", nvl(rs.getString("phone")));
        m.put("company", nvl(rs.getString("company")));
        m.put("content", nvl(rs.getString("content")));
        m.put("startDate", rs.getString("start_date"));
        m.put("endDate", rs.getString("end_date"));
        BigDecimal deposit = rs.getBigDecimal("deposit");
        m.put("deposit", deposit == null ? 0d : deposit.doubleValue());
        int status = rs.getInt("status");
        m.put("status", status);
        m.put("statusLabel", statusLabel(status));
        m.put("reviewer", nvl(rs.getString("reviewer")));
        m.put("reviewNote", nvl(rs.getString("review_note")));
        m.put("createdAt", rs.getString("created_at"));
        m.put("reviewedAt", rs.getString("reviewed_at"));
        m.put("finishedAt", rs.getString("finished_at"));
        m.put("communityId", rs.getInt("community_id"));
        m.put("overdue", rs.getBoolean("overdue"));
        return m;
    }

    /**
     * 装修备案列表。status 兼容 "0"/"1"/"2"/"3" 与 "overdue"（仅逾期）；
     * building 为楼栋编码精确匹配；keyword 模糊匹配编号/业主/房号/装修公司/内容/电话/楼栋。
     * ownerId 非空时仅返回该业主的备案（owner 角色使用）。
     */
    public List<Map<String, Object>> list(String status, String building, String keyword, Integer ownerId)
            throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (status != null && !status.isEmpty()) {
            if ("overdue".equalsIgnoreCase(status)) {
                sql.append(" AND r.status = 1 AND r.end_date IS NOT NULL AND r.end_date < CURDATE()");
            } else {
                try {
                    params.add(Integer.parseInt(status));
                    sql.append(" AND r.status = ?");
                } catch (NumberFormatException ignored) {
                    // 非法状态筛选忽略，等价于不筛选
                }
            }
        }
        if (building != null && !building.isEmpty()) {
            sql.append(" AND r.building = ?");
            params.add(building);
        }
        if (keyword != null && !keyword.isEmpty()) {
            String kw = "%" + keyword + "%";
            sql.append(" AND (r.apply_no LIKE ? OR r.owner_name LIKE ? OR r.room LIKE ?"
                    + " OR r.company LIKE ? OR r.content LIKE ? OR r.phone LIKE ? OR r.building LIKE ?)");
            for (int i = 0; i < 7; i++) {
                params.add(kw);
            }
        }
        if (ownerId != null) {
            sql.append(" AND r.owner_id = ?");
            params.add(ownerId);
        }
        appendCommunity(sql, params, "r.");
        sql.append(" ORDER BY r.created_at DESC, r.id DESC");
        return queryList(sql.toString(), params, this::mapRow);
    }

    /** 按主键查询单条备案（按当前小区收窄）；不存在返回 null。 */
    public Map<String, Object> findById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE r.id = ?");
        List<Object> params = new ArrayList<>();
        params.add(id);
        appendCommunity(sql, params, "r.");
        return queryOne(sql.toString(), params, this::mapRow);
    }

    /**
     * 统计：总数 / 待审核 / 施工中 / 已完工 / 已驳回 / 逾期（施工中且已过完工日期）。
     * 返回字段顺序与接口约定一致；无数据时各项均为 0。
     */
    public Map<String, Object> overview() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS total,"
                + " COALESCE(SUM(status = 0), 0) AS pending,"
                + " COALESCE(SUM(status = 1), 0) AS doing,"
                + " COALESCE(SUM(status = 2), 0) AS done,"
                + " COALESCE(SUM(status = 3), 0) AS rejected,"
                + " COALESCE(SUM(status = 1 AND end_date IS NOT NULL AND end_date < CURDATE()), 0) AS overdue"
                + " FROM renovation WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        appendCommunity(sql, params, "");
        return queryOne(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("total", rs.getInt("total"));
            m.put("pending", rs.getInt("pending"));
            m.put("doing", rs.getInt("doing"));
            m.put("done", rs.getInt("done"));
            m.put("rejected", rs.getInt("rejected"));
            m.put("overdue", rs.getInt("overdue"));
            return m;
        });
    }

    /** 备案编号是否已存在（apply_no 为全局唯一键，跨小区判重）。 */
    public boolean applyNoExists(String applyNo) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM renovation WHERE apply_no = ?",
                Arrays.asList(applyNo)) > 0;
    }

    /** 新增备案：status 固定 0 待审核，审核人/审核说明为空，申请时间取 NOW()。 */
    public int insert(String applyNo, int ownerId, String ownerName, String building, String room, String phone,
                      String company, String content, String startDate, String endDate, BigDecimal deposit,
                      int communityId) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO renovation(apply_no, owner_id, owner_name, building, room, phone, company, content,"
                        + " start_date, end_date, deposit, status, reviewer, review_note, created_at, community_id)"
                        + " VALUES(?,?,?,?,?,?,?,?,?,?,?,0,'','',NOW(),?)",
                Arrays.asList(applyNo, ownerId, ownerName, building, room, phone, company, content,
                        startDate, endDate, deposit, communityId));
    }

    /**
     * 审核（仅待审核可操作）：通过 → 1，驳回 → 3；写入审核人、审核时间与审核说明。
     * 以 status = 0 作为条件更新，并发重复审核时返回 0 行。
     */
    public int updateReview(int id, int status, String reviewer, String note) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "UPDATE renovation SET status = ?, reviewer = ?, review_note = ?, reviewed_at = NOW()"
                        + " WHERE id = ? AND status = 0");
        List<Object> params = new ArrayList<>();
        params.add(status);
        params.add(reviewer);
        params.add(note);
        params.add(id);
        appendCommunity(sql, params, "");
        return execute(sql.toString(), params);
    }

    /**
     * 完工验收（仅施工中可操作）：status → 2，finished_at = NOW()，review_note 写入合并后的审核/验收说明。
     * 以 status = 1 作为条件更新，并发重复验收时返回 0 行。
     */
    public int updateFinish(int id, String reviewNote) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "UPDATE renovation SET status = 2, finished_at = NOW(), review_note = ?"
                        + " WHERE id = ? AND status = 1");
        List<Object> params = new ArrayList<>();
        params.add(reviewNote);
        params.add(id);
        appendCommunity(sql, params, "");
        return execute(sql.toString(), params);
    }

    /** 删除备案（按当前小区收窄）；返回影响行数。 */
    public int delete(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM renovation WHERE id = ?");
        List<Object> params = new ArrayList<>();
        params.add(id);
        appendCommunity(sql, params, "");
        return execute(sql.toString(), params);
    }

    /**
     * 查询业主档案（供后勤/系统管理员新增备案时补全姓名、房号、电话与所属小区）。
     * 按当前小区收窄，避免跨小区挂接业主；不存在返回 null。
     */
    public Map<String, Object> findOwner(int ownerId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id, user_id, name, building, room, phone, community_id FROM owner WHERE id = ?");
        List<Object> params = new ArrayList<>();
        params.add(ownerId);
        appendCommunity(sql, params, "");
        sql.append(" LIMIT 1");
        return queryOne(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("userId", rs.getInt("user_id"));
            m.put("name", nvl(rs.getString("name")));
            m.put("building", nvl(rs.getString("building")));
            m.put("room", nvl(rs.getString("room")));
            m.put("phone", nvl(rs.getString("phone")));
            m.put("communityId", rs.getInt("community_id"));
            return m;
        });
    }

    /** 业主档案所属小区（owner 本人提交备案时用于写入正确的 community_id）；无档案返回 null。 */
    public Integer findOwnerCommunityId(int ownerId) throws SQLException {
        return queryOne("SELECT community_id FROM owner WHERE id = ?", Arrays.asList(ownerId),
                rs -> rs.getInt("community_id"));
    }
}
