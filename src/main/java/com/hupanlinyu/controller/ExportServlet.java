package com.hupanlinyu.controller;

import com.hupanlinyu.dao.ArchiveDao;
import com.hupanlinyu.dao.WarehouseDao;
import com.hupanlinyu.model.RepairArchive;
import com.hupanlinyu.model.StockFlow;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.CsvUtil;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 导出接口：/api/export/{archives|flows}
 * 工单导出在 OrderServlet（/api/order/export），评价导出在 EvaluationServlet。
 * 统一输出 UTF-8 BOM 的 CSV，Excel 直接打开中文不乱码。
 */
@WebServlet("/api/export/*")
public class ExportServlet extends BaseServlet {

    private final ArchiveDao archiveDao = new ArchiveDao();
    private final WarehouseDao warehouseDao = new WarehouseDao();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
        String action = action(req);
        switch (action) {
            case "archives":
                exportArchives(req, resp);
                return null;
            case "flows":
                exportFlows(req, resp);
                return null;
            default:
                throw new BizException(404, "接口不存在");
        }
    }

    private void exportArchives(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        List<RepairArchive> list;
        try {
            list = archiveDao.listForExport(
                    param(req, "building"), param(req, "startDate"), param(req, "endDate"), param(req, "keyword"));
        } catch (java.sql.SQLException e) {
            throw new BizException(500, "留档导出失败");
        }
        List<String> headers = Arrays.asList("工单号", "楼栋", "房号", "维修人员", "维修内容", "使用物资", "维修时间");
        List<Object[]> rows = new ArrayList<>();
        for (RepairArchive a : list) {
            rows.add(new Object[]{a.orderNo, a.building, a.room, a.workerName, a.content,
                    a.materials, a.repairTime});
        }
        write(resp, "archives", headers, rows);
    }

    private void exportFlows(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        List<StockFlow> list;
        try {
            list = warehouseDao.listFlowsForExport(param(req, "type"), param(req, "keyword"));
        } catch (java.sql.SQLException e) {
            throw new BizException(500, "流水导出失败");
        }
        List<String> headers = Arrays.asList("时间", "物资", "类型", "数量", "经办人", "关联工单", "备注");
        List<Object[]> rows = new ArrayList<>();
        for (StockFlow f : list) {
            rows.add(new Object[]{f.time, f.itemName, flowType(f.type), f.qty,
                    f.operatorName, f.relatedOrderNo, f.note});
        }
        write(resp, "stock-flows", headers, rows);
    }

    private String flowType(String type) {
        if ("in".equals(type)) {
            return "进货入库";
        }
        if ("out".equals(type)) {
            return "领用出库";
        }
        return "盘点调整";
    }

    private void write(HttpServletResponse resp, String prefix, List<String> headers, List<Object[]> rows) throws IOException {
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=" + CsvUtil.fileName(prefix, "csv"));
        PrintWriter out = resp.getWriter();
        out.print(CsvUtil.build(headers, rows));
        out.flush();
    }
}