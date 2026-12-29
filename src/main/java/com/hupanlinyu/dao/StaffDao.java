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
 * 工作人员档案数据访问（v5）：维修人员（worker）+ 其他岗位（staff：保安/绿化/设备）
 * + 证书（staff_certificate）+ 档案统计。
 */
public class StaffDao extends BaseDao {

    private String community(String alias) {
        return Ctx.allCommunity() ? "" : " AND " + alias + "community_id = ?";
    }

    private void addCommunity(List<Object> params) {
        if (!Ctx.allCommunity()) {
            params.add(Ctx.communityId());
        }
    }

    private Map<String, Object> row(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("userId", rs.getInt("user_id"));
        m.put("staffNo", rs.getString("staff_no"));
        m.put("name", rs.getString("name"));
        m.put("phone", rs.getString("phone"));
        m.put("hireDate", rs.getString("hire_date"));
        m.put("idLast4", rs.getString("id_last4"));
        m.put("emergencyContact", rs.getString("emergency_contact"));
        m.put("status", rs.getInt("status"));
        return m;
    }

    private Map<String, Object> mapWorker(ResultSet rs) throws SQLException {
        Map<String, Object> m = row(rs);
        m.put("type", "worker");
        m.put("post", "worker");
        m.put("trade", rs.getString("trade"));
        m.put("skillLevel", rs.getString("skill_level"));
        m.put("jobTitle", rs.getString("trade"));
        return m;
    }

    private Map<String, Object> mapStaff(ResultSet rs) throws SQLException {
        Map<String, Object> m = row(rs);
        String post = rs.getString("post");
        m.put("type", post);
        m.put("post", post);
        m.put("jobTitle", rs.getString("job_title"));
        m.put("trade", rs.getString("job_title"));
        m.put("skillLevel", "");
        return m;
    }

    public List<Map<String, Object>> listWorkers(String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM worker WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (name LIKE ? OR trade LIKE ? OR staff_no LIKE ? OR phone LIKE ?)");
            String kw = "%" + keyword + "%";
            params.add(kw); params.add(kw); params.add(kw); params.add(kw);
        }
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            addCommunity(params);
        }
        sql.append(" ORDER BY id");
        return queryList(sql.toString(), params, this::mapWorker);
    }

    public List<Map<String, Object>> listOtherStaff(String post, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM staff WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (post != null && !post.isEmpty()) {
            sql.append(" AND post = ?");
            params.add(post);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (name LIKE ? OR job_title LIKE ? OR staff_no LIKE ? OR phone LIKE ?)");
            String kw = "%" + keyword + "%";
            params.add(kw); params.add(kw); params.add(kw); params.add(kw);
        }
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            addCommunity(params);
        }
        sql.append(" ORDER BY FIELD(post,'security','greening','equipment'), id");
        return queryList(sql.toString(), params, this::mapStaff);
    }

    public Map<String, Object> findWorker(int id) throws SQLException {
        return queryOne("SELECT * FROM worker WHERE id = ?", Arrays.asList(id), this::mapWorker);
    }

    public Map<String, Object> findOtherStaff(int id) throws SQLException {
        return queryOne("SELECT * FROM staff WHERE id = ?", Arrays.asList(id), this::mapStaff);
    }

    public Map<String, Object> findWorkerByUserId(int userId) throws SQLException {
        return queryOne("SELECT * FROM worker WHERE user_id = ? LIMIT 1", Arrays.asList(userId), this::mapWorker);
    }

    public Map<String, Object> findOtherStaffByUserId(int userId) throws SQLException {
        return queryOne("SELECT * FROM staff WHERE user_id = ? LIMIT 1", Arrays.asList(userId), this::mapStaff);
    }

    /** 证书列表（按到期日升序；daysLeft 在 Service 计算） */
    public List<Map<String, Object>> certs(String staffType, int staffId) throws SQLException {
        List<Object> params = new ArrayList<>(Arrays.asList(staffType, staffId));
        String sql = "SELECT * FROM staff_certificate WHERE staff_type = ? AND staff_id = ?";
        if (!Ctx.allCommunity()) {
            sql += " AND community_id = ?";
            params.add(Ctx.communityId());
        }
        sql += " ORDER BY expire_date ASC";
        return queryList(sql, params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("staffType", rs.getString("staff_type"));
            m.put("staffId", rs.getInt("staff_id"));
            m.put("staffName", rs.getString("staff_name"));
            m.put("certName", rs.getString("cert_name"));
            m.put("certNo", rs.getString("cert_no"));
            m.put("issuer", rs.getString("issuer"));
            m.put("issueDate", rs.getString("issue_date"));
            m.put("expireDate", rs.getString("expire_date"));
            m.put("attachment", rs.getString("attachment"));
            m.put("status", rs.getInt("status"));
            return m;
        });
    }

    public List<Map<String, Object>> allCerts() throws SQLException {
        String sql = "SELECT * FROM staff_certificate WHERE 1=1" + (Ctx.allCommunity() ? "" : " AND community_id = ?") + " ORDER BY expire_date ASC";
        List<Object> params = new ArrayList<>();
        addCommunity(params);
        return queryList(sql, params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("staffType", rs.getString("staff_type"));
            m.put("staffId", rs.getInt("staff_id"));
            m.put("staffName", rs.getString("staff_name"));
            m.put("certName", rs.getString("cert_name"));
            m.put("certNo", rs.getString("cert_no"));
            m.put("issuer", rs.getString("issuer"));
            m.put("issueDate", rs.getString("issue_date"));
            m.put("expireDate", rs.getString("expire_date"));
            m.put("attachment", rs.getString("attachment"));
            m.put("status", rs.getInt("status"));
            return m;
        });
    }

    public int saveCert(String staffType, int staffId, String staffName, String certName, String certNo,
                        String issuer, String issueDate, String expireDate, String attachment) throws SQLException {
        List<Object> params = new ArrayList<>(Arrays.asList(staffName, certName, certNo == null ? "" : certNo,
                issuer == null ? "" : issuer, issueDate, expireDate, attachment == null ? "" : attachment));
        if (issueDate == null || issueDate.isEmpty()) {
            params.set(4, null);
        }
        if (expireDate == null || expireDate.isEmpty()) {
            params.set(5, null);
        }
        return insertAndReturnKey("INSERT INTO staff_certificate(staff_type, staff_id, staff_name, cert_name, cert_no, issuer, issue_date, expire_date, attachment, status, community_id)"
                + " VALUES(?,?,?,?,?,?,?,?,?,1,?)", concat(Arrays.asList(staffType, staffId), params, Arrays.asList(Ctx.communityId())));
    }

    private List<Object> concat(List<Object> a, List<Object> b, List<Object> c) {
        List<Object> list = new ArrayList<>();
        list.addAll(a);
        list.addAll(b);
        list.addAll(c);
        return list;
    }

    public int updateCert(int id, String certName, String certNo, String issuer, String issueDate, String expireDate) throws SQLException {
        return execute("UPDATE staff_certificate SET cert_name = ?, cert_no = ?, issuer = ?, issue_date = ?, expire_date = ? WHERE id = ?",
                Arrays.asList(certName, certNo == null ? "" : certNo, issuer == null ? "" : issuer,
                        (issueDate == null || issueDate.isEmpty()) ? null : issueDate,
                        (expireDate == null || expireDate.isEmpty()) ? null : expireDate, id));
    }

    public int deleteCert(int id) throws SQLException {
        return execute("DELETE FROM staff_certificate WHERE id = ?", Arrays.asList(id));
    }

    // ---------- 档案统计 ----------
    public int inHandCount(int workerId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM repair_order WHERE draft = 0 AND status = 1 AND assigned_worker_id = ?", Arrays.asList(workerId));
    }

    public int doneThisMonth(int workerId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM repair_order WHERE draft = 0 AND status = 2 AND assigned_worker_id = ? AND finished_at >= DATE_FORMAT(CURDATE(), '%Y-%m-01')", Arrays.asList(workerId));
    }

    public double avgScore(int workerId) throws SQLException {
        String sql = "SELECT COALESCE(AVG(e.score), 0) FROM evaluation e JOIN repair_order o ON o.id = e.order_id WHERE o.assigned_worker_id = ?";
        return queryOne(sql, Arrays.asList(workerId), rs -> rs.getDouble(1));
    }

    public int shiftsThisMonth(int workerId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM schedule WHERE worker_id = ? AND date >= DATE_FORMAT(CURDATE(), '%Y-%m-01') AND date <= LAST_DAY(CURDATE())", Arrays.asList(workerId));
    }

    public List<Map<String, Object>> todayShifts(int workerId) throws SQLException {
        List<Object> params = new ArrayList<>(Arrays.asList(workerId));
        String sql = "SELECT date, shift FROM schedule WHERE worker_id = ? AND date = CURDATE()";
        return queryList(sql, params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", rs.getString("date"));
            m.put("shift", rs.getString("shift"));
            return m;
        });
    }

    public int securityShiftsToday(int staffId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM security_shift WHERE staff_id = ? AND date = CURDATE()", Arrays.asList(staffId));
    }

    public int securityShiftsThisMonth(int staffId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM security_shift WHERE staff_id = ? AND date >= DATE_FORMAT(CURDATE(), '%Y-%m-01') AND date <= LAST_DAY(CURDATE())", Arrays.asList(staffId));
    }

    public int greeningPending(int staffId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM greening_task WHERE assignee_id = ? AND status <> 2", Arrays.asList(staffId));
    }

    public int greeningDoneThisMonth(int staffId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM greening_record WHERE executor_id = ? AND execute_time >= DATE_FORMAT(CURDATE(), '%Y-%m-01')", Arrays.asList(staffId));
    }

    public int equipmentInCharge(int staffId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM equipment WHERE owner_id = ?", Arrays.asList(staffId));
    }

    public int maintenanceOpen(int staffId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM maintenance_order WHERE assignee_id = ? AND status <> 2", Arrays.asList(staffId));
    }

    public List<Map<String, Object>> equipmentOf(int staffId) throws SQLException {
        return queryList("SELECT id, code, name, category, location, status FROM equipment WHERE owner_id = ? ORDER BY id LIMIT 20",
                Arrays.asList(staffId), rs -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("code", rs.getString("code"));
                    m.put("name", rs.getString("name"));
                    m.put("category", rs.getString("category"));
                    m.put("location", rs.getString("location"));
                    m.put("status", rs.getInt("status"));
                    return m;
                });
    }

    public List<Map<String, Object>> securityShifts(int staffId) throws SQLException {
        return queryList("SELECT date, shift, post FROM security_shift WHERE staff_id = ? AND date >= CURDATE() ORDER BY date, FIELD(shift,'MORNING','EVENING','NIGHT') LIMIT 14",
                Arrays.asList(staffId), rs -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("date", rs.getString("date"));
                    m.put("shift", rs.getString("shift"));
                    m.put("post", rs.getString("post"));
                    return m;
                });
    }

    public List<Map<String, Object>> greeningTasksOf(int staffId) throws SQLException {
        return queryList("SELECT id, title, area_name, type, plan_date, status, cycle FROM greening_task WHERE assignee_id = ? ORDER BY status, plan_date LIMIT 20",
                Arrays.asList(staffId), rs -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("title", rs.getString("title"));
                    m.put("areaName", rs.getString("area_name"));
                    m.put("type", rs.getString("type"));
                    m.put("planDate", rs.getString("plan_date"));
                    m.put("status", rs.getInt("status"));
                    m.put("cycle", rs.getString("cycle"));
                    return m;
                });
    }
}
