package com.hupanlinyu.controller;

import com.hupanlinyu.dao.OwnerDao;
import com.hupanlinyu.dao.WorkerDao;
import com.hupanlinyu.model.Owner;
import com.hupanlinyu.model.User;
import com.hupanlinyu.model.Worker;
import com.hupanlinyu.service.OrderService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.CsvUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 报修工单接口：/api/order/{list|detail|submit|updateDraft|submitDraft|accept|dispatch|reassign|
 * cancel|start|complete|urgent|building|workers|export}
 * v2：分页、按角色收窄、草稿编辑/提交、取消、转派、派单推荐、CSV 导出。
 */
@WebServlet("/api/order/*")
public class OrderServlet extends BaseServlet {

    private final OrderService service = new OrderService();
    private final OwnerDao ownerDao = new OwnerDao();
    private final WorkerDao workerDao = new WorkerDao();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "list": {
                requireRole(req, Constants.ROLE_SYSADMIN, Constants.ROLE_LOGISTICS,
                        Constants.ROLE_WORKER, Constants.ROLE_OWNER, Constants.ROLE_DISPATCHER);
                return service.list(statusParam(req, body), str(body, "building", param(req, "building")),
                        castPriority(req, body), str(body, "keyword", param(req, "keyword")),
                        castOwnerId(req), castBool(req, body, "onlyDraft"),
                        intParam(req, "page", 1), intParam(req, "pageSize", 10));
            }
            case "detail": {
                requireRole(req, Constants.ROLE_SYSADMIN, Constants.ROLE_LOGISTICS,
                        Constants.ROLE_WORKER, Constants.ROLE_OWNER, Constants.ROLE_DISPATCHER);
                return service.detail(intVal(body, "id", intParam(req, "id", 0)));
            }
            case "submit": {
                requireRole(req, Constants.ROLE_OWNER);
                Owner owner = ownerProfile(req);
                Map<String, Object> created = service.submit(owner, str(body, "room"), str(body, "faultType"),
                        str(body, "description"), photoList(body), intVal(body, "priority", 0),
                        bool(body, "draft", false), fileIds(body));
                // v3：业主可选择"提交后自动派单"
                if (bool(body, "autoDispatch", false) && !bool(body, "draft", false)) {
                    Map<String, Object> dispatchInfo = service.autoDispatch(((Number) created.get("id")).intValue());
                    created.put("dispatch", dispatchInfo);
                }
                return created;
            }
            case "dispatcherSubmit": {
                requireRole(req, Constants.ROLE_DISPATCHER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.submitByDispatcher(intVal(body, "ownerId", 0), str(body, "room"),
                        str(body, "faultType"), str(body, "description"), photoList(body),
                        intVal(body, "priority", 0), bool(body, "autoDispatch", true), fileIds(body));
            }
            case "owners": {
                requireRole(req, Constants.ROLE_DISPATCHER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.searchOwners(str(body, "keyword", param(req, "keyword")));
            }
            case "autoDispatch":
                requireRole(req, Constants.ROLE_DISPATCHER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.autoDispatch(intVal(body, "id", intParam(req, "id", 0)));
            case "autoDispatchAll":
                requireRole(req, Constants.ROLE_DISPATCHER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.autoDispatchAll();
            case "updateDraft": {
                requireRole(req, Constants.ROLE_OWNER);
                Owner owner = ownerProfile(req);
                return service.updateDraft(intVal(body, "id", 0), owner.id, str(body, "room"),
                        str(body, "faultType"), str(body, "description"), photoList(body),
                        intVal(body, "priority", 0), fileIds(body));
            }
            case "submitDraft": {
                requireRole(req, Constants.ROLE_OWNER);
                Owner owner = ownerProfile(req);
                return service.submitDraft(intVal(body, "id", 0), owner.id);
            }
            case "accept":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.accept(intVal(body, "id", 0));
            case "dispatch": {
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                int workerId = intVal(body, "workerId", 0);
                String workerName = str(body, "workerName");
                if (workerName == null || workerName.isEmpty()) {
                    Worker w = workerDao.findById(workerId);
                    workerName = w == null ? "" : w.name;
                }
                return service.dispatch(intVal(body, "id", 0), workerId, workerName);
            }
            case "reassign": {
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                int workerId = intVal(body, "workerId", 0);
                Worker w = workerDao.findById(workerId);
                if (w == null) {
                    throw new BizException(404, "维修人员不存在");
                }
                return service.reassign(intVal(body, "id", 0), workerId, w.name, str(body, "reason"));
            }
            case "cancel":
                requireRole(req, Constants.ROLE_OWNER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.cancel(intVal(body, "id", 0), str(body, "reason"));
            case "start":
                requireRole(req, Constants.ROLE_WORKER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.startWork(intVal(body, "id", 0));
            case "complete": {
                requireRole(req, Constants.ROLE_WORKER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                User u = user(req);
                int workerId = 0;
                String workerName = u.name;
                if (Constants.ROLE_WORKER.equals(u.role)) {
                    Worker w = new com.hupanlinyu.service.WorkerProfileService().profile(u.id);
                    if (w != null) {
                        workerId = w.id;
                        workerName = w.name;
                    }
                }
                List<Map<String, Object>> materials = new ArrayList<>();
                for (JsonElement el : arr(body, "materials")) {
                    JsonObject m = el.getAsJsonObject();
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("itemId", m.get("itemId").getAsInt());
                    row.put("name", m.has("name") ? m.get("name").getAsString() : "");
                    row.put("qty", m.get("qty").getAsInt());
                    materials.add(row);
                }
                return service.complete(intVal(body, "id", 0), workerId, workerName,
                        str(body, "content"), materials, fileIds(body));
            }
            case "ownerAccept": {
                requireRole(req, Constants.ROLE_OWNER);
                return service.acceptComplete(intVal(body, "id", 0), str(body, "note", ""));
            }
            case "ownerRework": {
                requireRole(req, Constants.ROLE_OWNER);
                return service.requestRework(intVal(body, "id", 0), str(body, "note", ""));
            }
            case "urgent":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.urgentPending();
            case "building":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.statsByBuilding();
            case "workers":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.workersForDispatch(str(body, "faultType", param(req, "faultType")));
            case "export":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                exportCsv(resp, service.listForExport(statusParam(req, body),
                        str(body, "building", param(req, "building")), castPriority(req, body),
                        str(body, "keyword", param(req, "keyword")), castBool(req, body, "onlyDraft")));
                return null;
            case "demoCreate":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                throw new BizException(400, "「生成随机工单」为纯前端 Mock 演示功能，真实运行请由业主提交报修");
            default:
                throw new BizException(404, "接口不存在");
        }
    }

    private Owner ownerProfile(HttpServletRequest req) {
        User u = user(req);
        Owner owner;
        try {
            owner = ownerDao.findByUserId(u.id);
        } catch (Exception e) {
            throw new BizException(500, "业主档案查询失败");
        }
        if (owner == null) {
            throw new BizException("业主档案不存在，请重新注册");
        }
        return owner;
    }

    private List<String> photoList(JsonObject body) {
        List<String> photos = new ArrayList<>();
        for (JsonElement el : arr(body, "photos")) {
            photos.add(el.getAsString());
        }
        return photos;
    }

    private List<Integer> fileIds(JsonObject body) {
        List<Integer> ids = new ArrayList<>();
        JsonArray arr = arr(body, "fileIds");
        for (JsonElement el : arr) {
            try {
                ids.add(el.getAsInt());
            } catch (Exception ignored) {
                // 忽略非法 id
            }
        }
        return ids;
    }

    private void exportCsv(HttpServletResponse resp, List<Map<String, Object>> rows) throws IOException {
        List<String> headers = java.util.Arrays.asList(
                "工单号", "业主", "楼栋", "房号", "故障类型", "紧急程度", "状态",
                "维修人员", "提交时间", "完成时间", "取消原因");
        List<Object[]> data = new ArrayList<>();
        for (Map<String, Object> o : rows) {
            data.add(new Object[]{
                    o.get("orderNo"), o.get("ownerName"), o.get("building"), o.get("room"),
                    o.get("faultType"), priorityText(o.get("priority")), statusText(o.get("status")),
                    o.get("assignedWorkerName"), o.get("createdAt"), o.get("finishedAt"), o.get("cancelReason")
            });
        }
        writeCsv(resp, "orders", headers, data);
    }

    private String priorityText(Object p) {
        int v = p == null ? 0 : ((Number) p).intValue();
        return v >= 2 ? "特急" : (v == 1 ? "紧急" : "普通");
    }

    private String statusText(Object s) {
        int v = s == null ? 0 : ((Number) s).intValue();
        return Constants.statusLabel(v);
    }

    private void writeCsv(HttpServletResponse resp, String prefix, List<String> headers, List<Object[]> rows) throws IOException {
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=" + CsvUtil.fileName(prefix, "csv"));
        PrintWriter out = resp.getWriter();
        out.print(CsvUtil.build(headers, rows));
        out.flush();
    }

    private Integer statusParam(HttpServletRequest req, JsonObject body) {
        String s = param(req, "status");
        if (s != null && !s.isEmpty()) {
            return Integer.parseInt(s);
        }
        if (body.has("status") && !body.get("status").isJsonNull()) {
            try {
                return body.get("status").getAsInt();
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    private Integer castPriority(HttpServletRequest req, JsonObject body) {
        String s = req.getParameter("priority");
        if (s == null || s.isEmpty()) {
            s = body.has("priority") && !body.get("priority").isJsonNull() ? body.get("priority").getAsString() : null;
        }
        return s == null || s.isEmpty() ? null : Integer.parseInt(s);
    }

    private Integer castOwnerId(HttpServletRequest req) {
        String s = param(req, "ownerId");
        return s == null || s.isEmpty() ? null : Integer.parseInt(s);
    }

    private Boolean castBool(HttpServletRequest req, JsonObject body, String key) {
        String s = param(req, key);
        if (s == null || s.isEmpty()) {
            return body.has(key) ? bool(body, key, false) : null;
        }
        return Boolean.parseBoolean(s);
    }

}