package com.hupanlinyu.dao;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 保安业务数据访问：排班、巡逻点、巡逻记录、访客、事件（v5）。
 * 列表查询均按 Ctx 收窄小区范围；插入时写入 Ctx.communityId()。
 */
public class SecurityDao extends BaseDao {

    // ==================== 通用助手 ====================

    private void appendScope(StringBuilder sql, List<Object> params, String alias) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(alias).append(".community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    private List<String> parsePhotos(String raw) {
        List<String> list = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) {
            return list;
        }
        try {
            JsonElement el = JsonParser.parseString(raw);
            if (el.isJsonArray()) {
                for (JsonElement item : el.getAsJsonArray()) {
                    if (item != null && item.isJsonPrimitive()) {
                        String value = item.getAsString();
                        if (value != null && !value.isEmpty()) {
                            list.add(value);
                        }
                    }
                }
            } else if (el.isJsonPrimitive()) {
                list.add(el.getAsString());
            }
        } catch (Exception ignored) {
            // 历史脏数据不阻断列表查询
        }
        return list;
    }

    private Integer nullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    // ==================== 排班 ====================

    private Map<String, Object> mapShift(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("date", rs.getString("date"));
        m.put("shift", rs.getString("shift"));
        m.put("staffId", nullableInt(rs, "staff_id"));
        m.put("staffName", rs.getString("staff_name"));
        m.put("post", rs.getString("post"));
        m.put("phone", rs.getString("phone"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listShifts(String startDate, String endDate) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM security_shift s WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (startDate != null && !startDate.isEmpty()) {
            sql.append(" AND s.date >= ?");
            params.add(startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            sql.append(" AND s.date <= ?");
            params.add(endDate);
        }
        appendScope(sql, params, "s");
        sql.append(" ORDER BY s.date ASC, FIELD(s.shift, 'MORNING', 'EVENING', 'NIGHT'), s.id ASC");
        return queryList(sql.toString(), params, this::mapShift);
    }

    public Map<String, Object> findShift(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM security_shift s WHERE s.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "s");
        return queryOne(sql.toString(), params, this::mapShift);
    }

    public int insertShift(String date, String shift, int staffId, String staffName,
                           String post, String phone) throws SQLException {
        String sql = "INSERT INTO security_shift(date, shift, staff_id, staff_name, post, phone, community_id)"
                + " VALUES(?,?,?,?,?,?,?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                date, shift, staffId, staffName, post, phone, Ctx.communityId())));
    }

    public int updateShift(int id, String date, String shift, int staffId, String staffName,
                           String post, String phone) throws SQLException {
        String sql = "UPDATE security_shift SET date = ?, shift = ?, staff_id = ?, staff_name = ?, post = ?, phone = ?"
                + " WHERE id = ?";
        return execute(sql, new ArrayList<>(Arrays.asList(
                date, shift, staffId, staffName, post, phone, id)));
    }

    public int deleteShift(int id) throws SQLException {
        return execute("DELETE FROM security_shift WHERE id = ?", new ArrayList<>(Arrays.asList(id)));
    }

    // ==================== 人员（staff 表，保安下拉） ====================

    private Map<String, Object> mapStaff(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("userId", nullableInt(rs, "user_id"));
        m.put("staffNo", rs.getString("staff_no"));
        m.put("name", rs.getString("name"));
        m.put("post", rs.getString("post"));
        m.put("jobTitle", rs.getString("job_title"));
        m.put("phone", rs.getString("phone"));
        m.put("hireDate", rs.getString("hire_date"));
        m.put("status", rs.getInt("status"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listStaff(String post) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM staff s WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (post != null && !post.isEmpty()) {
            sql.append(" AND s.post = ?");
            params.add(post);
        }
        appendScope(sql, params, "s");
        sql.append(" ORDER BY s.status DESC, s.id ASC");
        return queryList(sql.toString(), params, this::mapStaff);
    }

    public Map<String, Object> findStaffById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM staff s WHERE s.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "s");
        return queryOne(sql.toString(), params, this::mapStaff);
    }

    public Map<String, Object> findStaffByUserId(int userId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM staff s WHERE s.user_id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(userId));
        appendScope(sql, params, "s");
        sql.append(" ORDER BY s.id ASC LIMIT 1");
        return queryOne(sql.toString(), params, this::mapStaff);
    }

    // ==================== 巡逻人员排班（v8） ====================

    private Map<String, Object> mapPatrolShift(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("date", rs.getString("date"));
        m.put("shift", rs.getString("shift"));
        m.put("staffId", nullableInt(rs, "staff_id"));
        m.put("staffName", rs.getString("staff_name"));
        m.put("area", rs.getString("area"));
        m.put("phone", rs.getString("phone"));
        m.put("note", rs.getString("note"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listPatrolShifts(String startDate, String endDate) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM patrol_shift s WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (startDate != null && !startDate.isEmpty()) {
            sql.append(" AND s.date >= ?");
            params.add(startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            sql.append(" AND s.date <= ?");
            params.add(endDate);
        }
        appendScope(sql, params, "s");
        sql.append(" ORDER BY s.date ASC, FIELD(s.shift, 'MORNING', 'EVENING', 'NIGHT'), s.id ASC");
        return queryList(sql.toString(), params, this::mapPatrolShift);
    }

    public Map<String, Object> findPatrolShift(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM patrol_shift s WHERE s.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "s");
        return queryOne(sql.toString(), params, this::mapPatrolShift);
    }

    public int insertPatrolShift(String date, String shift, int staffId, String staffName, String area,
                                 String phone, String note) throws SQLException {
        String sql = "INSERT INTO patrol_shift(date, shift, staff_id, staff_name, area, phone, note, community_id)"
                + " VALUES(?,?,?,?,?,?,?,?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                date, shift, staffId, staffName, area, phone, note, Ctx.communityId())));
    }

    public int updatePatrolShift(int id, String date, String shift, int staffId, String staffName, String area,
                                 String phone, String note) throws SQLException {
        String sql = "UPDATE patrol_shift SET date = ?, shift = ?, staff_id = ?, staff_name = ?, area = ?, phone = ?, note = ?"
                + " WHERE id = ?";
        return execute(sql, new ArrayList<>(Arrays.asList(
                date, shift, staffId, staffName, area, phone, note, id)));
    }

    public int deletePatrolShift(int id) throws SQLException {
        return execute("DELETE FROM patrol_shift WHERE id = ?", new ArrayList<>(Arrays.asList(id)));
    }

    // ==================== 巡逻点 ====================

    /** 巡逻点字段 + 最近一次巡逻时间/结果/巡逻人（工作台与台账共用）。 */
    private static final String POINT_SELECT = "SELECT p.*,"
            + " (SELECT MAX(pr.patrol_time) FROM patrol_record pr WHERE pr.point_id = p.id) AS last_patrol_time,"
            + " (SELECT pr.status FROM patrol_record pr WHERE pr.point_id = p.id"
            + "   ORDER BY pr.patrol_time DESC, pr.id DESC LIMIT 1) AS last_patrol_status,"
            + " (SELECT pr.guard_name FROM patrol_record pr WHERE pr.point_id = p.id"
            + "   ORDER BY pr.patrol_time DESC, pr.id DESC LIMIT 1) AS last_patrol_guard_name"
            + " FROM patrol_point p WHERE 1=1";

    private Map<String, Object> mapPoint(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("name", rs.getString("name"));
        m.put("location", rs.getString("location"));
        m.put("area", rs.getString("area"));
        m.put("sortNo", rs.getInt("sort_no"));
        m.put("enabled", rs.getInt("enabled") == 1);
        m.put("lastPatrolTime", rs.getString("last_patrol_time"));
        m.put("lastPatrolStatus", rs.getString("last_patrol_status"));
        m.put("lastPatrolGuardName", rs.getString("last_patrol_guard_name"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listPoints() throws SQLException {
        StringBuilder sql = new StringBuilder(POINT_SELECT);
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "p");
        sql.append(" ORDER BY p.sort_no ASC, p.id ASC");
        return queryList(sql.toString(), params, this::mapPoint);
    }

    public Map<String, Object> findPoint(int id) throws SQLException {
        StringBuilder sql = new StringBuilder(POINT_SELECT);
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        sql.append(" AND p.id = ?");
        appendScope(sql, params, "p");
        return queryOne(sql.toString(), params, this::mapPoint);
    }

    public int insertPoint(String name, String location, String area, int sortNo, boolean enabled)
            throws SQLException {
        String sql = "INSERT INTO patrol_point(name, location, area, sort_no, enabled, community_id)"
                + " VALUES(?,?,?,?,?,?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                name, location, area, sortNo, enabled ? 1 : 0, Ctx.communityId())));
    }

    public int updatePoint(int id, String name, String location, String area, int sortNo, boolean enabled)
            throws SQLException {
        String sql = "UPDATE patrol_point SET name = ?, location = ?, area = ?, sort_no = ?, enabled = ? WHERE id = ?";
        return execute(sql, new ArrayList<>(Arrays.asList(
                name, location, area, sortNo, enabled ? 1 : 0, id)));
    }

    public int deletePoint(int id) throws SQLException {
        return execute("DELETE FROM patrol_point WHERE id = ?", new ArrayList<>(Arrays.asList(id)));
    }

    // ==================== 巡逻记录 ====================

    private Map<String, Object> mapPatrol(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("pointId", nullableInt(rs, "point_id"));
        m.put("pointName", rs.getString("point_name"));
        m.put("guardId", nullableInt(rs, "guard_id"));
        m.put("guardName", rs.getString("guard_name"));
        m.put("patrolTime", rs.getString("patrol_time"));
        m.put("status", rs.getString("status"));
        m.put("remark", rs.getString("remark"));
        m.put("photos", parsePhotos(rs.getString("photos")));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listPatrol(String date, String status, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM patrol_record pr WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (date != null && !date.isEmpty()) {
            sql.append(" AND DATE(pr.patrol_time) = ?");
            params.add(date);
        }
        if (status != null && !status.isEmpty()) {
            sql.append(" AND pr.status = ?");
            params.add(status);
        }
        appendScope(sql, params, "pr");
        sql.append(" ORDER BY pr.patrol_time DESC, pr.id DESC LIMIT ?");
        params.add(limit);
        return queryList(sql.toString(), params, this::mapPatrol);
    }

    /** 当前登录人最近记录：兼容历史种子（guard_id=staff.id）与新记录（guard_id=user.id）。 */
    public List<Map<String, Object>> listMyPatrol(int userId, String guardName, Integer staffId, int limit)
            throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM patrol_record pr WHERE (pr.guard_id = ? OR pr.guard_name = ?");
        List<Object> params = new ArrayList<>();
        params.add(userId);
        params.add(guardName == null ? "" : guardName);
        if (staffId != null) {
            sql.append(" OR pr.guard_id = ?");
            params.add(staffId);
        }
        sql.append(")");
        appendScope(sql, params, "pr");
        sql.append(" ORDER BY pr.patrol_time DESC, pr.id DESC LIMIT ?");
        params.add(limit);
        return queryList(sql.toString(), params, this::mapPatrol);
    }

    public Map<String, Object> findPatrol(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM patrol_record pr WHERE pr.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "pr");
        return queryOne(sql.toString(), params, this::mapPatrol);
    }

    public int insertPatrol(int pointId, String pointName, int guardId, String guardName,
                            String status, String remark, String photosJson) throws SQLException {
        String sql = "INSERT INTO patrol_record(point_id, point_name, guard_id, guard_name, patrol_time,"
                + " status, remark, photos, community_id) VALUES(?,?,?,?,NOW(),?,?,?,?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                pointId, pointName, guardId, guardName, status, remark, photosJson, Ctx.communityId())));
    }

    public int countPatrolsOn(String date) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM patrol_record pr WHERE DATE(pr.patrol_time) = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(date));
        appendScope(sql, params, "pr");
        return queryCount(sql.toString(), params);
    }

    public int countAbnormalPatrolsOn(String date) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM patrol_record pr WHERE DATE(pr.patrol_time) = ? AND pr.status = '异常'");
        List<Object> params = new ArrayList<>(Arrays.asList(date));
        appendScope(sql, params, "pr");
        return queryCount(sql.toString(), params);
    }

    // ==================== 访客 ====================

    private Map<String, Object> mapVisitor(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("visitorName", rs.getString("visitor_name"));
        m.put("phone", rs.getString("phone"));
        m.put("reason", rs.getString("reason"));
        m.put("ownerName", rs.getString("owner_name"));
        m.put("ownerRoom", rs.getString("owner_room"));
        m.put("plateNo", rs.getString("plate_no"));
        m.put("visitTime", rs.getString("visit_time"));
        m.put("leaveTime", rs.getString("leave_time"));
        m.put("status", rs.getString("status"));
        m.put("handler", rs.getString("handler"));
        m.put("remark", rs.getString("remark"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listVisitors(String keyword, String status) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM visitor v WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (v.visitor_name LIKE ? OR v.phone LIKE ? OR v.reason LIKE ? OR v.owner_name LIKE ?"
                    + " OR v.owner_room LIKE ? OR v.plate_no LIKE ? OR v.handler LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 7; i++) {
                params.add(kw);
            }
        }
        if (status != null && !status.isEmpty()) {
            sql.append(" AND v.status = ?");
            params.add(status);
        }
        appendScope(sql, params, "v");
        sql.append(" ORDER BY v.visit_time DESC, v.id DESC");
        return queryList(sql.toString(), params, this::mapVisitor);
    }

    public Map<String, Object> findVisitor(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM visitor v WHERE v.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "v");
        return queryOne(sql.toString(), params, this::mapVisitor);
    }

    public int insertVisitor(String visitorName, String phone, String reason, String ownerName,
                             String ownerRoom, String plateNo, String handler, String remark) throws SQLException {
        String sql = "INSERT INTO visitor(visitor_name, phone, reason, owner_name, owner_room, plate_no,"
                + " visit_time, status, handler, remark, community_id) VALUES(?,?,?,?,?,?,NOW(),'在访',?,?,?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                visitorName, phone, reason, ownerName, ownerRoom, plateNo, handler, remark, Ctx.communityId())));
    }

    public int markVisitorLeft(int id) throws SQLException {
        return execute("UPDATE visitor SET status = '已离开', leave_time = NOW() WHERE id = ?",
                new ArrayList<>(Arrays.asList(id)));
    }

    public int markVisitorRefused(int id) throws SQLException {
        return execute("UPDATE visitor SET status = '已婉拒' WHERE id = ?",
                new ArrayList<>(Arrays.asList(id)));
    }

    public int deleteVisitor(int id) throws SQLException {
        return execute("DELETE FROM visitor WHERE id = ?", new ArrayList<>(Arrays.asList(id)));
    }

    public int countVisitorsOn(String date) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM visitor v WHERE DATE(v.visit_time) = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(date));
        appendScope(sql, params, "v");
        return queryCount(sql.toString(), params);
    }

    public int countVisitorsByStatus(String status) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM visitor v WHERE v.status = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(status));
        appendScope(sql, params, "v");
        return queryCount(sql.toString(), params);
    }

    // ==================== 事件 ====================

    private Map<String, Object> mapEvent(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("title", rs.getString("title"));
        m.put("type", rs.getString("type"));
        m.put("level", rs.getString("level"));
        m.put("location", rs.getString("location"));
        m.put("description", rs.getString("description"));
        m.put("reporter", rs.getString("reporter"));
        m.put("status", rs.getInt("status"));
        m.put("handler", rs.getString("handler"));
        m.put("result", rs.getString("result"));
        m.put("photos", parsePhotos(rs.getString("photos")));
        m.put("createdAt", rs.getString("created_at"));
        m.put("handledAt", rs.getString("handled_at"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listEvents(Integer status, String level, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM security_event e WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (status != null) {
            sql.append(" AND e.status = ?");
            params.add(status);
        }
        if (level != null && !level.isEmpty()) {
            sql.append(" AND e.level = ?");
            params.add(level);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (e.title LIKE ? OR e.type LIKE ? OR e.location LIKE ? OR e.description LIKE ?"
                    + " OR e.reporter LIKE ? OR e.handler LIKE ? OR e.result LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 7; i++) {
                params.add(kw);
            }
        }
        appendScope(sql, params, "e");
        sql.append(" ORDER BY e.created_at DESC, e.id DESC");
        return queryList(sql.toString(), params, this::mapEvent);
    }

    public Map<String, Object> findEvent(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM security_event e WHERE e.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "e");
        return queryOne(sql.toString(), params, this::mapEvent);
    }

    public int insertEvent(String title, String type, String level, String location, String description,
                           String reporter, String photosJson) throws SQLException {
        String sql = "INSERT INTO security_event(title, type, level, location, description, reporter, status,"
                + " result, photos, created_at, community_id) VALUES(?,?,?,?,?,?,0,'',?,NOW(),?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                title, type, level, location, description, reporter, photosJson, Ctx.communityId())));
    }

    public int handleEvent(int id, int status, String handler, String result) throws SQLException {
        String sql = "UPDATE security_event SET status = ?, handler = ?, result = ?, handled_at = NOW() WHERE id = ?";
        return execute(sql, new ArrayList<>(Arrays.asList(status, handler, result, id)));
    }

    public int deleteEvent(int id) throws SQLException {
        return execute("DELETE FROM security_event WHERE id = ?", new ArrayList<>(Arrays.asList(id)));
    }

    public int countEventsByStatus(int status) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM security_event e WHERE e.status = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(status));
        appendScope(sql, params, "e");
        return queryCount(sql.toString(), params);
    }
}
