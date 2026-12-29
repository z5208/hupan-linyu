package com.hupanlinyu.controller;

import com.google.gson.JsonObject;
import com.hupanlinyu.service.VehicleService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 车辆出入接口：/api/vehicle/*
 * 查看（车位/车辆/出入/统计/工作台可放行车辆）：后勤、系统管理员、保安；
 * 车位与车辆档案维护：后勤、系统管理员；放行与出入登记：保安、后勤、系统管理员；
 * 我的车辆（mine）：业主。
 * 另提供 owner 下拉辅助接口（logistics/sysadmin），用于车辆档案关联业主。
 */
@WebServlet("/api/vehicle/*")
public class VehicleServlet extends BaseServlet {

    private final VehicleService service = new VehicleService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            // ---------- 车位 ----------
            case "space/list":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_SECURITY);
                return service.listSpaces(param(req, "area"), param(req, "status"));

            case "space/save":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.saveSpace(intVal(body, "id", 0), str(body, "code"), str(body, "area"),
                        str(body, "type"), str(body, "status"), str(body, "plateNo"), str(body, "ownerName"));

            case "space/delete":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.deleteSpace(intVal(body, "id", 0));

            // ---------- 车辆档案 ----------
            case "vehicle/list":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_SECURITY);
                return service.listVehicles(param(req, "keyword"), param(req, "status"), param(req, "type"),
                        nullableIntParam(req, "ownerId"));

            case "vehicle/save":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.saveVehicle(intVal(body, "id", 0), str(body, "plateNo"),
                        nullableInt(body, "ownerId"), str(body, "ownerName"), str(body, "type"),
                        str(body, "spaceCode"), str(body, "phone"), str(body, "validUntil"), str(body, "status"));

            case "vehicle/delete":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.deleteVehicle(intVal(body, "id", 0));

            case "mine":
                requireRole(req, Constants.ROLE_OWNER);
                return service.mine();

            // ---------- 出入记录 ----------
            case "access/list":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_SECURITY);
                return service.listAccess(param(req, "keyword"), param(req, "direction"), param(req, "date"),
                        nullableIntParam(req, "limit"));

            case "access/add":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.addAccess(str(body, "plateNo"), str(body, "direction"), str(body, "gate"),
                        str(body, "way"), str(body, "fee"), str(body, "remark"));

            case "release":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.release(str(body, "plateNo"), str(body, "gate"), str(body, "direction"));

            // ---------- 统计 / 辅助 ----------
            case "stats":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_SECURITY);
                return service.stats();

            case "gate/options":
                requireRole(req, Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.gateOptions();

            case "owners":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.owners(param(req, "keyword"));

            default:
                throw new BizException(404, "接口不存在");
        }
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
