package com.hupanlinyu.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.hupanlinyu.service.FacilityService;
import com.hupanlinyu.util.BizException;
import java.util.ArrayList;
import java.util.List;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 设施设备模块接口：/api/facility/*
 * 查看/维护类：logistics / sysadmin / equipment；巡检执行与个人巡检台额外允许 worker。
 * 路由：overview；equipment/{list|save|delete|maintain}；plan/{list|save|delete}；
 *       inspection/{list|save|my|remind}；fire/{list|save|delete|check|checks}；
 *       elevator/{list|save|delete}；maintenance/{list|save|start|finish|delete}。
 */
@WebServlet("/api/facility/*")
public class FacilityServlet extends BaseServlet {

    private static final String[] ADMIN_ROLES = {"logistics", "sysadmin", "equipment"};
    private static final String[] INSPECTION_ROLES = {"logistics", "sysadmin", "equipment", "worker"};

    private final FacilityService service = new FacilityService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject b = body(req);
        switch (action) {
            // ---------- 概览 / 下拉辅助 ----------
            case "overview":
                requireRole(req, ADMIN_ROLES);
                return service.overview();
            case "worker/list":
                requireRole(req, ADMIN_ROLES);
                return service.workerList();

            // ---------- 设备台账 ----------
            case "equipment/list":
                requireRole(req, ADMIN_ROLES);
                return service.equipmentList(param(req, "keyword"), param(req, "category"), queryInt(req, "status"));
            case "equipment/save":
                requireRole(req, ADMIN_ROLES);
                return service.saveEquipment(bodyId(b), str(b, "code"), str(b, "name"), str(b, "category", "OTHER"),
                        str(b, "location", ""), str(b, "brand", ""), str(b, "model", ""), str(b, "startDate"),
                        optInt(b, "status"), optInt(b, "ownerId"), str(b, "ownerName", ""),
                        optInt(b, "inspectCycle"), str(b, "remark", ""));
            case "equipment/delete":
                requireRole(req, ADMIN_ROLES);
                return service.deleteEquipment(intVal(b, "id", 0));
            case "equipment/maintain":
                requireRole(req, ADMIN_ROLES);
                return service.maintainEquipment(intVal(b, "id", 0), str(b, "title"), str(b, "faultDesc"),
                        optInt(b, "priority"));

            // ---------- 巡检计划 ----------
            case "plan/list": {
                requireRole(req, ADMIN_ROLES);
                Integer equipmentId = queryInt(req, "equipmentId");
                if (equipmentId != null && equipmentId <= 0) {
                    equipmentId = null;
                }
                return service.planList(equipmentId);
            }
            case "plan/save":
                requireRole(req, ADMIN_ROLES);
                return service.savePlan(bodyId(b), optInt(b, "equipmentId"), str(b, "checkItem"),
                        str(b, "frequency"), str(b, "nextDate"), optInt(b, "ownerId"), str(b, "ownerName", ""),
                        optBool(b, "enabled"));
            case "plan/delete":
                requireRole(req, ADMIN_ROLES);
                return service.deletePlan(intVal(b, "id", 0));

            // ---------- 巡检记录 ----------
            case "inspection/list": {
                requireRole(req, INSPECTION_ROLES);
                String mineParam = param(req, "mine");
                boolean mine = "1".equals(mineParam) || "true".equalsIgnoreCase(mineParam);
                return service.inspectionList(queryInt(req, "planId"), queryInt(req, "equipmentId"),
                        param(req, "result"), queryInt(req, "limit"), mine, user(req));
            }
            case "inspection/save": {
                requireRole(req, INSPECTION_ROLES);
                List<String> photos = new ArrayList<>();
                JsonArray arr = arr(b, "photos");
                for (JsonElement el : arr) {
                    if (el != null && el.isJsonPrimitive()) {
                        photos.add(el.getAsString());
                    }
                }
                return service.inspectionSave(intVal(b, "planId", 0), str(b, "result"), str(b, "remark", ""),
                        photos, user(req));
            }
            case "inspection/my":
                requireRole(req, INSPECTION_ROLES);
                return service.inspectionMy(user(req));
            case "inspection/remind":
                requireRole(req, ADMIN_ROLES);
                return service.inspectionRemind();

            // ---------- 消防安全 ----------
            case "fire/list":
                requireRole(req, ADMIN_ROLES);
                return service.fireList(param(req, "keyword"), param(req, "category"), param(req, "status"));
            case "fire/save":
                requireRole(req, ADMIN_ROLES);
                return service.saveFire(bodyId(b), str(b, "code"), str(b, "name"), str(b, "category", "灭火器"),
                        str(b, "location", ""), optInt(b, "quantity"), str(b, "expireDate"), str(b, "remark", ""));
            case "fire/delete":
                requireRole(req, ADMIN_ROLES);
                return service.deleteFire(intVal(b, "id", 0));
            case "fire/check":
                requireRole(req, ADMIN_ROLES);
                return service.fireCheck(intVal(b, "facilityId", 0), str(b, "result"), str(b, "remark", ""), user(req));
            case "fire/checks": {
                requireRole(req, ADMIN_ROLES);
                Integer facilityId = queryInt(req, "facilityId");
                if (facilityId != null && facilityId <= 0) {
                    facilityId = null;
                }
                return service.fireChecks(facilityId, queryInt(req, "limit"));
            }

            // ---------- 电梯年检 / 维保 ----------
            case "elevator/list":
                requireRole(req, ADMIN_ROLES);
                return service.elevatorList(param(req, "keyword"));
            case "elevator/save":
                requireRole(req, ADMIN_ROLES);
                return service.saveElevator(bodyId(b), str(b, "elevatorCode"), str(b, "building", ""),
                        str(b, "brand", ""), str(b, "maintenanceUnit", ""), str(b, "lastCheckDate"),
                        str(b, "nextCheckDate"), str(b, "nextMaintenanceDate"), str(b, "remark", ""));
            case "elevator/delete":
                requireRole(req, ADMIN_ROLES);
                return service.deleteElevator(intVal(b, "id", 0));

            // ---------- 维保工单 ----------
            case "maintenance/list":
                requireRole(req, ADMIN_ROLES);
                return service.maintenanceList(queryInt(req, "status"), param(req, "keyword"));
            case "maintenance/save":
                requireRole(req, ADMIN_ROLES);
                return service.saveMaintenance(bodyId(b), optInt(b, "equipmentId"), str(b, "equipmentName"),
                        str(b, "title"), str(b, "faultDesc"), optInt(b, "priority"), optInt(b, "status"),
                        optInt(b, "assigneeId"), str(b, "assigneeName", ""), str(b, "planDate"));
            case "maintenance/start":
                requireRole(req, ADMIN_ROLES);
                return service.startMaintenance(intVal(b, "id", 0));
            case "maintenance/finish":
                requireRole(req, ADMIN_ROLES);
                return service.finishMaintenance(intVal(b, "id", 0), str(b, "result"));
            case "maintenance/delete":
                requireRole(req, ADMIN_ROLES);
                return service.deleteMaintenance(intVal(b, "id", 0));

            default:
                throw new BizException(404, "接口不存在");
        }
    }

    // ---------------- 参数助手 ----------------

    /** 可选整数：缺省 / null / 非数字 → null */
    private Integer optInt(JsonObject o, String key) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) {
            return null;
        }
        try {
            return o.get(key).getAsInt();
        } catch (Exception e) {
            return null;
        }
    }

    /** 可选布尔：兼容 true/false、1/0、"1"/"true" */
    private Boolean optBool(JsonObject o, String key) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) {
            return null;
        }
        try {
            JsonElement el = o.get(key);
            if (el.isJsonPrimitive()) {
                JsonPrimitive p = el.getAsJsonPrimitive();
                if (p.isBoolean()) {
                    return p.getAsBoolean();
                }
                if (p.isNumber()) {
                    return p.getAsInt() != 0;
                }
                String s = p.getAsString();
                return "1".equals(s) || "true".equalsIgnoreCase(s) || "on".equalsIgnoreCase(s) || "yes".equalsIgnoreCase(s);
            }
        } catch (Exception ignored) {
            // 非法值按未传处理
        }
        return null;
    }

    /** 可选 query 整数 */
    private Integer queryInt(HttpServletRequest req, String key) {
        String s = param(req, key);
        if (s == null || s.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** body.id：缺省或 <=0 视为新增（null） */
    private Integer bodyId(JsonObject b) {
        Integer id = optInt(b, "id");
        return id != null && id > 0 ? id : null;
    }
}
