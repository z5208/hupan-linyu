package com.hupanlinyu.dao;

import com.hupanlinyu.model.RepairArchive;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 维修留档数据访问（表 repair_archive），继承 BaseDao。
 * 列表与工单表 JOIN 获取楼栋/房号用于检索；支持小区隔离与分页。
 */
public class ArchiveDao extends BaseDao {

    private RepairArchive map(ResultSet rs) throws SQLException {
        RepairArchive a = new RepairArchive();
        a.id = rs.getInt("id");
        a.orderId = rs.getInt("order_id");
        a.orderNo = rs.getString("order_no");
        a.workerId = rs.getObject("worker_id") == null ? null : rs.getInt("worker_id");
        a.workerName = rs.getString("worker_name");
        a.content = rs.getString("content");
        a.materials = rs.getString("materials");
        a.repairTime = String.valueOf(rs.getTimestamp("repair_time"));
        a.photos = rs.getString("photos");
        try {
            a.building = rs.getString("b");
            a.room = rs.getString("room");
        } catch (SQLException ignored) {
            // detail 查询无别名列时忽略
        }
        return a;
    }

    public int insert(RepairArchive a) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO repair_archive(order_id, order_no, worker_id, worker_name, content, materials, photos, repair_time, community_id)"
                        + " VALUES(?,?,?,?,?,?,?, NOW(), ?)",
                Arrays.asList(a.orderId, a.orderNo, a.workerId, a.workerName, a.content,
                        a.materials, a.photos == null ? "[]" : a.photos,
                        Ctx.communityId()));
    }

    private void appendFilters(StringBuilder sql, List<Object> params, String building,
                               String startDate, String endDate, String keyword) {
        if (building != null && !building.isEmpty()) {
            sql.append(" AND o.building = ?");
            params.add(building);
        }
        if (startDate != null && !startDate.isEmpty()) {
            sql.append(" AND a.repair_time >= ?");
            params.add(startDate + " 00:00:00");
        }
        if (endDate != null && !endDate.isEmpty()) {
            sql.append(" AND a.repair_time <= ?");
            params.add(endDate + " 23:59:59");
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (a.order_no LIKE ? OR a.worker_name LIKE ? OR a.content LIKE ? OR o.building LIKE ? OR o.room LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 5; i++) {
                params.add(kw);
            }
        }
        if (!Ctx.allCommunity()) {
            sql.append(" AND a.community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    public List<RepairArchive> list(String building, String startDate, String endDate, String keyword,
                                    int page, int pageSize) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT a.*, o.building AS b, o.room FROM repair_archive a LEFT JOIN repair_order o ON a.order_id = o.id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, building, startDate, endDate, keyword);
        sql.append(" ORDER BY a.repair_time DESC LIMIT ?, ?");
        params.add((page - 1) * pageSize);
        params.add(pageSize);
        return queryList(sql.toString(), params, this::map);
    }

    public int count(String building, String startDate, String endDate, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM repair_archive a LEFT JOIN repair_order o ON a.order_id = o.id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, building, startDate, endDate, keyword);
        return queryCount(sql.toString(), params);
    }

    public List<RepairArchive> listForExport(String building, String startDate, String endDate, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT a.*, o.building AS b, o.room FROM repair_archive a LEFT JOIN repair_order o ON a.order_id = o.id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, building, startDate, endDate, keyword);
        sql.append(" ORDER BY a.repair_time DESC");
        return queryList(sql.toString(), params, this::map);
    }

    public RepairArchive findById(int id) throws SQLException {
        return queryOne("SELECT * FROM repair_archive WHERE id = ?", Arrays.asList(id), this::map);
    }

    public RepairArchive findByOrderId(int orderId) throws SQLException {
        return queryOne("SELECT * FROM repair_archive WHERE order_id = ? LIMIT 1", Arrays.asList(orderId), this::map);
    }

    /** 批量按工单查留档（列表接口消除 N+1） */
    public Map<Integer, RepairArchive> mapByOrderIds(List<Integer> orderIds) throws SQLException {
        Map<Integer, RepairArchive> map = new LinkedHashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return map;
        }
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < orderIds.size(); i++) {
            in.append(i == 0 ? "?" : ",?");
        }
        List<RepairArchive> list = queryList(
                "SELECT * FROM repair_archive WHERE order_id IN (" + in + ")",
                new ArrayList<Object>(orderIds), this::map);
        for (RepairArchive a : list) {
            map.put(a.orderId, a);
        }
        return map;
    }
}