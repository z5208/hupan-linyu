package com.hupanlinyu.dao;

import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 设施设备模块数据访问：设备台账、巡检计划/记录、维保工单。
 * 表：equipment / inspection_plan / inspection_record / maintenance_order。
 * 查询一律按 Ctx 当前小区收窄；子记录的 community_id 由 Service 传入主记录所属小区。
 */
public class FacilityDao extends BaseDao {

    private static final String EQUIP_SELECT = "SELECT e.*, "
            + "(SELECT COUNT(*) FROM inspection_plan p WHERE p.equipment_id = e.id) AS plan_count, "
            + "(SELECT COUNT(*) FROM maintenance_order m WHERE m.equipment_id = e.id AND m.status IN (0,1)) AS open_maint_count "
            + "FROM equipment e";

    // ==================== 通用小工具 ====================

    private static String nvl(String v) {
        return v == null ? "" : v;
    }

    private static Integer nullableInt(ResultSet rs, String col) throws SQLException {
        Object v = rs.getObject(col);
        return v == null ? null : ((Number) v).intValue();
    }

    /** 追加小区范围条件（系统管理员/全部小区时不过滤） */
    private static void scope(StringBuilder sql, List<Object> params, String column) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(column).append(" = ?");
            params.add(Ctx.communityId());
        }
    }

    // ==================== 设备台账 ====================

    private Map<String, Object> mapEquipment(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("code", rs.getString("code"));
        m.put("name", rs.getString("name"));
        m.put("category", rs.getString("category"));
        m.put("location", nvl(rs.getString("location")));
        m.put("brand", nvl(rs.getString("brand")));
        m.put("model", nvl(rs.getString("model")));
        m.put("startDate", rs.getString("start_date"));
        m.put("status", rs.getInt("status"));
        m.put("ownerId", nullableInt(rs, "owner_id"));
        m.put("ownerName", nvl(rs.getString("owner_name")));
        m.put("inspectCycle", rs.getInt("inspect_cycle"));
        m.put("remark", nvl(rs.getString("remark")));
        m.put("communityId", rs.getInt("community_id"));
        m.put("planCount", rs.getInt("plan_count"));
        m.put("openMaintCount", rs.getInt("open_maint_count"));
        return m;
    }

    public List<Map<String, Object>> listEquipment(String keyword, String category, Integer status) throws SQLException {
        StringBuilder sql = new StringBuilder(EQUIP_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        scope(sql, params, "e.community_id");
        if (keyword != null && !keyword.isEmpty()) {
            String like = "%" + keyword + "%";
            sql.append(" AND (e.code LIKE ? OR e.name LIKE ? OR e.location LIKE ? OR e.brand LIKE ? OR e.model LIKE ? OR e.owner_name LIKE ?)");
            for (int i = 0; i < 6; i++) {
                params.add(like);
            }
        }
        if (category != null && !category.isEmpty()) {
            sql.append(" AND e.category = ?");
            params.add(category);
        }
        if (status != null) {
            sql.append(" AND e.status = ?");
            params.add(status);
        }
        sql.append(" ORDER BY e.id ASC");
        return queryList(sql.toString(), params, this::mapEquipment);
    }

    public Map<String, Object> findEquipment(int id) throws SQLException {
        StringBuilder sql = new StringBuilder(EQUIP_SELECT).append(" WHERE e.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "e.community_id");
        return queryOne(sql.toString(), params, this::mapEquipment);
    }

    /** 设备编号全局唯一（uk_equipment_code），排除自身后判断是否重复 */
    public boolean equipmentCodeExists(String code, Integer excludeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM equipment WHERE code = ?" + (excludeId == null ? "" : " AND id <> ?");
        List<Object> params = new ArrayList<>();
        params.add(code);
        if (excludeId != null) {
            params.add(excludeId);
        }
        return queryCount(sql, params) > 0;
    }

    public int insertEquipment(String code, String name, String category, String location, String brand, String model,
                               String startDate, int status, Integer ownerId, String ownerName, int inspectCycle,
                               String remark, int communityId) throws SQLException {
        String sql = "INSERT INTO equipment(code, name, category, location, brand, model, start_date, status, owner_id, owner_name, inspect_cycle, remark, community_id)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)";
        List<Object> params = Arrays.asList(code, name, category, location, brand, model, startDate, status,
                ownerId, ownerName, inspectCycle, remark, communityId);
        return insertAndReturnKey(sql, params);
    }

    public int updateEquipment(int id, String code, String name, String category, String location, String brand,
                               String model, String startDate, int status, Integer ownerId, String ownerName,
                               int inspectCycle, String remark) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE equipment SET code = ?, name = ?, category = ?, location = ?, brand = ?, model = ?,"
                + " start_date = ?, status = ?, owner_id = ?, owner_name = ?, inspect_cycle = ?, remark = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(code, name, category, location, brand, model, startDate,
                status, ownerId, ownerName, inspectCycle, remark, id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int deleteEquipment(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM equipment WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int deletePlansByEquipment(int equipmentId) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM inspection_plan WHERE equipment_id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(equipmentId));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int deleteInspectionsByEquipment(int equipmentId) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM inspection_record WHERE equipment_id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(equipmentId));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int updateEquipmentStatus(int id, int status) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE equipment SET status = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(status, id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    // ==================== 巡检计划 ====================

    private Map<String, Object> mapPlan(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("equipmentId", rs.getInt("equipment_id"));
        m.put("equipmentName", nvl(rs.getString("equipment_name")));
        m.put("checkItem", nvl(rs.getString("check_item")));
        m.put("frequency", rs.getString("frequency"));
        m.put("nextDate", rs.getString("next_date"));
        m.put("ownerId", nullableInt(rs, "owner_id"));
        m.put("ownerName", nvl(rs.getString("owner_name")));
        m.put("enabled", rs.getInt("enabled"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listPlans(Integer equipmentId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM inspection_plan WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (equipmentId != null) {
            sql.append(" AND equipment_id = ?");
            params.add(equipmentId);
        }
        scope(sql, params, "community_id");
        sql.append(" ORDER BY next_date IS NULL, next_date ASC, id ASC");
        return queryList(sql.toString(), params, this::mapPlan);
    }

    public Map<String, Object> findPlan(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM inspection_plan WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "community_id");
        return queryOne(sql.toString(), params, this::mapPlan);
    }

    public int insertPlan(int equipmentId, String equipmentName, String checkItem, String frequency, String nextDate,
                          Integer ownerId, String ownerName, int enabled, int communityId) throws SQLException {
        String sql = "INSERT INTO inspection_plan(equipment_id, equipment_name, check_item, frequency, next_date, owner_id, owner_name, enabled, community_id)"
                + " VALUES(?,?,?,?,?,?,?,?,?)";
        List<Object> params = Arrays.asList(equipmentId, equipmentName, checkItem, frequency, nextDate,
                ownerId, ownerName, enabled, communityId);
        return insertAndReturnKey(sql, params);
    }

    public int updatePlan(int id, int equipmentId, String equipmentName, String checkItem, String frequency,
                          String nextDate, Integer ownerId, String ownerName, int enabled) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE inspection_plan SET equipment_id = ?, equipment_name = ?, check_item = ?, frequency = ?,"
                + " next_date = ?, owner_id = ?, owner_name = ?, enabled = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(equipmentId, equipmentName, checkItem, frequency,
                nextDate, ownerId, ownerName, enabled, id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int updatePlanNextDate(int id, String nextDate) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE inspection_plan SET next_date = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(nextDate, id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int deletePlan(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM inspection_plan WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    // ==================== 巡检记录 ====================

    private Map<String, Object> mapInspection(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("planId", nullableInt(rs, "plan_id"));
        m.put("equipmentId", nullableInt(rs, "equipment_id"));
        m.put("equipmentName", nvl(rs.getString("equipment_name")));
        m.put("checkItem", nvl(rs.getString("check_item")));
        m.put("inspectorId", nullableInt(rs, "inspector_id"));
        m.put("inspectorName", nvl(rs.getString("inspector_name")));
        m.put("checkTime", rs.getString("check_time"));
        m.put("result", rs.getString("result"));
        m.put("remark", nvl(rs.getString("remark")));
        m.put("photos", nvl(rs.getString("photos")));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listInspections(Integer planId, Integer equipmentId, String result,
                                                     Integer inspectorId, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM inspection_record WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (planId != null) {
            sql.append(" AND plan_id = ?");
            params.add(planId);
        }
        if (equipmentId != null) {
            sql.append(" AND equipment_id = ?");
            params.add(equipmentId);
        }
        if (result != null && !result.isEmpty()) {
            sql.append(" AND result = ?");
            params.add(result);
        }
        if (inspectorId != null) {
            sql.append(" AND inspector_id = ?");
            params.add(inspectorId);
        }
        scope(sql, params, "community_id");
        sql.append(" ORDER BY check_time DESC, id DESC LIMIT ?");
        params.add(limit);
        return queryList(sql.toString(), params, this::mapInspection);
    }

    public int insertInspection(int planId, int equipmentId, String equipmentName, String checkItem, int inspectorId,
                                String inspectorName, String result, String remark, String photosJson,
                                int communityId) throws SQLException {
        String sql = "INSERT INTO inspection_record(plan_id, equipment_id, equipment_name, check_item, inspector_id, inspector_name,"
                + " check_time, result, remark, photos, community_id) VALUES(?,?,?,?,?,?,NOW(),?,?,?,?)";
        List<Object> params = Arrays.asList(planId, equipmentId, equipmentName, checkItem, inspectorId, inspectorName,
                result, remark, photosJson, communityId);
        return insertAndReturnKey(sql, params);
    }

    public int countInspections(Integer inspectorId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM inspection_record WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (inspectorId != null) {
            sql.append(" AND inspector_id = ?");
            params.add(inspectorId);
        }
        scope(sql, params, "community_id");
        return queryCount(sql.toString(), params);
    }

    // ==================== 维保工单 ====================

    private Map<String, Object> mapMaintenance(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("orderNo", rs.getString("order_no"));
        m.put("equipmentId", nullableInt(rs, "equipment_id"));
        m.put("equipmentName", nvl(rs.getString("equipment_name")));
        m.put("title", rs.getString("title"));
        m.put("faultDesc", nvl(rs.getString("fault_desc")));
        m.put("priority", rs.getInt("priority"));
        m.put("status", rs.getInt("status"));
        m.put("assigneeId", nullableInt(rs, "assignee_id"));
        m.put("assigneeName", nvl(rs.getString("assignee_name")));
        m.put("planDate", rs.getString("plan_date"));
        m.put("finishedAt", rs.getString("finished_at"));
        m.put("result", nvl(rs.getString("result")));
        m.put("createdAt", rs.getString("created_at"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listMaintenance(Integer status, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM maintenance_order WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status);
        }
        if (keyword != null && !keyword.isEmpty()) {
            String like = "%" + keyword + "%";
            sql.append(" AND (order_no LIKE ? OR equipment_name LIKE ? OR title LIKE ? OR fault_desc LIKE ? OR assignee_name LIKE ?)");
            for (int i = 0; i < 5; i++) {
                params.add(like);
            }
        }
        scope(sql, params, "community_id");
        sql.append(" ORDER BY status ASC, created_at DESC, id DESC");
        return queryList(sql.toString(), params, this::mapMaintenance);
    }

    public Map<String, Object> findMaintenance(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM maintenance_order WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "community_id");
        return queryOne(sql.toString(), params, this::mapMaintenance);
    }

    public boolean maintenanceOrderNoExists(String orderNo) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM maintenance_order WHERE order_no = ?", Arrays.asList(orderNo)) > 0;
    }

    public int insertMaintenance(String orderNo, Integer equipmentId, String equipmentName, String title, String faultDesc,
                                 int priority, int status, Integer assigneeId, String assigneeName, String planDate,
                                 String finishedAt, String result, int communityId) throws SQLException {
        String sql = "INSERT INTO maintenance_order(order_no, equipment_id, equipment_name, title, fault_desc, priority, status,"
                + " assignee_id, assignee_name, plan_date, finished_at, result, community_id)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)";
        List<Object> params = Arrays.asList(orderNo, equipmentId, equipmentName, title, faultDesc, priority, status,
                assigneeId, assigneeName, planDate, finishedAt, result, communityId);
        return insertAndReturnKey(sql, params);
    }

    public int updateMaintenance(int id, Integer equipmentId, String equipmentName, String title, String faultDesc,
                                 int priority, int status, Integer assigneeId, String assigneeName, String planDate,
                                 String finishedAt, String result) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE maintenance_order SET equipment_id = ?, equipment_name = ?, title = ?, fault_desc = ?,"
                + " priority = ?, status = ?, assignee_id = ?, assignee_name = ?, plan_date = ?, finished_at = ?, result = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(equipmentId, equipmentName, title, faultDesc, priority, status,
                assigneeId, assigneeName, planDate, finishedAt, result, id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int deleteMaintenance(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM maintenance_order WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    /** 开始处理：仅 待处理(0) → 处理中(1) */
    public int startMaintenance(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE maintenance_order SET status = 1 WHERE id = ? AND status = 0");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    /** 完成工单：待处理/处理中 → 已完成(2)，写入完成时间与处理结果 */
    public int finishMaintenance(int id, String result) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE maintenance_order SET status = 2, finished_at = NOW(), result = ? WHERE id = ? AND status IN (0,1)");
        List<Object> params = new ArrayList<>(Arrays.asList(result, id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }
}
