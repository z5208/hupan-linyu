package com.hupanlinyu.dao;

import com.hupanlinyu.model.RepairOrder;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 报修工单数据访问（表 repair_order），继承 BaseDao。
 * 关键点：
 * 1) 列表支持多条件过滤 + 分页 + 小区隔离；
 * 2) 防重复接单/派单/开始/完成全部使用"状态条件更新"，影响行数为 0 即冲突；
 * 3) 转派、取消为 v2 新增能力。
 */
public class OrderDao extends BaseDao {

    private RepairOrder map(ResultSet rs) throws SQLException {
        RepairOrder o = new RepairOrder();
        o.id = rs.getInt("id");
        o.orderNo = rs.getString("order_no");
        o.ownerId = rs.getInt("owner_id");
        o.ownerName = rs.getString("owner_name");
        o.building = rs.getString("building");
        o.room = rs.getString("room");
        o.faultType = rs.getString("fault_type");
        o.description = rs.getString("description");
        o.photos = rs.getString("photos");
        o.priority = rs.getInt("priority");
        o.status = rs.getInt("status");
        o.draft = rs.getInt("draft");
        o.assignedWorkerId = rs.getObject("assigned_worker_id") == null ? null : rs.getInt("assigned_worker_id");
        o.assignedWorkerName = rs.getString("assigned_worker_name");
        o.acceptedAt = ts(rs, "accepted_at");
        o.dispatchedAt = ts(rs, "dispatched_at");
        o.startedAt = ts(rs, "started_at");
        o.finishedAt = ts(rs, "finished_at");
        o.archiveId = rs.getObject("archive_id") == null ? null : rs.getInt("archive_id");
        o.log = rs.getString("log");
        o.createdAt = String.valueOf(rs.getTimestamp("created_at"));
        o.communityId = rs.getInt("community_id");
        o.cancelAt = ts(rs, "cancel_at");
        o.cancelReason = rs.getString("cancel_reason");
        o.cancelBy = rs.getString("cancel_by");
        try {
            o.ownerAccepted = rs.getInt("owner_accepted");
            o.acceptedTime = ts(rs, "accepted_time");
            o.acceptNote = rs.getString("accept_note");
            o.parentOrderId = rs.getObject("parent_order_id") == null ? null : rs.getInt("parent_order_id");
        } catch (SQLException ignored) {
            // 兼容旧列结构
        }
        return o;
    }

    private String ts(ResultSet rs, String col) throws SQLException {
        return rs.getTimestamp(col) == null ? null : String.valueOf(rs.getTimestamp(col));
    }

    /** 组装过滤条件（列表与导出共用） */
    private void appendFilters(StringBuilder sql, List<Object> params, String kwTable,
                               Integer status, String building, Integer priority, String keyword,
                               Integer ownerId, Boolean onlyDraft, Integer workerId) {
        if (ownerId != null) {
            sql.append(" AND owner_id = ?");
            params.add(ownerId);
        }
        if (workerId != null) {
            sql.append(" AND assigned_worker_id = ?");
            params.add(workerId);
        }
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status);
        }
        if (building != null && !building.isEmpty()) {
            sql.append(" AND building = ?");
            params.add(building);
        }
        if (priority != null) {
            sql.append(" AND priority = ?");
            params.add(priority);
        }
        if (onlyDraft != null) {
            sql.append(" AND draft = ?");
            params.add(onlyDraft ? 1 : 0);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (order_no LIKE ? OR room LIKE ? OR fault_type LIKE ? OR description LIKE ? OR owner_name LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 5; i++) {
                params.add(kw);
            }
        }
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    /** 分页列表 */
    public List<RepairOrder> list(Integer status, String building, Integer priority, String keyword,
                                  Integer ownerId, Boolean onlyDraft, Integer workerId,
                                  int page, int pageSize) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM repair_order WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, null, status, building, priority, keyword, ownerId, onlyDraft, workerId);
        sql.append(" ORDER BY priority DESC, created_at DESC LIMIT ?, ?");
        params.add((page - 1) * pageSize);
        params.add(pageSize);
        return queryList(sql.toString(), params, this::map);
    }

    /** 总数（与列表同条件） */
    public int count(Integer status, String building, Integer priority, String keyword,
                     Integer ownerId, Boolean onlyDraft, Integer workerId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM repair_order WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, null, status, building, priority, keyword, ownerId, onlyDraft, workerId);
        return queryCount(sql.toString(), params);
    }

    /** 导出用：不分页，按优先级/时间排序 */
    public List<RepairOrder> listForExport(Integer status, String building, Integer priority, String keyword,
                                           Integer ownerId, Boolean onlyDraft, Integer workerId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM repair_order WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, null, status, building, priority, keyword, ownerId, onlyDraft, workerId);
        sql.append(" ORDER BY priority DESC, created_at DESC");
        return queryList(sql.toString(), params, this::map);
    }

    public RepairOrder findById(int id) throws SQLException {
        return queryOne("SELECT * FROM repair_order WHERE id = ?", Arrays.asList(id), this::map);
    }

    public int insert(RepairOrder o) throws SQLException {
        String sql = "INSERT INTO repair_order(order_no, owner_id, owner_name, building, room, fault_type,"
                + " description, photos, priority, status, draft, log, community_id, parent_order_id)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        return insertAndReturnKey(sql, Arrays.asList(
                o.orderNo, o.ownerId, o.ownerName, o.building, o.room, o.faultType,
                o.description, o.photos, o.priority, 0, o.draft == null ? 0 : o.draft, o.log,
                o.communityId == null ? Ctx.communityId() : o.communityId, o.parentOrderId));
    }

    public int updateLog(int id, String logJson) throws SQLException {
        return execute("UPDATE repair_order SET log = ? WHERE id = ?", Arrays.asList(logJson, id));
    }

    /** 草稿更新：仅草稿可改 */
    public int updateDraft(int id, int ownerId, String room, String faultType, String description,
                           String photos, int priority) throws SQLException {
        String sql = "UPDATE repair_order SET room = ?, fault_type = ?, description = ?, photos = ?, priority = ?"
                + " WHERE id = ? AND owner_id = ? AND draft = 1";
        return execute(sql, Arrays.asList(room, faultType, description, photos, priority, id, ownerId));
    }

    /** 草稿转正式单 */
    public int submitDraft(int id, int ownerId) throws SQLException {
        return execute("UPDATE repair_order SET draft = 0, status = 0, created_at = created_at"
                + " WHERE id = ? AND owner_id = ? AND draft = 1", Arrays.asList(id, ownerId));
    }

    /** 接单（防重复：仅待处理且非草稿） */
    public int accept(int id) throws SQLException {
        return execute("UPDATE repair_order SET accepted_at = NOW()"
                + " WHERE id = ? AND draft = 0 AND status = 0 AND accepted_at IS NULL", Arrays.asList(id));
    }

    /** 派单（仅已接单的待处理工单） */
    public int dispatch(int id, int workerId, String workerName) throws SQLException {
        return execute("UPDATE repair_order SET status = 1, assigned_worker_id = ?, assigned_worker_name = ?,"
                + " dispatched_at = NOW() WHERE id = ? AND draft = 0 AND status = 0 AND accepted_at IS NOT NULL",
                Arrays.asList(workerId, workerName, id));
    }

    /** 转派：处理中工单更换维修人员（v2） */
    public int reassign(int id, int workerId, String workerName) throws SQLException {
        return execute("UPDATE repair_order SET assigned_worker_id = ?, assigned_worker_name = ?,"
                + " dispatched_at = NOW() WHERE id = ? AND draft = 0 AND status = 1",
                Arrays.asList(workerId, workerName, id));
    }

    public int startWork(int id) throws SQLException {
        return execute("UPDATE repair_order SET started_at = NOW() WHERE id = ? AND status = 1 AND started_at IS NULL",
                Arrays.asList(id));
    }

    /** 业主确认验收：仅本人已完成工单 */
    public int ownerAccept(int id, int ownerId, String note) throws SQLException {
        return execute("UPDATE repair_order SET owner_accepted = 1, accepted_time = NOW(), accept_note = ?"
                + " WHERE id = ? AND owner_id = ? AND status = 2 AND draft = 0", Arrays.asList(note == null ? "" : note, id, ownerId));
    }

    /** 业主申请返修：标记原工单，返修新单由 Service 生成 */
    public int ownerRework(int id, int ownerId, String note) throws SQLException {
        return execute("UPDATE repair_order SET owner_accepted = 2, accepted_time = NOW(), accept_note = ?"
                + " WHERE id = ? AND owner_id = ? AND status = 2 AND draft = 0", Arrays.asList(note == null ? "" : note, id, ownerId));
    }

    public int finish(int id, int archiveId) throws SQLException {
        return execute("UPDATE repair_order SET status = 2, finished_at = NOW(), archive_id = ? WHERE id = ? AND status = 1",
                Arrays.asList(archiveId, id));
    }

    /** 取消（仅待处理/处理中可取消） */
    public int cancel(int id, String reason, String operator) throws SQLException {
        return execute("UPDATE repair_order SET status = 3, cancel_at = NOW(), cancel_reason = ?, cancel_by = ?"
                + " WHERE id = ? AND draft = 0 AND status IN (0,1)", Arrays.asList(reason, operator, id));
    }

    /** 各楼栋报修数量（看板） */
    public Map<String, Integer> statsByBuilding() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT building, COUNT(*) AS c FROM repair_order WHERE draft = 0");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" GROUP BY building");
        Map<String, Integer> map = new LinkedHashMap<>();
        List<Map<String, Object>> rows = queryList(sql.toString(), params, (rs) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("k", rs.getString("building"));
            row.put("v", rs.getInt("c"));
            return row;
        });
        for (Map<String, Object> row : rows) {
            map.put((String) row.get("k"), (Integer) row.get("v"));
        }
        return map;
    }

    /** 近 7 天按天提交数量（看板） */
    public Map<String, Integer> trendByDay() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT DATE(created_at) AS d, COUNT(*) AS c FROM repair_order"
                + " WHERE draft = 0 AND created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" GROUP BY DATE(created_at)");
        Map<String, Integer> map = new LinkedHashMap<>();
        List<Map<String, Object>> rows = queryList(sql.toString(), params, (rs) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("k", rs.getString("d"));
            row.put("v", rs.getInt("c"));
            return row;
        });
        for (Map<String, Object> row : rows) {
            map.put((String) row.get("k"), (Integer) row.get("v"));
        }
        return map;
    }

    /** 工单状态分布（看板） */
    public Map<Integer, Integer> statusDist() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT status, COUNT(*) AS c FROM repair_order WHERE draft = 0");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" GROUP BY status");
        Map<Integer, Integer> map = new LinkedHashMap<>();
        List<Map<String, Object>> rows = queryList(sql.toString(), params, (rs) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("k", rs.getInt("status"));
            row.put("v", rs.getInt("c"));
            return row;
        });
        for (Map<String, Object> row : rows) {
            map.put((Integer) row.get("k"), (Integer) row.get("v"));
        }
        return map;
    }

    /** 维修人员工单量排行（看板） */
    public List<Map<String, Object>> workerRank() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT assigned_worker_name AS n, COUNT(*) AS c FROM repair_order"
                + " WHERE assigned_worker_name IS NOT NULL AND assigned_worker_name <> ''");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" GROUP BY assigned_worker_name ORDER BY c DESC");
        return queryList(sql.toString(), params, (rs) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", rs.getString("n"));
            row.put("value", rs.getInt("c"));
            return row;
        });
    }

    /** 各维修人员在手工单数（派单推荐用） */
    public Map<Integer, Integer> inHandCountByWorker() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT assigned_worker_id AS w, COUNT(*) AS c FROM repair_order"
                + " WHERE status = 1 AND assigned_worker_id IS NOT NULL");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" GROUP BY assigned_worker_id");
        Map<Integer, Integer> map = new LinkedHashMap<>();
        List<Map<String, Object>> rows = queryList(sql.toString(), params, (rs) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("k", rs.getInt("w"));
            row.put("v", rs.getInt("c"));
            return row;
        });
        for (Map<String, Object> row : rows) {
            map.put((Integer) row.get("k"), (Integer) row.get("v"));
        }
        return map;
    }

    /** 批量查询留档与评价，避免列表接口 N+1 */
    public Map<Integer, Integer> archiveIdByOrderIds(List<Integer> orderIds) throws SQLException {
        Map<Integer, Integer> map = new LinkedHashMap<>();
        if (orderIds.isEmpty()) {
            return map;
        }
        String in = placeholders(orderIds.size());
        List<Object> params = new ArrayList<>(orderIds);
        List<Map<String, Object>> rows = queryList(
                "SELECT id, order_id FROM repair_archive WHERE order_id IN (" + in + ")",
                params, (rs) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("archiveId", rs.getInt("id"));
                    row.put("orderId", rs.getInt("order_id"));
                    return row;
                });
        for (Map<String, Object> row : rows) {
            map.put((Integer) row.get("orderId"), (Integer) row.get("archiveId"));
        }
        return map;
    }

    private String placeholders(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(i == 0 ? "?" : ",?");
        }
        return sb.toString();
    }
}