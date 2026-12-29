package com.hupanlinyu.controller;

import com.hupanlinyu.service.ArchiveService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 维修留档接口：/api/archive/{list|detail}
 * 角色：后勤/系统/维修人员（留档可检索）。
 */
@WebServlet("/api/archive/*")
public class ArchiveServlet extends BaseServlet {

    private final ArchiveService service = new ArchiveService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        requireRole(req, "logistics", "sysadmin", "worker");
        switch (action) {
            case "list":
                return service.list(param(req, "building"), param(req, "startDate"),
                        param(req, "endDate"), param(req, "keyword"),
                        intParam(req, "page", 1), intParam(req, "pageSize", 8));
            case "detail": {
                int id = intParam(req, "id", 0);
                if (id == 0) {
                    id = intVal(body(req), "id", 0);
                }
                return service.detail(id);
            }
            default:
                throw new com.hupanlinyu.util.BizException(404, "接口不存在");
        }
    }

}