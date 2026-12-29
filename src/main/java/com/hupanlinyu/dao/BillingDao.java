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
 * 物业收费数据访问（fee_bill / fee_standard / owner）。
 * 约定：金额从 DECIMAL 转 double 返回；逾期口径统一为 status=0 且 due_date &lt; CURDATE()；
 * 查询按 Ctx 做小区隔离（系统管理员 allCommunity 时不加 community_id 条件）。
 */
public class BillingDao extends BaseDao {

    /** 逾期口径（status=0 且已过应缴日）；需配合别名 b 使用 */
    private static final String OVERDUE_EXPR =
            "(b.status = 0 AND b.due_date IS NOT NULL AND b.due_date < CURDATE())";

    private static final String BILL_SELECT =
            "SELECT b.*, " + OVERDUE_EXPR + " AS overdue FROM fee_bill b";

    // ==================== 通用助手 ====================

    private void appendScope(StringBuilder sql, List<Object> params, String alias) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(alias).append(".community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    private double money(ResultSet rs, String column) throws SQLException {
        BigDecimal value = rs.getBigDecimal(column);
        return value == null ? 0d : value.doubleValue();
    }

    private String nvl(String value) {
        return value == null ? "" : value;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    // ==================== 账单 ====================

    private Map<String, Object> mapBill(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("billNo", nvl(rs.getString("bill_no")));
        m.put("ownerId", rs.getInt("owner_id"));
        m.put("ownerName", nvl(rs.getString("owner_name")));
        m.put("building", nvl(rs.getString("building")));
        m.put("room", nvl(rs.getString("room")));
        m.put("feeType", nvl(rs.getString("fee_type")));
        m.put("period", nvl(rs.getString("period")));
        m.put("amount", money(rs, "amount"));
        m.put("paidAmount", money(rs, "paid_amount"));
        m.put("status", rs.getInt("status"));
        m.put("dueDate", rs.getString("due_date"));
        m.put("paidAt", rs.getString("paid_at"));
        m.put("payMethod", nvl(rs.getString("pay_method")));
        m.put("remark", nvl(rs.getString("remark")));
        m.put("overdue", rs.getBoolean("overdue"));
        m.put("createdAt", rs.getString("created_at"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    /**
     * 账单分页列表。ownerId 非空时强制按业主过滤（Controller/Service 已按角色决定是否传入）。
     * 默认排序：账期倒序、id 倒序。
     */
    public Map<String, Object> listBills(String status, String feeType, String period, String building,
                                         String keyword, Integer ownerId, int page, int pageSize) throws SQLException {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(where, params, "b");
        if (ownerId != null) {
            where.append(" AND b.owner_id = ?");
            params.add(ownerId);
        }
        String st = status == null ? "" : status.trim();
        if ("overdue".equalsIgnoreCase(st) || "逾期".equals(st)) {
            where.append(" AND b.status = 0 AND b.due_date IS NOT NULL AND b.due_date < CURDATE()");
        } else if ("0".equals(st) || "待缴".equals(st)) {
            where.append(" AND b.status = 0");
        } else if ("1".equals(st) || "已缴".equals(st)) {
            where.append(" AND b.status = 1");
        }
        if (hasText(feeType)) {
            where.append(" AND b.fee_type = ?");
            params.add(feeType.trim());
        }
        if (hasText(period)) {
            where.append(" AND b.period = ?");
            params.add(period.trim());
        }
        if (hasText(building)) {
            where.append(" AND b.building = ?");
            params.add(building.trim());
        }
        if (hasText(keyword)) {
            String kw = "%" + keyword.trim() + "%";
            where.append(" AND (b.owner_name LIKE ? OR b.room LIKE ? OR b.bill_no LIKE ?)");
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }

        int total = queryCount("SELECT COUNT(*) FROM fee_bill b" + where, params);
        List<Map<String, Object>> list = new ArrayList<>();
        if (total > 0 && pageSize > 0) {
            String sql = BILL_SELECT + where + " ORDER BY b.period DESC, b.id DESC LIMIT ? OFFSET ?";
            List<Object> queryParams = new ArrayList<>(params);
            queryParams.add(pageSize);
            queryParams.add((page - 1) * pageSize);
            list = queryList(sql, queryParams, this::mapBill);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("list", list);
        out.put("total", total);
        out.put("page", page);
        out.put("pageSize", pageSize);
        return out;
    }

    /** 按主键查询账单（带逾期标记）；是否允许访问由 Service 按角色校验。 */
    public Map<String, Object> findBillById(int id) throws SQLException {
        return queryOne(BILL_SELECT + " WHERE b.id = ?", new ArrayList<>(Arrays.asList(id)), this::mapBill);
    }

    /** 同一业主 + 费用类型 + 账期是否已存在账单（不区分状态）。 */
    public boolean existsBill(int ownerId, String feeType, String period) throws SQLException {
        String sql = "SELECT COUNT(*) FROM fee_bill WHERE owner_id = ? AND fee_type = ? AND period = ?";
        return queryCount(sql, new ArrayList<>(Arrays.asList(ownerId, feeType, period))) > 0;
    }

    /** 账单编号是否已占用（用于自动编号查重）。 */
    public boolean billNoExists(String billNo) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM fee_bill WHERE bill_no = ?",
                new ArrayList<>(Arrays.asList(billNo))) > 0;
    }

    /** 插入待缴账单，返回自增 id。communityId 取业主档案所属小区，避免系统管理员 allCommunity 时写入 0。 */
    public int insertBill(String billNo, int ownerId, String ownerName, String building, String room,
                          String feeType, String period, BigDecimal amount, String dueDate, String remark,
                          int communityId) throws SQLException {
        String sql = "INSERT INTO fee_bill(bill_no, owner_id, owner_name, building, room, fee_type, period,"
                + " amount, paid_amount, status, due_date, paid_at, pay_method, remark, community_id, created_at)"
                + " VALUES(?,?,?,?,?,?,?,?,0,0,?,NULL,'',?,?,NOW())";
        List<Object> params = new ArrayList<>(Arrays.asList(
                billNo, ownerId, ownerName == null ? "" : ownerName, building == null ? "" : building,
                room == null ? "" : room, feeType, period, amount, dueDate,
                remark == null ? "" : remark, communityId));
        return insertAndReturnKey(sql, params);
    }

    /**
     * 标记已缴：仅 status=0 可更新；返回受影响行数（0 表示已缴或状态已变化）。
     * paid_amount 取账单金额，paid_at 取数据库当前时间。由调用方在同一事务外重读账单。
     */
    public int markPaid(int id, String payMethod) throws SQLException {
        String sql = "UPDATE fee_bill SET status = 1, paid_amount = amount, paid_at = NOW(), pay_method = ?"
                + " WHERE id = ? AND status = 0";
        return execute(sql, new ArrayList<>(Arrays.asList(payMethod, id)));
    }

    /** 催缴默认目标：当前小区范围内全部待缴账单（逾期优先，其后账期/ID 倒序）。 */
    public List<Map<String, Object>> listUnpaidBills() throws SQLException {
        StringBuilder sql = new StringBuilder(BILL_SELECT + " WHERE b.status = 0");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "b");
        sql.append(" ORDER BY ").append(OVERDUE_EXPR).append(" DESC, b.period DESC, b.id DESC");
        return queryList(sql.toString(), params, this::mapBill);
    }

    /** 催缴指定账单：仅返回当前小区范围内、仍为待缴状态的记录；不存在/已缴的 id 自动忽略。 */
    public List<Map<String, Object>> listUnpaidBillsByIds(List<Integer> ids) throws SQLException {
        List<Map<String, Object>> result = new ArrayList<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        StringBuilder sql = new StringBuilder(BILL_SELECT + " WHERE b.status = 0 AND b.id IN (");
        for (int i = 0; i < ids.size(); i++) {
            sql.append(i == 0 ? "?" : ",?");
        }
        sql.append(")");
        List<Object> params = new ArrayList<>(ids);
        appendScope(sql, params, "b");
        sql.append(" ORDER BY b.period DESC, b.id DESC");
        return queryList(sql.toString(), params, this::mapBill);
    }

    // ==================== 统计 ====================

    /** 全部账单汇总（应收/已收/欠费/逾期金额 + 各类计数）。 */
    public Map<String, Object> totals() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS bill_count,"
                + " COALESCE(SUM(b.amount), 0) AS total_amount,"
                + " COALESCE(SUM(CASE WHEN b.status = 1 THEN b.paid_amount ELSE 0 END), 0) AS paid_amount,"
                + " COALESCE(SUM(CASE WHEN b.status = 0 THEN b.amount ELSE 0 END), 0) AS unpaid_amount,"
                + " COALESCE(SUM(CASE WHEN " + OVERDUE_EXPR + " THEN b.amount ELSE 0 END), 0) AS overdue_amount,"
                + " COALESCE(SUM(CASE WHEN b.status = 1 THEN 1 ELSE 0 END), 0) AS paid_count,"
                + " COALESCE(SUM(CASE WHEN b.status = 0 THEN 1 ELSE 0 END), 0) AS unpaid_count,"
                + " COALESCE(SUM(CASE WHEN " + OVERDUE_EXPR + " THEN 1 ELSE 0 END), 0) AS overdue_count"
                + " FROM fee_bill b WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "b");
        return queryOne(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("totalAmount", money(rs, "total_amount"));
            m.put("paidAmount", money(rs, "paid_amount"));
            m.put("unpaidAmount", money(rs, "unpaid_amount"));
            m.put("overdueAmount", money(rs, "overdue_amount"));
            m.put("billCount", rs.getInt("bill_count"));
            m.put("paidCount", rs.getInt("paid_count"));
            m.put("unpaidCount", rs.getInt("unpaid_count"));
            m.put("overdueCount", rs.getInt("overdue_count"));
            return m;
        });
    }

    /** 去重账期，倒序（yyyy-MM）。 */
    public List<String> listPeriods() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT DISTINCT b.period FROM fee_bill b WHERE b.period IS NOT NULL AND b.period <> ''");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "b");
        sql.append(" ORDER BY b.period DESC");
        return queryList(sql.toString(), params, rs -> rs.getString(1));
    }

    /** 单个账期的汇总：应收/已收/欠费。 */
    public Map<String, Object> periodSummary(String period) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS bill_count,"
                + " COALESCE(SUM(b.amount), 0) AS total_amount,"
                + " COALESCE(SUM(CASE WHEN b.status = 1 THEN b.paid_amount ELSE 0 END), 0) AS paid_amount,"
                + " COALESCE(SUM(CASE WHEN b.status = 0 THEN b.amount ELSE 0 END), 0) AS unpaid_amount"
                + " FROM fee_bill b WHERE b.period = ?");
        List<Object> params = new ArrayList<>();
        params.add(period);
        appendScope(sql, params, "b");
        return queryOne(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("count", rs.getInt("bill_count"));
            m.put("amount", money(rs, "total_amount"));
            m.put("paid", money(rs, "paid_amount"));
            m.put("unpaid", money(rs, "unpaid_amount"));
            return m;
        });
    }

    /** 按费用类型汇总：count / amount / paid / unpaid。 */
    public List<Map<String, Object>> byType() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT b.fee_type AS fee_type, COUNT(*) AS c,"
                + " COALESCE(SUM(b.amount), 0) AS amount,"
                + " COALESCE(SUM(CASE WHEN b.status = 1 THEN b.paid_amount ELSE 0 END), 0) AS paid,"
                + " COALESCE(SUM(CASE WHEN b.status = 0 THEN b.amount ELSE 0 END), 0) AS unpaid"
                + " FROM fee_bill b WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "b");
        sql.append(" GROUP BY b.fee_type ORDER BY SUM(b.amount) DESC, b.fee_type ASC");
        return queryList(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("feeType", nvl(rs.getString("fee_type")));
            m.put("count", rs.getInt("c"));
            m.put("amount", money(rs, "amount"));
            m.put("paid", money(rs, "paid"));
            m.put("unpaid", money(rs, "unpaid"));
            return m;
        });
    }

    // ==================== 收费标准 ====================

    /** 启用的收费标准（owner / admin 均可读取）。 */
    public List<Map<String, Object>> listStandards() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT s.* FROM fee_standard s WHERE s.enabled = 1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "s");
        sql.append(" ORDER BY s.id ASC");
        return queryList(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("feeType", nvl(rs.getString("fee_type")));
            m.put("unitPrice", money(rs, "unit_price"));
            m.put("unit", nvl(rs.getString("unit")));
            m.put("cycle", nvl(rs.getString("cycle")));
            m.put("remark", nvl(rs.getString("remark")));
            m.put("enabled", rs.getInt("enabled") == 1);
            m.put("communityId", rs.getInt("community_id"));
            return m;
        });
    }

    // ==================== 业主 ====================

    private Map<String, Object> mapOwnerBase(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("name", nvl(rs.getString("name")));
        m.put("building", nvl(rs.getString("building")));
        m.put("room", nvl(rs.getString("room")));
        BigDecimal area = rs.getBigDecimal("area");
        m.put("area", area == null ? 0d : area.doubleValue());
        m.put("phone", nvl(rs.getString("phone")));
        return m;
    }

    /** 新增账单的业主下拉：在住（status=1）业主，仅返回约定字段。 */
    public List<Map<String, Object>> listOwnersForSelect() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT o.id, o.name, o.building, o.room, o.area, o.phone"
                + " FROM owner o WHERE o.status = 1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "o");
        sql.append(" ORDER BY o.id ASC");
        return queryList(sql.toString(), params, this::mapOwnerBase);
    }

    /** 生成账单用：在住业主 + 面积（BigDecimal，用于精确计算）+ 所属小区。 */
    public List<Map<String, Object>> listOwnersForGenerate() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT o.id, o.name, o.building, o.room, o.area,"
                + " o.community_id FROM owner o WHERE o.status = 1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "o");
        sql.append(" ORDER BY o.id ASC");
        return queryList(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("name", nvl(rs.getString("name")));
            m.put("building", nvl(rs.getString("building")));
            m.put("room", nvl(rs.getString("room")));
            BigDecimal area = rs.getBigDecimal("area");
            m.put("area", area == null ? BigDecimal.ZERO : area);
            m.put("communityId", rs.getInt("community_id"));
            return m;
        });
    }

    /** 按 id 查业主（含 user_id / 面积 / 所属小区）；按当前小区范围收窄。 */
    public Map<String, Object> findOwnerById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT o.id, o.user_id, o.name, o.building, o.room, o.area,"
                + " o.phone, o.community_id FROM owner o WHERE o.id = ?");
        List<Object> params = new ArrayList<>();
        params.add(id);
        appendScope(sql, params, "o");
        sql.append(" LIMIT 1");
        return queryOne(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("userId", rs.getInt("user_id"));
            m.put("name", nvl(rs.getString("name")));
            m.put("building", nvl(rs.getString("building")));
            m.put("room", nvl(rs.getString("room")));
            BigDecimal area = rs.getBigDecimal("area");
            m.put("area", area == null ? 0d : area.doubleValue());
            m.put("phone", nvl(rs.getString("phone")));
            m.put("communityId", rs.getInt("community_id"));
            return m;
        });
    }
}
