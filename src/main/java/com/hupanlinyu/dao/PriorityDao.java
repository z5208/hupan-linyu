package com.hupanlinyu.dao;

import com.hupanlinyu.model.RepairOrder;
import com.hupanlinyu.model.UrgentLevel;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 突发情况优先级等级与超时预警数据访问（表 urgent_level / repair_order），继承 BaseDao。
 */
public class PriorityDao extends BaseDao {

    private UrgentLevel mapLevel(ResultSet rs) throws SQLException {
        UrgentLevel l = new UrgentLevel();
        l.id = rs.getInt("id");
        l.levelKey = rs.getString("level_key");
        l.label = rs.getString("label");
        l.color = rs.getString("color");
        l.responseHours = rs.getDouble("response_hours");
        l.description = rs.getString("description");
        l.enabled = rs.getInt("enabled");
        return l;
    }

    private RepairOrder mapOrder(ResultSet rs) throws SQLException {
        RepairOrder o = new RepairOrder();
        o.id = rs.getInt("id");
        o.orderNo = rs.getString("order_no");
        o.ownerId = rs.getInt("owner_id");
        o.ownerName = rs.getString("owner_name");
        o.building = rs.getString("building");
        o.room = rs.getString("room");
        o.faultType = rs.getString("fault_type");
        o.description = rs.getString("description");
        o.priority = rs.getInt("priority");
        o.status = rs.getInt("status");
        o.draft = rs.getInt("draft");
        o.assignedWorkerId = rs.getObject("assigned_worker_id") == null ? null : rs.getInt("assigned_worker_id");
        o.assignedWorkerName = rs.getString("assigned_worker_name");
        o.createdAt = String.valueOf(rs.getTimestamp("created_at"));
        o.communityId = rs.getInt("community_id");
        return o;
    }

    public List<UrgentLevel> listLevels() throws SQLException {
        return queryList("SELECT * FROM urgent_level ORDER BY response_hours", null, this::mapLevel);
    }

    public UrgentLevel findByKey(String levelKey) throws SQLException {
        return queryOne("SELECT * FROM urgent_level WHERE level_key = ?", Arrays.asList(levelKey), this::mapLevel);
    }

    /** 按优先级映射等级键：2→URGENT，1→EMERGENCY，0→NORMAL */
    public UrgentLevel levelByPriority(int priority) throws SQLException {
        String key = priority >= 2 ? "URGENT" : (priority == 1 ? "EMERGENCY" : "NORMAL");
        return findByKey(key);
    }

    public int update(UrgentLevel l) throws SQLException {
        return execute("UPDATE urgent_level SET label=?, color=?, response_hours=?, description=?, enabled=? WHERE level_key=?",
                Arrays.asList(l.label, l.color, l.responseHours, l.description == null ? "" : l.description,
                        l.enabled == null ? 1 : l.enabled, l.levelKey));
    }

    public int insert(UrgentLevel l) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO urgent_level(level_key, label, color, response_hours, description, enabled) VALUES(?,?,?,?,?,?)",
                Arrays.asList(l.levelKey, l.label, l.color, l.responseHours,
                        l.description == null ? "" : l.description, l.enabled == null ? 1 : l.enabled));
    }

    public int delete(String levelKey) throws SQLException {
        return execute("DELETE FROM urgent_level WHERE level_key = ?", Arrays.asList(levelKey));
    }

    /** 待处理的紧急/特急工单（超时判定由 Service 结合等级配置计算） */
    public List<RepairOrder> pendingUrgent() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT * FROM repair_order WHERE draft = 0 AND status = 0 AND priority >= 1");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY priority DESC, created_at");
        return queryList(sql.toString(), params, this::mapOrder);
    }
}