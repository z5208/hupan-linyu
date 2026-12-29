package com.hupanlinyu.controller;

import com.hupanlinyu.dao.WarehouseDao;
import com.hupanlinyu.dao.WorkerDao;
import com.hupanlinyu.model.WarehouseItem;
import com.hupanlinyu.model.Worker;
import com.hupanlinyu.util.BizException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 维修人员基础数据接口：/api/worker/{list|me|items}
 * - list：维修人员列表（派单、排班下拉用；后勤/系统管理员）
 * - me：当前登录维修人员档案（维修人员端获取自己的工号与姓名）
 * - items：可领用物资列表（含库存，供维修人员领料；维修/后勤/系统）
 */
@WebServlet("/api/worker/*")
public class WorkerServlet extends BaseServlet {

    private final WorkerDao workerDao = new WorkerDao();
    private final WarehouseDao warehouseDao = new WarehouseDao();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        switch (action) {
            case "list": {
                requireRole(req, "logistics", "sysadmin");
                return listWorkers();
            }
            case "me": {
                requireRole(req, "worker");
                return me(req);
            }
            case "items": {
                requireRole(req, "worker", "logistics", "sysadmin");
                return claimableItems();
            }
            default:
                throw new BizException(404, "接口不存在");
        }
    }

    private List<Worker> listWorkers() {
        try {
            return workerDao.list();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new BizException(500, "维修人员查询失败");
        }
    }

    private Worker me(HttpServletRequest req) {
        try {
            Worker w = workerDao.findByUserId(user(req).id);
            if (w == null) {
                throw new BizException(404, "未找到维修人员档案");
            }
            return w;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new BizException(500, "维修人员档案查询失败");
        }
    }

    /** 领用物资候选：仅返回领料所需字段，避免下发单价等管理信息 */
    private List<Map<String, Object>> claimableItems() {
        try {
            List<WarehouseItem> items = warehouseDao.listItems(null, null, false);
            List<Map<String, Object>> list = new ArrayList<>();
            for (WarehouseItem it : items) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", it.id);
                row.put("name", it.name);
                row.put("spec", it.spec);
                row.put("unit", it.unit);
                row.put("stock", it.stock);
                list.add(row);
            }
            return list;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new BizException(500, "物资查询失败");
        }
    }
}