package com.hupanlinyu.controller;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.hupanlinyu.service.SecurityService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import java.util.ArrayList;
import java.util.List;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 保安业务接口：/api/security/*
 * 查看类（overview/board/staff/list/shift/list/point/list/patrol/list/patrol/my/visitor/list/event/list）
 * 面向保安、后勤、系统管理员；访客/巡逻/事件登记面向三者；排班与巡逻点维护仅后勤、系统管理员；
 * 访客删除、事件删除仅后勤、系统管理员。
 */
@WebServlet("/api/security/*")
public class SecurityServlet extends BaseServlet {

    private final SecurityService service = new SecurityService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "overview":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.overview();

            case "board":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.board();

            case "staff/list":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.staffList(param(req, "post"));

            // ---------- 排班 ----------
            case "shift/list":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.listShifts(param(req, "startDate"), param(req, "endDate"));

            case "shift/save":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.saveShift(intVal(body, "id", 0), str(body, "date"), str(body, "shift"),
                        nullableInt(body, "staffId"), str(body, "staffName"), str(body, "post"), str(body, "phone"));

            case "shift/delete":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.deleteShift(intVal(body, "id", 0));

            // ---------- 巡逻人员排班（v8） ----------
            case "patrol-shift/list":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.listPatrolShifts(param(req, "startDate"), param(req, "endDate"));

            case "patrol-shift/save":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.savePatrolShift(intVal(body, "id", 0), str(body, "date"), str(body, "shift"),
                        nullableInt(body, "staffId"), str(body, "area"), str(body, "note"));

            case "patrol-shift/delete":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.deletePatrolShift(intVal(body, "id", 0));

            // ---------- 巡逻点 ----------
            case "point/list":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.listPoints();

            case "point/save":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.savePoint(intVal(body, "id", 0), str(body, "name"), str(body, "location"),
                        str(body, "area"), nullableInt(body, "sortNo"), boolOrNull(body, "enabled"));

            case "point/delete":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.deletePoint(intVal(body, "id", 0));

            // ---------- 巡逻记录 ----------
            case "patrol/list":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.listPatrol(param(req, "date"), param(req, "status"), nullableIntParam(req, "limit"));

            case "patrol/my":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.myPatrol(nullableIntParam(req, "limit"));

            case "patrol/save":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.savePatrol(intVal(body, "pointId", 0), str(body, "status"),
                        str(body, "remark"), photoList(body));

            // ---------- 访客 ----------
            case "visitor/list":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.listVisitors(param(req, "keyword"), param(req, "status"));

            case "visitor/save":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.saveVisitor(str(body, "visitorName"), str(body, "phone"), str(body, "reason"),
                        str(body, "ownerName"), str(body, "ownerRoom"), str(body, "plateNo"), str(body, "remark"));

            case "visitor/leave":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.leaveVisitor(intVal(body, "id", 0));

            case "visitor/refuse":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.refuseVisitor(intVal(body, "id", 0));

            case "visitor/delete":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.deleteVisitor(intVal(body, "id", 0));

            // ---------- 事件 ----------
            case "event/list":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.listEvents(nullableIntParam(req, "status"), param(req, "level"),
                        param(req, "keyword"));

            case "event/save":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.saveEvent(str(body, "title"), str(body, "type"), str(body, "level"),
                        str(body, "location"), str(body, "description"), photoList(body));

            case "event/handle":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.handleEvent(intVal(body, "id", 0), str(body, "result"), nullableInt(body, "status"));

            case "event/delete":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.deleteEvent(intVal(body, "id", 0));

            default:
                throw new BizException(404, "接口不存在");
        }
    }

    private List<String> photoList(JsonObject body) {
        List<String> photos = new ArrayList<>();
        for (JsonElement el : arr(body, "photos")) {
            if (el != null && el.isJsonPrimitive()) {
                photos.add(el.getAsString());
            }
        }
        return photos;
    }

    private Integer nullableInt(JsonObject body, String key) {
        if (body == null || !body.has(key) || body.get(key).isJsonNull()) {
            return null;
        }
        try {
            return body.get(key).getAsInt();
        } catch (Exception e) {
            return null;
        }
    }

    /** 同时兼容 JSON true/false 与 1/0（Gson 对数字调用 getAsBoolean 会把 1 误判为 false）。 */
    private Boolean boolOrNull(JsonObject body, String key) {
        if (body == null || !body.has(key) || body.get(key).isJsonNull()) {
            return null;
        }
        try {
            JsonElement el = body.get(key);
            if (!el.isJsonPrimitive()) {
                return null;
            }
            JsonPrimitive p = el.getAsJsonPrimitive();
            if (p.isBoolean()) {
                return p.getAsBoolean();
            }
            if (p.isNumber()) {
                return p.getAsInt() != 0;
            }
            String s = p.getAsString().trim();
            if ("1".equals(s) || "true".equalsIgnoreCase(s) || "是".equals(s)) {
                return true;
            }
            if ("0".equals(s) || "false".equalsIgnoreCase(s) || "否".equals(s)) {
                return false;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private Integer nullableIntParam(HttpServletRequest req, String key) {
        String value = param(req, key);
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
