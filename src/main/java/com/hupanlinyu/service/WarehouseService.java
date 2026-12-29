package com.hupanlinyu.service;

import com.hupanlinyu.dao.WarehouseDao;
import com.hupanlinyu.model.StockFlow;
import com.hupanlinyu.model.WarehouseItem;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.DBUtil;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 仓库与库存业务：物资档案 CRUD、进货入库、领用出库、盘点调整。
 * 出入库均写流水；库存校验在事务内（行锁）完成。
 */
public class WarehouseService {

    private final WarehouseDao dao = new WarehouseDao();

    public List<WarehouseItem> listItems(String category, String keyword, boolean onlyWarning) {
        try {
            return dao.listItems(category, keyword, onlyWarning);
        } catch (SQLException e) {
            throw new BizException(500, "物资查询失败");
        }
    }

    public List<WarehouseItem> warnings() {
        try {
            return dao.warnings();
        } catch (SQLException e) {
            throw new BizException(500, "预警查询失败");
        }
    }

    public Map<String, Object> flows(String type, String keyword, int page, int pageSize) {
        try {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("list", dao.listFlows(type, keyword, page, pageSize));
            result.put("total", dao.countFlows(type, keyword));
            return result;
        } catch (SQLException e) {
            throw new BizException(500, "流水查询失败");
        }
    }

    public int createItem(String name, String category, String spec, String unit,
                          int stock, int threshold, double price) {
        if (name == null || name.trim().isEmpty()) {
            throw new BizException("物资名称不能为空");
        }
        try {
            WarehouseItem item = new WarehouseItem();
            item.code = "WT-" + String.format("%03d", (int) (Math.random() * 900) + 100);
            item.name = name.trim();
            item.category = category == null || category.isEmpty() ? "其他" : category.trim();
            item.spec = spec == null || spec.isEmpty() ? "-" : spec.trim();
            item.unit = unit == null || unit.isEmpty() ? "件" : unit.trim();
            item.stock = stock;
            item.threshold = threshold;
            item.price = price;
            return dao.insertItem(item);
        } catch (SQLException e) {
            throw new BizException(500, "新增物资失败");
        }
    }

    public void updateItem(int id, String name, String category, String spec, String unit,
                           int stock, int threshold, double price) {
        try {
            WarehouseItem item = dao.findById(id);
            if (item == null) {
                throw new BizException(404, "物资不存在");
            }
            item.name = name;
            item.category = category;
            item.spec = spec;
            item.unit = unit;
            item.stock = stock;
            item.threshold = threshold;
            item.price = price;
            dao.updateItem(item);
        } catch (SQLException e) {
            throw new BizException(500, "更新物资失败");
        }
    }

    /** 进货入库：增加库存 + 写进货流水（原子） */
    public Map<String, Object> stockIn(int itemId, int qty, String operatorName, String note) {
        try {
            DBUtil.beginTx();
            try {
                WarehouseItem item = dao.findByIdForUpdate(itemId);
                if (item == null) {
                    throw new BizException(404, "物资不存在");
                }
                if (qty <= 0) {
                    throw new BizException("入库数量必须大于 0");
                }
                dao.updateStock(itemId, item.stock + qty);
                insertFlow(item, "in", qty, operatorName, "", note == null || note.isEmpty() ? "进货入库" : note);
                DBUtil.commitTx();
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("message", "入库成功");
                result.put("changedQty", qty);
                return result;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            throw new BizException(500, "入库失败");
        }
    }

    /** 领用出库：扣减库存 + 写领用流水（可关联工单号） */
    public Map<String, Object> stockOut(int itemId, int qty, String operatorName, String relatedOrderNo, String note) {
        try {
            DBUtil.beginTx();
            try {
                WarehouseItem item = dao.findByIdForUpdate(itemId);
                if (item == null) {
                    throw new BizException(404, "物资不存在");
                }
                if (qty <= 0) {
                    throw new BizException("出库数量必须大于 0");
                }
                if (item.stock < qty) {
                    throw new BizException(409, "库存不足：" + item.name + " 当前仅 " + item.stock + item.unit);
                }
                dao.updateStock(itemId, item.stock - qty);
                insertFlow(item, "out", -qty, operatorName, relatedOrderNo == null ? "" : relatedOrderNo,
                        note == null || note.isEmpty() ? "领用出库" : note);
                DBUtil.commitTx();
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("message", "出库成功");
                result.put("changedQty", -qty);
                return result;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            throw new BizException(500, "出库失败");
        }
    }

    /** 盘点调整：按实存数校正 + 写盘点流水（盘盈/盘亏） */
    public Map<String, Object> stockCheck(int itemId, int actualStock, String operatorName, String note) {
        try {
            DBUtil.beginTx();
            try {
                WarehouseItem item = dao.findByIdForUpdate(itemId);
                if (item == null) {
                    throw new BizException(404, "物资不存在");
                }
                int diff = actualStock - item.stock;
                if (diff == 0) {
                    throw new BizException("盘点数量与账面一致，无需调整");
                }
                dao.updateStock(itemId, actualStock);
                insertFlow(item, "check", diff, operatorName, "",
                        note == null || note.isEmpty() ? (diff > 0 ? "盘点盘盈调整" : "盘点盘亏调整") : note);
                DBUtil.commitTx();
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("message", "盘点完成");
                result.put("changedQty", diff);
                return result;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            throw new BizException(500, "盘点失败");
        }
    }

    private void insertFlow(WarehouseItem item, String type, int qty, String operatorName,
                            String relatedOrderNo, String note) throws SQLException {
        StockFlow flow = new StockFlow();
        flow.itemId = item.id;
        flow.itemName = item.name;
        flow.type = type;
        flow.qty = qty;
        flow.operatorName = operatorName == null || operatorName.isEmpty() ? "后勤管理员" : operatorName;
        flow.relatedOrderNo = relatedOrderNo;
        flow.note = note;
        dao.insertFlow(flow);
    }
}