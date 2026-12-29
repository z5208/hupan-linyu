package com.hupanlinyu.controller;

import com.hupanlinyu.model.User;
import com.hupanlinyu.service.ScheduleService;
import com.hupanlinyu.service.WorkerProfileService;
import com.hupanlinyu.util.BizException;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 后台排班接口：/api/schedule/{list|save|swap|temp|delete|mine|duty}
 * 角色：list/save/swap/temp/delete/duty 后勤/系统；mine 维修人员。
 */
@WebServlet("/api/schedule/*")
public class ScheduleServlet extends BaseServlet {

    private final ScheduleService service = new ScheduleService();
    private final WorkerProfileService workerProfileService = new WorkerProfileService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "list":
                requireRole(req, "logistics", "sysadmin");
                return service.list(param(req, "startDate"), param(req, "endDate"),
                        intParam(req, "workerId"));
            case "save":
                requireRole(req, "logistics", "sysadmin");
                return service.save(str(body, "date"), str(body, "shift"),
                        intVal(body, "workerId", 0), str(body, "note"));
            case "swap":
                requireRole(req, "logistics", "sysadmin");
                return service.swap(intVal(body, "aId", 0), intVal(body, "bId", 0));
            case "temp":
                requireRole(req, "logistics", "sysadmin");
                return service.addTemp(str(body, "date"), str(body, "shift"),
                        intVal(body, "workerId", 0));
            case "delete":
                requireRole(req, "logistics", "sysadmin");
                service.delete(intVal(body, "id", 0));
                return "排班已删除";
            case "auto": {
                requireRole(req, "logistics", "sysadmin");
                List<String> shifts = new ArrayList<>();
                for (com.google.gson.JsonElement el : arr(body, "shifts")) {
                    shifts.add(el.getAsString());
                }
                return service.autoArrange(str(body, "startDate"), str(body, "endDate"),
                        shifts, bool(body, "keepExisting", true), user(req).name);
            }
            case "duty": {
                requireRole(req, "logistics", "sysadmin", "worker");
                String date = param(req, "date");
                if (date == null || date.isEmpty()) {
                    date = str(body, "date");
                }
                return service.dutyByDate(date);
            }
            case "mine": {
                requireRole(req, "worker");
                User u = user(req);
                com.hupanlinyu.model.Worker w = workerProfileService.profile(u.id);
                if (w == null) {
                    throw new BizException("维修人员档案不存在");
                }
                return service.mySchedule(w.id);
            }
            default:
                throw new BizException(404, "接口不存在");
        }
    }

    private Integer intParam(HttpServletRequest req, String key) {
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
}