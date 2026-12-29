package com.hupanlinyu.dao;

import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 看板统计聚合数据访问（只读查询），继承 BaseDao。
 * v2：所有统计按小区隔离；及时率口径改为关联 urgent_level.response_hours（与优先级配置一致）。
 */
public class DashboardDao extends BaseDao {

    private String communityAnd(List<Object> params) {
        return Ctx.allCommunity() ? "" : " AND community_id = ?";
    }

    public Map<Integer, Integer> orderCountByStatus() throws SQLException {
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

    public int countOrders(boolean draftExcluded, Integer status) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM repair_order WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (draftExcluded) {
            sql.append(" AND draft = 0");
        }
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status);
        }
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        return queryCount(sql.toString(), params);
    }

    /** 处理及时率分子：按 urgent_level 配置的响应时限判定（与优先级配置统一） */
    public int countOnTimeDone() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM repair_order o"
                        + " JOIN urgent_level l ON l.level_key = CASE WHEN o.priority >= 2 THEN 'URGENT'"
                        + "   WHEN o.priority = 1 THEN 'EMERGENCY' ELSE 'NORMAL' END"
                        + " WHERE o.draft = 0 AND o.status = 2"
                        + "   AND TIMESTAMPDIFF(MINUTE, o.created_at, o.finished_at) <= l.response_hours * 60");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND o.community_id = ?");
            params.add(Ctx.communityId());
        }
        return queryCount(sql.toString(), params);
    }

    /** 待处理紧急工单数（status=0 且 priority>=1，不含草稿） */
    public int countPendingUrgent() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM repair_order WHERE draft = 0 AND status = 0 AND priority >= 1");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        return queryCount(sql.toString(), params);
    }

    public int countArchives() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM repair_archive WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        return queryCount(sql.toString(), params);
    }

    public int countLowStock() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM warehouse_item WHERE stock <= threshold");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        return queryCount(sql.toString(), params);
    }

    /** 维修人员绩效：完成量、平均工时、及时率、平均评分、回访次数（v2） */
    public List<Map<String, Object>> workerReport() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT w.id, w.name, w.trade, w.skill_level,"
                        + " SUM(CASE WHEN o.status = 2 THEN 1 ELSE 0 END) AS done_cnt,"
                        + " AVG(CASE WHEN o.status = 2 AND o.started_at IS NOT NULL"
                        + "   THEN TIMESTAMPDIFF(MINUTE, o.started_at, o.finished_at) / 60.0 END) AS avg_hours,"
                        + " SUM(CASE WHEN o.status = 2 AND TIMESTAMPDIFF(MINUTE, o.created_at, o.finished_at) <= l.response_hours * 60"
                        + "   THEN 1 ELSE 0 END) AS ontime_cnt,"
                        + " AVG(e.score) AS avg_score,"
                        + " SUM(CASE WHEN e.follow_up = 1 THEN 1 ELSE 0 END) AS follow_ups"
                        + " FROM worker w"
                        + " LEFT JOIN repair_order o ON o.assigned_worker_id = w.id AND o.draft = 0"
                        + " LEFT JOIN urgent_level l ON l.level_key = CASE WHEN o.priority >= 2 THEN 'URGENT'"
                        + "   WHEN o.priority = 1 THEN 'EMERGENCY' ELSE 'NORMAL' END"
                        + " LEFT JOIN evaluation e ON e.order_id = o.id"
                        + " WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND w.community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" GROUP BY w.id, w.name, w.trade, w.skill_level ORDER BY done_cnt DESC, w.id");
        return queryList(sql.toString(), params, (rs) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            int done = rs.getInt("done_cnt");
            int ontime = rs.getInt("ontime_cnt");
            row.put("workerId", rs.getInt("id"));
            row.put("name", rs.getString("name"));
            row.put("trade", rs.getString("trade"));
            row.put("skillLevel", rs.getString("skill_level"));
            row.put("doneCount", done);
            row.put("avgHours", Math.round(rs.getDouble("avg_hours") * 10) / 10.0);
            row.put("onTimeRate", done == 0 ? 0 : Math.round(ontime * 100.0 / done));
            row.put("avgScore", Math.round(rs.getDouble("avg_score") * 10) / 10.0);
            row.put("followUps", rs.getInt("follow_ups"));
            return row;
        });
    }

    /** 各楼栋报修统计（公开平面图用）：building / orderCount / pending */
    public List<Map<String, Object>> buildingOrderStats() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT building, COUNT(*) AS c, SUM(CASE WHEN status = 0 THEN 1 ELSE 0 END) AS p FROM repair_order WHERE draft = 0");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" GROUP BY building");
        return queryList(sql.toString(), params, (rs) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("building", rs.getString("building"));
            row.put("orderCount", rs.getInt("c"));
            row.put("pending", rs.getInt("p"));
            return row;
        });
    }
}
