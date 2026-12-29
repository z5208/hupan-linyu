package com.hupanlinyu.controller;

import com.google.gson.JsonObject;
import com.hupanlinyu.model.User;
import com.hupanlinyu.service.OwnerArchiveService;
import com.hupanlinyu.util.BizException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 业主档案接口：/api/owner-archive/{list|detail|save|member/*|pet/*|log/list|me|updateMe}
 *
 * 查看（list / detail / log/list）：logistics、sysadmin、dispatcher（log/list 额外允许 owner 查本人）
 * 维护（save / member/save / member/delete / pet/save / pet/delete）：logistics、sysadmin
 * 业主本人（me / updateMe）：owner
 */
@WebServlet("/api/owner-archive/*")
public class OwnerArchiveServlet extends BaseServlet {

    private final OwnerArchiveService service = new OwnerArchiveService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "list":
                requireRole(req, "logistics", "sysadmin", "dispatcher");
                return service.list(param(req, "keyword"), param(req, "building"), param(req, "status"));

            case "detail":
                requireRole(req, "logistics", "sysadmin", "dispatcher");
                return service.detail(intParam(req, "id", 0));

            case "save":
                requireRole(req, "logistics", "sysadmin");
                return service.save(body, user(req));

            case "member/save":
                requireRole(req, "logistics", "sysadmin");
                return service.saveMember(body);

            case "member/delete":
                requireRole(req, "logistics", "sysadmin");
                return service.deleteMember(intVal(body, "id", 0));

            case "pet/save":
                requireRole(req, "logistics", "sysadmin");
                return service.savePet(body);

            case "pet/delete":
                requireRole(req, "logistics", "sysadmin");
                return service.deletePet(intVal(body, "id", 0));

            case "log/list": {
                requireRole(req, "logistics", "sysadmin", "dispatcher", "owner");
                int ownerId = intParam(req, "ownerId", 0);
                return service.logs(ownerId > 0 ? ownerId : null, user(req));
            }

            case "me": {
                requireRole(req, "owner");
                User u = user(req);
                return service.me(u);
            }

            case "updateMe": {
                requireRole(req, "owner");
                User u = user(req);
                return service.updateMe(body, u);
            }

            default:
                throw new BizException(404, "接口不存在");
        }
    }
}
