package com.hupanlinyu.dao;

import com.hupanlinyu.model.Community;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 小区 / 楼栋档案数据访问。
 *
 * <p>原有 community 表方法（listEnabled / findById）供登录与小区切换使用，保持不变；
 * 新增 v9「小区综合治理」的楼栋档案与小区总览聚合查询（只读）。</p>
 *
 * <p>数据范围：community 级查询按 {@link Ctx#allCommunity()} 决定是否追加 community_id 条件；
 * 楼栋下的子统计（业主/工单/设备/消防/电梯）统一以「楼栋所属小区」为界
 * （community_id = building.community_id），避免系统管理员查看全部小区时串入其它小区同编号楼栋的数据。</p>
 */
public class CommunityDao extends BaseDao {

    // ==================== 小区（community 表，v2） ====================

    private Community map(ResultSet rs) throws SQLException {
        Community c = new Community();
        c.id = rs.getInt("id");
        c.code = rs.getString("code");
        c.name = rs.getString("name");
        c.address = rs.getString("address");
        c.enabled = rs.getInt("enabled");
        return c;
    }

    public List<Community> listEnabled() throws SQLException {
        return queryList("SELECT * FROM community WHERE enabled = 1 ORDER BY id", null, this::map);
    }

    public Community findById(int id) throws SQLException {
        return queryOne("SELECT * FROM community WHERE id = ?", Arrays.asList(id), this::map);
    }

    // ==================== 通用助手 ====================

    /** 非「全部小区」角色时追加小区范围条件。 */
    private void appendScope(StringBuilder sql, List<Object> params, String alias) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(alias).append(".community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    /** 单表 COUNT 查询的快捷方式（SQL 需以 WHERE 1=1 或等价条件结尾）。 */
    private int countScoped(String sql, String alias) throws SQLException {
        StringBuilder sb = new StringBuilder(sql);
        List<Object> params = new ArrayList<>();
        appendScope(sb, params, alias);
        return queryCount(sb.toString(), params);
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    // ==================== 楼栋档案（building 表，v9） ====================

    /**
     * 楼栋列 + 楼栋级汇总子查询。消防设施表没有 building 字段，按名称/位置中的「N号楼」前缀归属
     * （如 B1 -> 1号楼）；设备台账按位置前缀「B1 」归属；电梯年检按 building 字段归属。
     */
    private static final String BUILDING_WITH_STATS =
            "SELECT b.id, b.code, b.name, b.zone, b.units, b.floors, b.households, b.area, b.built_year,"
                    + " b.worker_id, b.worker_name, b.grid_manager, b.manager_phone, b.status, b.remark, b.community_id,"
                    + " (SELECT COUNT(*) FROM owner o WHERE o.community_id = b.community_id AND o.building = b.code) AS owner_count,"
                    + " (SELECT COUNT(*) FROM repair_order o WHERE o.community_id = b.community_id AND o.building = b.code AND o.draft = 0) AS order_count,"
                    + " (SELECT COUNT(*) FROM repair_order o WHERE o.community_id = b.community_id AND o.building = b.code AND o.draft = 0 AND o.status = 0) AS orders_pending,"
                    + " (SELECT COUNT(*) FROM equipment e WHERE e.community_id = b.community_id AND e.location LIKE CONCAT(b.code, ' %')) AS equipment_count,"
                    + " (SELECT COUNT(*) FROM fire_facility f WHERE f.community_id = b.community_id"
                    + "   AND (f.location LIKE CONCAT(CAST(SUBSTRING(b.code, 2) AS UNSIGNED), '号楼%')"
                    + "     OR f.name LIKE CONCAT(CAST(SUBSTRING(b.code, 2) AS UNSIGNED), '号楼%'))) AS fire_count,"
                    + " (SELECT COUNT(*) FROM elevator_check el WHERE el.community_id = b.community_id AND el.building = b.code) AS elevator_count"
                    + " FROM building b WHERE 1=1";

    private void putBuildingBase(Map<String, Object> m, ResultSet rs) throws SQLException {
        m.put("id", rs.getInt("id"));
        m.put("code", rs.getString("code"));
        m.put("name", rs.getString("name"));
        m.put("zone", rs.getString("zone"));
        m.put("units", rs.getInt("units"));
        m.put("floors", rs.getInt("floors"));
        m.put("households", rs.getInt("households"));
        m.put("area", rs.getDouble("area"));
        int builtYear = rs.getInt("built_year");
        m.put("builtYear", rs.wasNull() ? null : builtYear);
        int workerId = rs.getInt("worker_id");
        m.put("workerId", rs.wasNull() ? null : workerId);
        m.put("workerName", rs.getString("worker_name"));
        m.put("gridManager", rs.getString("grid_manager"));
        m.put("managerPhone", rs.getString("manager_phone"));
        m.put("status", rs.getInt("status"));
        m.put("remark", rs.getString("remark"));
        m.put("communityId", rs.getInt("community_id"));
    }

    private Map<String, Object> mapBuildingWithStats(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        putBuildingBase(m, rs);
        m.put("ownerCount", rs.getInt("owner_count"));
        m.put("orderCount", rs.getInt("order_count"));
        m.put("ordersPending", rs.getInt("orders_pending"));
        m.put("equipmentCount", rs.getInt("equipment_count"));
        m.put("fireCount", rs.getInt("fire_count"));
        m.put("elevatorCount", rs.getInt("elevator_count"));
        return m;
    }

    /** 35 栋（当前小区范围内）楼栋列表，按 code 数字序。 */
    public List<Map<String, Object>> listBuildings() throws SQLException {
        StringBuilder sql = new StringBuilder(BUILDING_WITH_STATS);
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "b");
        sql.append(" ORDER BY CAST(SUBSTRING(b.code, 2) AS UNSIGNED) ASC, b.id ASC");
        return queryList(sql.toString(), params, this::mapBuildingWithStats);
    }

    /**
     * 按楼栋 code（B1）或数字 id（1）查找楼栋（含汇总），找不到返回 null。
     * 仅返回当前小区范围内的楼栋。
     */
    public Map<String, Object> findBuilding(String key) throws SQLException {
        if (key == null || key.isEmpty()) {
            return null;
        }
        StringBuilder sql = new StringBuilder(BUILDING_WITH_STATS);
        List<Object> params = new ArrayList<>();
        if (key.matches("\\d{1,9}")) {
            sql.append(" AND b.id = ?");
            params.add(Integer.parseInt(key));
        } else {
            sql.append(" AND b.code = ?");
            params.add(key);
        }
        appendScope(sql, params, "b");
        return queryOne(sql.toString(), params, this::mapBuildingWithStats);
    }

    // ---------- 楼栋详情下的列表（均在楼栋所属小区内查询） ----------

    public List<Map<String, Object>> listOwnersByBuilding(String code, int communityId) throws SQLException {
        String sql = "SELECT o.id, o.name, o.room, o.phone, o.area FROM owner o"
                + " WHERE o.community_id = ? AND o.building = ? ORDER BY o.id ASC";
        return queryList(sql, new ArrayList<>(Arrays.asList(communityId, code)), rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("name", rs.getString("name"));
            m.put("room", rs.getString("room"));
            m.put("phone", rs.getString("phone"));
            m.put("area", rs.getDouble("area"));
            return m;
        });
    }

    public List<Map<String, Object>> listRecentOrdersByBuilding(String code, int communityId, int limit) throws SQLException {
        int size = Math.max(1, Math.min(limit, 50));
        String sql = "SELECT o.id, o.order_no, o.fault_type, o.status, o.priority, o.created_at,"
                + " o.room, o.owner_name, o.description, o.assigned_worker_name"
                + " FROM repair_order o WHERE o.community_id = ? AND o.building = ? AND o.draft = 0"
                + " ORDER BY o.created_at DESC, o.id DESC LIMIT " + size;
        return queryList(sql, new ArrayList<>(Arrays.asList(communityId, code)), rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("orderNo", rs.getString("order_no"));
            m.put("faultType", rs.getString("fault_type"));
            m.put("status", rs.getInt("status"));
            m.put("priority", rs.getInt("priority"));
            m.put("createdAt", rs.getString("created_at"));
            m.put("room", rs.getString("room"));
            m.put("ownerName", rs.getString("owner_name"));
            m.put("description", rs.getString("description"));
            m.put("assignedWorkerName", rs.getString("assigned_worker_name"));
            return m;
        });
    }

    public List<Map<String, Object>> listEquipmentByBuilding(String code, int communityId) throws SQLException {
        String sql = "SELECT e.id, e.code, e.name, e.category, e.status, e.location, e.owner_name"
                + " FROM equipment e WHERE e.community_id = ? AND e.location LIKE CONCAT(?, ' %') ORDER BY e.id ASC";
        return queryList(sql, new ArrayList<>(Arrays.asList(communityId, code)), rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("code", rs.getString("code"));
            m.put("name", rs.getString("name"));
            m.put("category", rs.getString("category"));
            m.put("status", rs.getInt("status"));
            m.put("location", rs.getString("location"));
            m.put("ownerName", rs.getString("owner_name"));
            return m;
        });
    }

    /** 楼栋内消防设施数（按位置/名称「N号楼」前缀匹配）。 */
    public int countFireByBuilding(String code, int communityId) throws SQLException {
        String number = code == null ? "" : code.replaceAll("^\\D+", "");
        if (number.isEmpty()) {
            return 0;
        }
        String pattern = number + "号楼%";
        String sql = "SELECT COUNT(*) FROM fire_facility f WHERE f.community_id = ?"
                + " AND (f.location LIKE ? OR f.name LIKE ?)";
        return queryCount(sql, new ArrayList<>(Arrays.asList(communityId, pattern, pattern)));
    }

    public int countElevatorsByBuilding(String code, int communityId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM elevator_check e WHERE e.community_id = ? AND e.building = ?";
        return queryCount(sql, new ArrayList<>(Arrays.asList(communityId, code)));
    }

    /** 楼栋设备关联的启用巡检计划数。 */
    public int countInspectionPlansByBuilding(String code, int communityId) throws SQLException {
        String sql = "SELECT COUNT(DISTINCT p.id) FROM inspection_plan p"
                + " JOIN equipment e ON e.id = p.equipment_id AND e.community_id = p.community_id"
                + " WHERE p.community_id = ? AND p.enabled = 1 AND e.location LIKE CONCAT(?, ' %')";
        return queryCount(sql, new ArrayList<>(Arrays.asList(communityId, code)));
    }

    // ==================== 小区总览聚合（v9） ====================

    public Map<String, Object> buildingStats() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS building_total, COALESCE(SUM(b.units), 0) AS unit_total,"
                        + " COALESCE(SUM(b.floors), 0) AS floor_total, COALESCE(SUM(b.households), 0) AS household_total,"
                        + " COALESCE(SUM(b.area), 0) AS area_total FROM building b WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "b");
        Map<String, Object> row = queryOne(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("buildingTotal", rs.getInt("building_total"));
            m.put("unitTotal", rs.getInt("unit_total"));
            m.put("floorTotal", rs.getInt("floor_total"));
            m.put("householdTotal", rs.getInt("household_total"));
            m.put("areaTotal", Math.round(rs.getDouble("area_total") * 10.0) / 10.0);
            return m;
        });
        return row == null ? new LinkedHashMap<>() : row;
    }

    public Map<String, Object> ownerStats() throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ownerTotal", countScoped("SELECT COUNT(*) FROM owner o WHERE 1=1", "o"));
        m.put("memberTotal", countScoped("SELECT COUNT(*) FROM owner_member m WHERE 1=1", "m"));
        m.put("tenantCount", countScoped("SELECT COUNT(*) FROM owner_member m WHERE m.is_tenant = 1", "m"));
        m.put("vehicleTotal", countScoped("SELECT COUNT(*) FROM vehicle v WHERE 1=1", "v"));
        return m;
    }

    public Map<String, Object> staffStats() throws SQLException {
        int workers = countScoped("SELECT COUNT(*) FROM worker w WHERE 1=1", "w");
        int otherStaff = countScoped("SELECT COUNT(*) FROM staff s WHERE 1=1", "s");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("workerTotal", workers);
        m.put("staffOnlyTotal", otherStaff);
        m.put("staffTotal", workers + otherStaff);
        return m;
    }

    /** 工单统计（不含草稿）：待处理/处理中/已完成/已取消 + 按 urgent_level 响应时限判定的按时完成数。 */
    public Map<String, Object> orderStats() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total,"
                        + " COALESCE(SUM(CASE WHEN o.status = 0 THEN 1 ELSE 0 END), 0) AS pending,"
                        + " COALESCE(SUM(CASE WHEN o.status = 1 THEN 1 ELSE 0 END), 0) AS processing,"
                        + " COALESCE(SUM(CASE WHEN o.status = 2 THEN 1 ELSE 0 END), 0) AS done,"
                        + " COALESCE(SUM(CASE WHEN o.status = 3 THEN 1 ELSE 0 END), 0) AS cancelled,"
                        + " COALESCE(SUM(CASE WHEN o.status = 2 AND o.finished_at IS NOT NULL"
                        + "   AND TIMESTAMPDIFF(MINUTE, o.created_at, o.finished_at) <= COALESCE(l.response_hours, 24) * 60"
                        + "   THEN 1 ELSE 0 END), 0) AS on_time_done"
                        + " FROM repair_order o"
                        + " LEFT JOIN urgent_level l ON l.level_key = CASE WHEN o.priority >= 2 THEN 'URGENT'"
                        + "   WHEN o.priority = 1 THEN 'EMERGENCY' ELSE 'NORMAL' END"
                        + " WHERE o.draft = 0");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "o");
        Map<String, Object> m = queryOne(sql.toString(), params, rs -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("ordersTotal", rs.getInt("total"));
            row.put("ordersPending", rs.getInt("pending"));
            row.put("ordersProcessing", rs.getInt("processing"));
            row.put("ordersDone", rs.getInt("done"));
            row.put("ordersCancelled", rs.getInt("cancelled"));
            row.put("onTimeDone", rs.getInt("on_time_done"));
            return row;
        });
        return m == null ? new LinkedHashMap<>() : m;
    }

    public Map<String, Object> evaluationStats() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS cnt, COALESCE(AVG(e.score), 0) AS avg_score FROM evaluation e WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "e");
        Map<String, Object> m = queryOne(sql.toString(), params, rs -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("evalCount", rs.getInt("cnt"));
            row.put("satisfaction", Math.round(rs.getDouble("avg_score") * 10.0) / 10.0);
            return row;
        });
        return m == null ? new LinkedHashMap<>() : m;
    }

    public Map<String, Object> equipmentStats() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total,"
                        + " COALESCE(SUM(CASE WHEN e.status = 0 THEN 1 ELSE 0 END), 0) AS good,"
                        + " COALESCE(SUM(CASE WHEN e.status = 1 THEN 1 ELSE 0 END), 0) AS repairing,"
                        + " COALESCE(SUM(CASE WHEN e.status = 2 THEN 1 ELSE 0 END), 0) AS stopped"
                        + " FROM equipment e WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "e");
        Map<String, Object> m = queryOne(sql.toString(), params, rs -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("equipmentTotal", rs.getInt("total"));
            row.put("equipmentGood", rs.getInt("good"));
            row.put("equipmentRepairing", rs.getInt("repairing"));
            row.put("equipmentStopped", rs.getInt("stopped"));
            return row;
        });
        return m == null ? new LinkedHashMap<>() : m;
    }

    public Map<String, Object> inspectionStats() throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("inspectionPlanTotal", countScoped(
                "SELECT COUNT(*) FROM inspection_plan p WHERE p.enabled = 1", "p"));
        m.put("inspectionOverdue", countScoped(
                "SELECT COUNT(*) FROM inspection_plan p WHERE p.enabled = 1 AND p.next_date IS NOT NULL AND p.next_date < CURDATE()", "p"));
        m.put("inspectionToday", countScoped(
                "SELECT COUNT(*) FROM inspection_plan p WHERE p.enabled = 1 AND p.next_date = CURDATE()", "p"));

        StringBuilder monthSql = new StringBuilder(
                "SELECT COUNT(DISTINCT r.plan_id) FROM inspection_record r"
                        + " JOIN inspection_plan p ON p.id = r.plan_id AND p.community_id = r.community_id"
                        + " WHERE p.enabled = 1 AND r.check_time >= DATE_FORMAT(CURDATE(), '%Y-%m-01')"
                        + " AND r.check_time < DATE_FORMAT(DATE_ADD(CURDATE(), INTERVAL 1 MONTH), '%Y-%m-01')");
        List<Object> monthParams = new ArrayList<>();
        appendScope(monthSql, monthParams, "r");
        appendScope(monthSql, monthParams, "p");
        m.put("inspectedPlansMonth", queryCount(monthSql.toString(), monthParams));

        m.put("inspectionRecordsMonth", countScoped(
                "SELECT COUNT(*) FROM inspection_record r WHERE r.check_time >= DATE_FORMAT(CURDATE(), '%Y-%m-01')", "r"));
        m.put("inspectionAbnormalMonth", countScoped(
                "SELECT COUNT(*) FROM inspection_record r WHERE r.check_time >= DATE_FORMAT(CURDATE(), '%Y-%m-01') AND r.result = '异常'", "r"));

        m.put("elevatorTotal", countScoped("SELECT COUNT(*) FROM elevator_check e WHERE 1=1", "e"));
        m.put("elevatorOverdue", countScoped(
                "SELECT COUNT(*) FROM elevator_check e WHERE e.next_check_date IS NOT NULL AND e.next_check_date < CURDATE()", "e"));
        return m;
    }

    public Map<String, Object> fireStats() throws SQLException {
        int total = countScoped("SELECT COUNT(*) FROM fire_facility f WHERE 1=1", "f");
        int expired = countScoped(
                "SELECT COUNT(*) FROM fire_facility f WHERE f.expire_date IS NOT NULL AND f.expire_date < CURDATE()", "f");
        int expiring = countScoped(
                "SELECT COUNT(*) FROM fire_facility f WHERE f.expire_date IS NOT NULL"
                        + " AND f.expire_date >= CURDATE() AND f.expire_date <= DATE_ADD(CURDATE(), INTERVAL 30 DAY)", "f");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("fireTotal", total);
        m.put("fireExpired", expired);
        m.put("fireExpiring", expiring);
        return m;
    }

    public Map<String, Object> feeStats() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS bill_count,"
                        + " COALESCE(SUM(b.amount), 0) AS amount,"
                        + " COALESCE(SUM(b.paid_amount), 0) AS paid,"
                        + " COALESCE(SUM(GREATEST(b.amount - b.paid_amount, 0)), 0) AS unpaid,"
                        + " COALESCE(SUM(CASE WHEN b.status = 0 THEN 1 ELSE 0 END), 0) AS unpaid_count,"
                        + " COALESCE(SUM(CASE WHEN b.status = 1 THEN 1 ELSE 0 END), 0) AS paid_count,"
                        + " COALESCE(SUM(CASE WHEN b.status = 0 AND b.due_date IS NOT NULL AND b.due_date < CURDATE() THEN 1 ELSE 0 END), 0) AS overdue_count,"
                        + " COALESCE(SUM(CASE WHEN b.status = 0 AND b.due_date IS NOT NULL AND b.due_date < CURDATE()"
                        + "   THEN GREATEST(b.amount - b.paid_amount, 0) ELSE 0 END), 0) AS overdue_amount"
                        + " FROM fee_bill b WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "b");
        Map<String, Object> m = queryOne(sql.toString(), params, rs -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("feeAmount", round2(rs.getDouble("amount")));
            row.put("feePaid", round2(rs.getDouble("paid")));
            row.put("feeUnpaid", round2(rs.getDouble("unpaid")));
            row.put("feePaidCount", rs.getInt("paid_count"));
            row.put("feeUnpaidCount", rs.getInt("unpaid_count"));
            row.put("feeOverdueCount", rs.getInt("overdue_count"));
            row.put("feeOverdueAmount", round2(rs.getDouble("overdue_amount")));
            row.put("billCount", rs.getInt("bill_count"));
            return row;
        });
        return m == null ? new LinkedHashMap<>() : m;
    }

    public Map<String, Object> renovationStats() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total,"
                        + " COALESCE(SUM(CASE WHEN r.status = 0 THEN 1 ELSE 0 END), 0) AS pending,"
                        + " COALESCE(SUM(CASE WHEN r.status = 1 THEN 1 ELSE 0 END), 0) AS doing,"
                        + " COALESCE(SUM(CASE WHEN r.status = 1 AND r.end_date IS NOT NULL AND r.end_date < CURDATE() THEN 1 ELSE 0 END), 0) AS overdue,"
                        + " COALESCE(SUM(CASE WHEN r.status = 2 THEN 1 ELSE 0 END), 0) AS done,"
                        + " COALESCE(SUM(CASE WHEN r.status = 3 THEN 1 ELSE 0 END), 0) AS rejected"
                        + " FROM renovation r WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "r");
        Map<String, Object> m = queryOne(sql.toString(), params, rs -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("renovationTotal", rs.getInt("total"));
            row.put("renovationPending", rs.getInt("pending"));
            row.put("renovationDoing", rs.getInt("doing"));
            row.put("renovationOverdue", rs.getInt("overdue"));
            row.put("renovationDone", rs.getInt("done"));
            row.put("renovationRejected", rs.getInt("rejected"));
            return row;
        });
        return m == null ? new LinkedHashMap<>() : m;
    }

    public Map<String, Object> voteStats() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total,"
                        + " COALESCE(SUM(CASE WHEN v.status <> 2 AND v.start_date <= CURDATE() AND v.end_date >= CURDATE() THEN 1 ELSE 0 END), 0) AS ongoing,"
                        + " COALESCE(SUM(CASE WHEN v.status <> 2 AND v.start_date > CURDATE() THEN 1 ELSE 0 END), 0) AS upcoming,"
                        + " COALESCE(SUM(CASE WHEN v.status = 2 OR v.end_date < CURDATE() THEN 1 ELSE 0 END), 0) AS ended"
                        + " FROM vote v WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "v");
        Map<String, Object> m = queryOne(sql.toString(), params, rs -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("voteTotal", rs.getInt("total"));
            row.put("voteOngoing", rs.getInt("ongoing"));
            row.put("voteUpcoming", rs.getInt("upcoming"));
            row.put("voteEnded", rs.getInt("ended"));
            return row;
        });
        Map<String, Object> out = m == null ? new LinkedHashMap<>() : m;

        out.put("ballotTotal", countScoped("SELECT COUNT(*) FROM vote_ballot b WHERE 1=1", "b"));

        // 参与率分子：投过至少一个「进行中/已结束」议题的业主数（未开始议题的票不计入）
        StringBuilder votedSql = new StringBuilder(
                "SELECT COUNT(DISTINCT b.owner_id) FROM vote_ballot b"
                        + " JOIN vote v ON v.id = b.vote_id AND v.community_id = b.community_id"
                        + " WHERE (v.status IN (1, 2) OR v.start_date <= CURDATE())");
        List<Object> votedParams = new ArrayList<>();
        appendScope(votedSql, votedParams, "b");
        appendScope(votedSql, votedParams, "v");
        out.put("ownerVotedCount", queryCount(votedSql.toString(), votedParams));
        return out;
    }
}
