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
 * 绿化养护数据访问（表 greening_area / greening_task / greening_record，以及 staff 只读查询）。
 * 列表查询按当前小区收窄；台账/任务插入使用 Ctx.communityId()，
 * 记录/家庭成员等从属数据沿用父数据的 community_id，避免系统管理员“全部小区”视角下写入 0 号小区。
 */
public class GreeningDao extends BaseDao {

    /** 追加小区数据范围条件（alias 可传 "" 或 "t."） */
    private void appendCommunity(StringBuilder sql, List<Object> params, String alias) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(alias).append("community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    // ==================== 绿化区域台账 ====================

    private Map<String, Object> mapArea(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("name", rs.getString("name"));
        m.put("location", nvl(rs.getString("location")));
        BigDecimal area = rs.getBigDecimal("area_sqm");
        m.put("areaSqm", area == null ? 0d : area.doubleValue());
        m.put("plantType", nvl(rs.getString("plant_type")));
        m.put("managerName", nvl(rs.getString("manager_name")));
        m.put("status", rs.getString("status"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listAreas(String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM greening_area WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (name LIKE ? OR location LIKE ? OR plant_type LIKE ? OR manager_name LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 4; i++) {
                params.add(kw);
            }
        }
        appendCommunity(sql, params, "");
        sql.append(" ORDER BY id");
        return queryList(sql.toString(), params, this::mapArea);
    }

    public Map<String, Object> findAreaById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM greening_area WHERE id = ?");
        List<Object> params = new ArrayList<>();
        params.add(id);
        appendCommunity(sql, params, "");
        return queryOne(sql.toString(), params, this::mapArea);
    }

    public int insertArea(String name, String location, BigDecimal areaSqm, String plantType,
                          String managerName, String status) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO greening_area(name, location, area_sqm, plant_type, manager_name, status, community_id)"
                        + " VALUES(?,?,?,?,?,?,?)",
                Arrays.asList(name, location, areaSqm, plantType, managerName, status, Ctx.communityId()));
    }

    public int updateArea(int id, String name, String location, BigDecimal areaSqm, String plantType,
                          String managerName, String status) throws SQLException {
        return execute(
                "UPDATE greening_area SET name = ?, location = ?, area_sqm = ?, plant_type = ?,"
                        + " manager_name = ?, status = ? WHERE id = ?",
                Arrays.asList(name, location, areaSqm, plantType, managerName, status, id));
    }

    public int deleteArea(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM greening_area WHERE id = ?");
        List<Object> params = new ArrayList<>();
        params.add(id);
        appendCommunity(sql, params, "");
        return execute(sql.toString(), params);
    }

    // ==================== 养护任务 ====================

    private Map<String, Object> mapTask(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("title", rs.getString("title"));
        Object areaId = rs.getObject("area_id");
        m.put("areaId", areaId == null ? null : rs.getInt("area_id"));
        m.put("areaName", nvl(rs.getString("area_name")));
        m.put("type", rs.getString("type"));
        m.put("planDate", rs.getString("plan_date"));
        Object assigneeId = rs.getObject("assignee_id");
        m.put("assigneeId", assigneeId == null ? null : rs.getInt("assignee_id"));
        m.put("assigneeName", nvl(rs.getString("assignee_name")));
        m.put("status", rs.getInt("status"));
        m.put("cycle", nvl(rs.getString("cycle")));
        m.put("remark", nvl(rs.getString("remark")));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    /** 任务排序：未完成在前、按计划日期升序（无日期最后）、同日期待执行优先 */
    private static final String TASK_ORDER = " ORDER BY (status = 2) ASC, plan_date IS NULL ASC, plan_date ASC, status ASC, id DESC";

    /**
     * 查询任务列表。status/date/keyword 为页面筛选；assigneeId/assigneeName 非空时仅返回该责任人的任务。
     */
    public List<Map<String, Object>> listTasks(Integer status, String date, String keyword,
                                               Integer assigneeId, String assigneeName) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM greening_task WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status);
        }
        if (date != null && !date.isEmpty()) {
            sql.append(" AND plan_date = ?");
            params.add(date);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (title LIKE ? OR area_name LIKE ? OR assignee_name LIKE ? OR type LIKE ? OR remark LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 5; i++) {
                params.add(kw);
            }
        }
        if (assigneeName != null && !assigneeName.isEmpty()) {
            if (assigneeId != null) {
                sql.append(" AND (assignee_id = ? OR assignee_name = ?)");
                params.add(assigneeId);
                params.add(assigneeName);
            } else {
                sql.append(" AND assignee_name = ?");
                params.add(assigneeName);
            }
        } else if (assigneeId != null) {
            sql.append(" AND assignee_id = ?");
            params.add(assigneeId);
        }
        appendCommunity(sql, params, "");
        sql.append(TASK_ORDER);
        return queryList(sql.toString(), params, this::mapTask);
    }

    public Map<String, Object> findTaskById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM greening_task WHERE id = ?");
        List<Object> params = new ArrayList<>();
        params.add(id);
        appendCommunity(sql, params, "");
        return queryOne(sql.toString(), params, this::mapTask);
    }

    public int insertTask(Map<String, Object> t) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO greening_task(title, area_id, area_name, type, plan_date, assignee_id, assignee_name,"
                        + " status, cycle, remark, community_id) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
                Arrays.asList(t.get("title"), t.get("areaId"), t.get("areaName"), t.get("type"), t.get("planDate"),
                        t.get("assigneeId"), t.get("assigneeName"), t.get("status"), t.get("cycle"), t.get("remark"),
                        t.get("communityId")));
    }

    public int updateTask(Map<String, Object> t) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "UPDATE greening_task SET title = ?, area_id = ?, area_name = ?, type = ?, plan_date = ?,"
                        + " assignee_id = ?, assignee_name = ?, status = ?, cycle = ?, remark = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(t.get("title"), t.get("areaId"), t.get("areaName"),
                t.get("type"), t.get("planDate"), t.get("assigneeId"), t.get("assigneeName"), t.get("status"),
                t.get("cycle"), t.get("remark"), t.get("id")));
        appendCommunity(sql, params, "");
        return execute(sql.toString(), params);
    }

    public int updateTaskStatus(int id, int status) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE greening_task SET status = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(status, id));
        appendCommunity(sql, params, "");
        return execute(sql.toString(), params);
    }

    public int deleteTask(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM greening_task WHERE id = ?");
        List<Object> params = new ArrayList<>();
        params.add(id);
        appendCommunity(sql, params, "");
        return execute(sql.toString(), params);
    }

    // ==================== 养护记录 ====================

    private Map<String, Object> mapRecord(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        Object taskId = rs.getObject("task_id");
        m.put("taskId", taskId == null ? null : rs.getInt("task_id"));
        m.put("taskTitle", nvl(rs.getString("task_title")));
        Object executorId = rs.getObject("executor_id");
        m.put("executorId", executorId == null ? null : rs.getInt("executor_id"));
        m.put("executorName", nvl(rs.getString("executor_name")));
        m.put("executeTime", rs.getString("execute_time"));
        m.put("result", rs.getString("result"));
        m.put("remark", nvl(rs.getString("remark")));
        m.put("photos", rs.getString("photos"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    /**
     * 查询养护记录（倒序）。taskId 可选；executorId/executorName 非空时仅返回该执行人的记录。
     */
    public List<Map<String, Object>> listRecords(Integer taskId, Integer executorId, String executorName,
                                                 int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM greening_record WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (taskId != null) {
            sql.append(" AND task_id = ?");
            params.add(taskId);
        }
        if (executorName != null && !executorName.isEmpty()) {
            if (executorId != null) {
                sql.append(" AND (executor_id = ? OR executor_name = ?)");
                params.add(executorId);
                params.add(executorName);
            } else {
                sql.append(" AND executor_name = ?");
                params.add(executorName);
            }
        } else if (executorId != null) {
            sql.append(" AND executor_id = ?");
            params.add(executorId);
        }
        appendCommunity(sql, params, "");
        sql.append(" ORDER BY execute_time DESC, id DESC LIMIT ?");
        params.add(limit);
        return queryList(sql.toString(), params, this::mapRecord);
    }

    public int insertRecord(int taskId, String taskTitle, Integer executorId, String executorName,
                            String result, String remark, String photosJson, int communityId) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO greening_record(task_id, task_title, executor_id, executor_name, execute_time,"
                        + " result, remark, photos, community_id) VALUES(?,?,?,?,NOW(),?,?,?,?)",
                Arrays.asList(taskId, taskTitle, executorId, executorName, result, remark, photosJson, communityId));
    }

    public int countRecordsByTask(int taskId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM greening_record WHERE task_id = ?", Arrays.asList(taskId));
    }

    // ==================== 养护统计 ====================

    /** 养护总览：区域数/总面积、任务各状态数量、今日任务、超期未完成任务、记录数 */
    public Map<String, Object> overviewStats() throws SQLException {
        Map<String, Object> out = new LinkedHashMap<>();

        StringBuilder areaSql = new StringBuilder(
                "SELECT COUNT(*) AS c, COALESCE(SUM(area_sqm), 0) AS s FROM greening_area WHERE 1=1");
        List<Object> areaParams = new ArrayList<>();
        appendCommunity(areaSql, areaParams, "");
        queryOne(areaSql.toString(), areaParams, rs -> {
            out.put("areaCount", rs.getInt("c"));
            BigDecimal sum = rs.getBigDecimal("s");
            out.put("areaTotal", sum == null ? 0d : sum.doubleValue());
            return null;
        });

        StringBuilder taskSql = new StringBuilder("SELECT COUNT(*) AS total,"
                + " COALESCE(SUM(status = 0), 0) AS pending,"
                + " COALESCE(SUM(status = 1), 0) AS doing,"
                + " COALESCE(SUM(status = 2), 0) AS done,"
                + " COALESCE(SUM(plan_date = CURDATE()), 0) AS today_all,"
                + " COALESCE(SUM(plan_date = CURDATE() AND status <> 2), 0) AS today_pending,"
                + " COALESCE(SUM(status <> 2 AND plan_date IS NOT NULL AND plan_date < CURDATE()), 0) AS overdue"
                + " FROM greening_task WHERE 1=1");
        List<Object> taskParams = new ArrayList<>();
        appendCommunity(taskSql, taskParams, "");
        queryOne(taskSql.toString(), taskParams, rs -> {
            out.put("taskTotal", rs.getInt("total"));
            out.put("taskPending", rs.getInt("pending"));
            out.put("taskDoing", rs.getInt("doing"));
            out.put("taskDone", rs.getInt("done"));
            out.put("todayTasks", rs.getInt("today_all"));
            out.put("todayPending", rs.getInt("today_pending"));
            out.put("overdueTasks", rs.getInt("overdue"));
            return null;
        });

        StringBuilder recSql = new StringBuilder("SELECT COUNT(*) FROM greening_record WHERE 1=1");
        List<Object> recParams = new ArrayList<>();
        appendCommunity(recSql, recParams, "");
        out.put("recordCount", queryCount(recSql.toString(), recParams));
        return out;
    }

    // ==================== 员工（staff）只读 ====================

    private Map<String, Object> mapStaff(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("userId", rs.getInt("user_id"));
        m.put("staffNo", nvl(rs.getString("staff_no")));
        m.put("name", rs.getString("name"));
        m.put("post", rs.getString("post"));
        m.put("jobTitle", nvl(rs.getString("job_title")));
        m.put("phone", nvl(rs.getString("phone")));
        m.put("status", rs.getInt("status"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    /** 按岗位查询在册员工（指派人下拉）：post 为空返回全部岗位 */
    public List<Map<String, Object>> listStaff(String post) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM staff WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (post != null && !post.isEmpty()) {
            sql.append(" AND post = ?");
            params.add(post);
        }
        appendCommunity(sql, params, "");
        sql.append(" ORDER BY status DESC, id");
        return queryList(sql.toString(), params, this::mapStaff);
    }

    public Map<String, Object> findStaffById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM staff WHERE id = ?");
        List<Object> params = new ArrayList<>();
        params.add(id);
        appendCommunity(sql, params, "");
        return queryOne(sql.toString(), params, this::mapStaff);
    }

    /** 当前登录人对应的 staff 档案（优先匹配绿化岗位） */
    public Map<String, Object> findStaffByUserId(int userId) throws SQLException {
        return queryOne("SELECT * FROM staff WHERE user_id = ? ORDER BY CASE WHEN post = 'greening' THEN 0 ELSE 1 END, id LIMIT 1",
                Arrays.asList(userId), this::mapStaff);
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}
