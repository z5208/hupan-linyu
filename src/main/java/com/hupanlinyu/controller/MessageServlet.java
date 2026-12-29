package com.hupanlinyu.controller;

import com.hupanlinyu.service.MessageService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Ctx;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 站内消息接口：/api/message/{list|unread|read|readAll}
 * 所有登录角色只能操作自己的消息（接收人取自 Session）。
 */
@WebServlet("/api/message/*")
public class MessageServlet extends BaseServlet {

    private final MessageService service = new MessageService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        requireRole(req, "sysadmin", "logistics", "worker", "owner");
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "list": {
                Boolean unread = "1".equals(param(req, "unread")) || "true".equals(param(req, "unread"));
                return service.list(Ctx.userId(), unread ? Boolean.TRUE : null,
                        intParam(req, "page", 1), intParam(req, "pageSize", 20));
            }
            case "unread": {
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("unread", service.unreadCount(Ctx.userId()));
                return result;
            }
            case "read":
                return service.markRead(intVal(body, "id", 0));
            case "readAll":
                return service.markAllRead();
            default:
                throw new BizException(404, "接口不存在");
        }
    }

}