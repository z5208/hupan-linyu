package com.hupanlinyu.dao;

import com.hupanlinyu.model.StockFlow;
import com.hupanlinyu.model.WarehouseItem;
import com.hupanlinyu.util.Ctx;
import com.hupanlinyu.util.DBUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 仓库物资与出入库流水数据访问（表 warehouse_item / stock_flow），继承 BaseDao。
 * 并发扣减：事务内 SELECT ... FOR UPDATE 行锁后校验再更新（概要 §7）。
 * 所有查询按当前小区隔离。
 */
public class WarehouseDao extends BaseDao {

    private WarehouseItem map(ResultSet rs) throws SQLException {
        WarehouseItem it = new WarehouseItem();
        it.id = rs.getInt("id");
        it.code = rs.getString("code");
        it.name = rs.getString("name");
        it.category = rs.getString("category");
        it.spec = rs.getString("spec");
        it.unit = rs.getString("unit");
        it.stock = rs.getInt("stock");
        it.threshold = rs.getInt("threshold");
        it.price = rs.getDouble("price");
        it.updatedAt = String.valueOf(rs.getTimestamp("updated_at"));
        return it;
    }

    private StockFlow mapFlow(ResultSet rs) throws SQLException {
        StockFlow f = new StockFlow();
        f.id = rs.getInt("id");
        f.itemId = rs.getInt("item_id");
        f.itemName = rs.getString("item_name");
        f.type = rs.getString("type");
        f.qty = rs.getInt("qty");
        f.operatorName = rs.getString("operator_name");
        f.relatedOrderNo = rs.getString("related_order_no");
        f.note = rs.getString("note");
        f.time = String.valueOf(rs.getTimestamp("time"));
        return f;
    }

    private void appendItemFilters(StringBuilder sql, List<Object> params, String category,
                                   String keyword, boolean onlyWarning) {
        if (category != null && !category.isEmpty()) {
            sql.append(" AND category = ?");
            params.add(category);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (name LIKE ? OR code LIKE ? OR spec LIKE ?)");
            String kw = "%" + keyword + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        if (onlyWarning) {
            sql.append(" AND stock <= threshold");
        }
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    public List<WarehouseItem> listItems(String category, String keyword, boolean onlyWarning) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM warehouse_item WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendItemFilters(sql, params, category, keyword, onlyWarning);
        sql.append(" ORDER BY id");
        return queryList(sql.toString(), params, this::map);
    }

    public WarehouseItem findById(int id) throws SQLException {
        return queryOne("SELECT * FROM warehouse_item WHERE id = ?", Arrays.asList(id), this::map);
    }

    /** 行锁读取（必须事务内调用）：SELECT ... FOR UPDATE */
    public WarehouseItem findByIdForUpdate(int id) throws SQLException {
        Connection conn = DBUtil.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM warehouse_item WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } finally {
            if (DBUtil.noTransaction()) {
                DBUtil.close(null, null, conn);
            }
        }
    }

    public int insertItem(WarehouseItem it) throws SQLException {
        String sql = "INSERT INTO warehouse_item(code, name, category, spec, unit, stock, threshold, price, community_id)"
                + " VALUES(?,?,?,?,?,?,?,?,?)";
        return insertAndReturnKey(sql, Arrays.asList(it.code, it.name,
                it.category == null ? "其他" : it.category,
                it.spec == null ? "-" : it.spec,
                it.unit == null ? "件" : it.unit,
                it.stock == null ? 0 : it.stock,
                it.threshold == null ? 5 : it.threshold,
                it.price == null ? 0 : it.price,
                Ctx.communityId()));
    }

    public int updateItem(WarehouseItem it) throws SQLException {
        return execute("UPDATE warehouse_item SET name=?, category=?, spec=?, unit=?, stock=?, threshold=?, price=? WHERE id=?",
                Arrays.asList(it.name, it.category, it.spec, it.unit, it.stock, it.threshold, it.price, it.id));
    }

    public int updateStock(int id, int newStock) throws SQLException {
        return execute("UPDATE warehouse_item SET stock = ?, updated_at = NOW() WHERE id = ?",
                Arrays.asList(newStock, id));
    }

    public List<WarehouseItem> warnings() throws SQLException {
        return listItems(null, null, true);
    }

    private void appendFlowFilters(StringBuilder sql, List<Object> params, String type, String keyword) {
        if (type != null && !type.isEmpty()) {
            sql.append(" AND type = ?");
            params.add(type);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (item_name LIKE ? OR operator_name LIKE ? OR related_order_no LIKE ? OR note LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 4; i++) {
                params.add(kw);
            }
        }
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    public List<StockFlow> listFlows(String type, String keyword, int page, int pageSize) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM stock_flow WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFlowFilters(sql, params, type, keyword);
        sql.append(" ORDER BY time DESC LIMIT ?, ?");
        params.add((page - 1) * pageSize);
        params.add(pageSize);
        return queryList(sql.toString(), params, this::mapFlow);
    }

    public int countFlows(String type, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM stock_flow WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFlowFilters(sql, params, type, keyword);
        return queryCount(sql.toString(), params);
    }

    public List<StockFlow> listFlowsForExport(String type, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM stock_flow WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFlowFilters(sql, params, type, keyword);
        sql.append(" ORDER BY time DESC");
        return queryList(sql.toString(), params, this::mapFlow);
    }

    public int insertFlow(StockFlow f) throws SQLException {
        String sql = "INSERT INTO stock_flow(item_id, item_name, type, qty, operator_name, related_order_no, note, time, community_id)"
                + " VALUES(?,?,?,?,?,?,?, NOW(), ?)";
        return insertAndReturnKey(sql, Arrays.asList(f.itemId, f.itemName, f.type, f.qty,
                f.operatorName, f.relatedOrderNo == null ? "" : f.relatedOrderNo,
                f.note == null ? "" : f.note, Ctx.communityId()));
    }

    public List<WarehouseItem> lowStockTop() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT * FROM warehouse_item WHERE stock <= threshold");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY stock / threshold LIMIT 10");
        return queryList(sql.toString(), params, this::map);
    }
}