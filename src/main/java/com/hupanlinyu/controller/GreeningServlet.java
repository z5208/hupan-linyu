package com.hupanlinyu.controller;

import com.google.gson.JsonObject;
import com.hupanlinyu.model.User;
import com.hupanlinyu.service.GreeningService;
import com.hupanlinyu.util.BizException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 绿化养护接口：/api/greening/{overview|area/*|task/*|record/*|my|staff/list}
 *
 * 查看（overview / area/list / task/list / record/list / my / staff/list）：
 *   logistics、sysadmin、greening（greening 仅查看任务/记录/台账，并可在“我的养护”执行本人任务）
 * 维护（area/save、area/delete、task/save、task/delete）：logistics、sysadmin
 * 执行（task/start、record/save）：greening、logistics、sysadmin
 */
@WebServlet("/api/greening/*")
public class GreeningServlet extends BaseServlet {

    private final GreeningService service = new GreeningService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            // ---------- 总览 ----------
            case "overview":
                requireRole(req, "logistics", "sysadmin", "greening");
                return service.overview();

            // ---------- 绿化区域台账 ----------
            case "area/list":
                requireRole(req, "logistics", "sysadmin", "greening");
                return service.listAreas(param(req, "keyword"));
            case "area/save":
                requireRole(req, "logistics", "sysadmin");
                return service.saveArea(body);
            case "area/delete":
                requireRole(req, "logistics", "sysadmin");
                return service.deleteArea(intVal(body, "id", 0));

            // ---------- 养护任务 ----------
            case "task/list":
                requireRole(req, "logistics", "sysadmin", "greening");
                return service.listTasks(param(req, "status"), param(req, "date"), param(req, "keyword"));
            case "task/save":
                requireRole(req, "logistics", "sysadmin");
                return service.saveTask(body);
            case "task/start":
                requireRole(req, "greening", "logistics", "sysadmin");
                return service.startTask(intVal(body, "id", 0));
            case "task/delete":
                requireRole(req, "logistics", "sysadmin");
                return service.deleteTask(intVal(body, "id", 0));

            // ---------- 养护记录 ----------
            case "record/list": {
                requireRole(req, "logistics", "sysadmin", "greening");
                int taskId = intParam(req, "taskId", 0);
                return service.listRecords(taskId > 0 ? taskId : null, intParam(req, "limit", 30));
            }
            case "record/save": {
                requireRole(req, "greening", "logistics", "sysadmin");
                User u = user(req);
                return service.saveRecord(body, u);
            }

            // ---------- 我的养护台 ----------
            case "my": {
                requireRole(req, "logistics", "sysadmin", "greening");
                User u = user(req);
                return service.my(u);
            }

            // ---------- 员工下拉（按岗位） ----------
            case "staff/list":
                requireRole(req, "logistics", "sysadmin", "greening");
                return service.listStaff(param(req, "post"));

            default:
                throw new BizException(404, "接口不存在");
        }
    }
}
