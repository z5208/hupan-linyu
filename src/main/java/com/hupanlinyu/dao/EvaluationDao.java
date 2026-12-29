package com.hupanlinyu.dao;

import com.hupanlinyu.model.Evaluation;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 业主评价数据访问（表 evaluation），继承 BaseDao。
 * order_id 上有唯一约束（一单一评），重复插入由数据库兜底；支持小区隔离与批量查询。
 */
public class EvaluationDao extends BaseDao {

    private Evaluation map(ResultSet rs) throws SQLException {
        Evaluation e = new Evaluation();
        e.id = rs.getInt("id");
        e.orderId = rs.getInt("order_id");
        e.orderNo = rs.getString("order_no");
        e.ownerName = rs.getString("owner_name");
        e.score = rs.getInt("score");
        e.content = rs.getString("content");
        e.time = String.valueOf(rs.getTimestamp("time"));
        e.followUp = rs.getInt("follow_up");
        e.followUpNote = rs.getString("follow_up_note");
        return e;
    }

    public boolean existsByOrderId(int orderId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM evaluation WHERE order_id = ?", Arrays.asList(orderId)) > 0;
    }

    public Evaluation findByOrderId(int orderId) throws SQLException {
        return queryOne("SELECT * FROM evaluation WHERE order_id = ? LIMIT 1", Arrays.asList(orderId), this::map);
    }

    public Evaluation findById(int id) throws SQLException {
        return queryOne("SELECT * FROM evaluation WHERE id = ?", Arrays.asList(id), this::map);
    }

    public int insert(Evaluation e) throws SQLException {
        String sql = "INSERT INTO evaluation(order_id, order_no, owner_name, score, content, follow_up, follow_up_note, community_id)"
                + " VALUES(?,?,?,?,?,?,?,?)";
        return insertAndReturnKey(sql, Arrays.asList(
                e.orderId, e.orderNo, e.ownerName, e.score,
                e.content == null ? "" : e.content,
                e.followUp == null ? 0 : e.followUp,
                e.followUpNote == null ? "" : e.followUpNote,
                Ctx.communityId()));
    }

    private void appendFilters(StringBuilder sql, List<Object> params, Integer minScore, String keyword) {
        if (minScore != null) {
            sql.append(" AND e.score >= ?");
            params.add(minScore);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (e.owner_name LIKE ? OR e.content LIKE ? OR e.order_no LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 3; i++) {
                params.add(kw);
            }
        }
        if (!Ctx.allCommunity()) {
            sql.append(" AND e.community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    public List<Map<String, Object>> list(Integer minScore, String keyword, int page, int pageSize) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT e.*, o.building AS b, o.room FROM evaluation e LEFT JOIN repair_order o ON e.order_id = o.id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, minScore, keyword);
        sql.append(" ORDER BY e.time DESC LIMIT ?, ?");
        params.add((page - 1) * pageSize);
        params.add(pageSize);
        return queryList(sql.toString(), params, this::rowMap);
    }

    private Map<String, Object> rowMap(ResultSet rs) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", rs.getInt("id"));
        row.put("orderId", rs.getInt("order_id"));
        row.put("orderNo", rs.getString("order_no"));
        row.put("ownerName", rs.getString("owner_name"));
        row.put("score", rs.getInt("score"));
        row.put("content", rs.getString("content"));
        row.put("time", String.valueOf(rs.getTimestamp("time")));
        row.put("followUp", rs.getInt("follow_up") == 1);
        row.put("followUpNote", rs.getString("follow_up_note"));
        row.put("building", rs.getString("b"));
        row.put("room", rs.getString("room"));
        return row;
    }

    public int count(Integer minScore, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM evaluation e WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, minScore, keyword);
        return queryCount(sql.toString(), params);
    }

    public List<Map<String, Object>> listForExport(Integer minScore, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT e.*, o.building AS b, o.room FROM evaluation e LEFT JOIN repair_order o ON e.order_id = o.id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, minScore, keyword);
        sql.append(" ORDER BY e.time DESC");
        return queryList(sql.toString(), params, this::rowMap);
    }

    /** 统计（小区隔离） */
    public Map<String, Object> stats() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS total, IFNULL(AVG(score),0) AS avg_score,"
                + " SUM(score >= 4) AS satisfied,"
                + " SUM(score = 1) AS s1, SUM(score = 2) AS s2, SUM(score = 3) AS s3,"
                + " SUM(score = 4) AS s4, SUM(score = 5) AS s5, SUM(follow_up = 1) AS follow_ups"
                + " FROM evaluation WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        return queryOne(sql.toString(), params, (rs) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            int total = rs.getInt("total");
            map.put("total", total);
            map.put("avg", Math.round(rs.getDouble("avg_score") * 10) / 10.0);
            map.put("satisfactionRate", total == 0 ? 0 : Math.round(rs.getInt("satisfied") * 100.0 / total));
            Map<String, Object> dist = new LinkedHashMap<>();
            dist.put("1", rs.getInt("s1"));
            dist.put("2", rs.getInt("s2"));
            dist.put("3", rs.getInt("s3"));
            dist.put("4", rs.getInt("s4"));
            dist.put("5", rs.getInt("s5"));
            map.put("distribution", dist);
            map.put("followUps", rs.getInt("follow_ups"));
            return map;
        });
    }

    public void handleFollowUp(int id, String note) throws SQLException {
        execute("UPDATE evaluation SET follow_up = 0, follow_up_note = ? WHERE id = ?",
                Arrays.asList(note == null || note.isEmpty() ? "已完成回访整改" : note, id));
    }

    public Map<Integer, Integer> scoreDist() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT score, COUNT(*) AS c FROM evaluation WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" GROUP BY score");
        Map<Integer, Integer> map = new LinkedHashMap<>();
        List<Map<String, Object>> rows = queryList(sql.toString(), params, (rs) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("k", rs.getInt("score"));
            row.put("v", rs.getInt("c"));
            return row;
        });
        for (Map<String, Object> row : rows) {
            map.put((Integer) row.get("k"), (Integer) row.get("v"));
        }
        return map;
    }

    /** 批量按工单查评价（列表接口消除 N+1） */
    public Map<Integer, Evaluation> mapByOrderIds(List<Integer> orderIds) throws SQLException {
        Map<Integer, Evaluation> map = new LinkedHashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return map;
        }
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < orderIds.size(); i++) {
            in.append(i == 0 ? "?" : ",?");
        }
        List<Evaluation> list = queryList(
                "SELECT * FROM evaluation WHERE order_id IN (" + in + ")",
                new ArrayList<Object>(orderIds), this::map);
        for (Evaluation e : list) {
            map.put(e.orderId, e);
        }
        return map;
    }
}