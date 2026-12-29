package com.hupanlinyu.controller;

import com.hupanlinyu.model.Notice;
import com.hupanlinyu.model.User;
import com.hupanlinyu.service.UserService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 系统管理接口：/api/user/{list|create|update|reset|toggle|noticeList|noticeCreate|noticeUpdate|noticeDelete}
 * v2：重置密码返回随机临时密码；公告支持富文本编辑（服务端白名单过滤）。
 */
@WebServlet("/api/user/*")
public class UserServlet extends BaseServlet {

    private final UserService service = new UserService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        requireRole(req, Constants.ROLE_SYSADMIN);
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "list":
                return service.list(param(req, "role"), param(req, "keyword"));
            case "create":
                return service.create(str(body, "username"), str(body, "password"),
                        str(body, "name"), str(body, "phone"), str(body, "role"),
                        str(body, "trade"), str(body, "building"), str(body, "room"));
            case "update": {
                service.update(intVal(body, "id", 0), str(body, "name"), str(body, "phone"),
                        str(body, "role"), body.has("enabled") ? bool(body, "enabled", true) : null);
                User u = user(req);
                if (u.id == intVal(body, "id", 0)) {
                    return "用户已更新（如修改的是本人信息，请重新登录）";
                }
                return "用户已更新";
            }
            case "reset": {
                String temp = service.resetPassword(intVal(body, "id", 0));
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("tempPassword", temp);
                result.put("message", "密码已重置为临时密码，请通知用户登录后修改");
                return result;
            }
            case "toggle":
                return service.toggleEnabled(intVal(body, "id", 0));
            case "noticeList":
                return service.notices();
            case "noticeCreate": {
                Notice n = service.createNotice(str(body, "title"), str(body, "content"),
                        bool(body, "top", false));
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("id", n.id);
                result.put("message", "公告已发布");
                return result;
            }
            case "noticeUpdate": {
                service.updateNotice(intVal(body, "id", 0), str(body, "title"),
                        str(body, "content"), bool(body, "top", false));
                return "公告已更新";
            }
            case "noticeDelete":
                service.deleteNotice(intVal(body, "id", 0));
                return "公告已删除";
            default:
                throw new BizException(404, "接口不存在");
        }
    }
}