package com.hupanlinyu.controller;

import com.hupanlinyu.model.User;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.JsonUtil;
import com.hupanlinyu.util.Result;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 控制器基类：统一异常分层处理（业务异常→统一响应结构，堆栈仅进日志）、
 * 角色授权助手、JSON 参数解析助手。
 * 调用方向：Controller -> Service -> DAO（单向，禁止反向依赖）。
 */
public abstract class BaseServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        process(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        process(req, resp);
    }

    /** 统一入口：业务异常转统一响应；未知异常仅记日志，不回传堆栈 */
    private void process(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Object data = doAction(req, resp);
            if (data != null) {
                JsonUtil.write(resp, Result.ok(data));
            }
        } catch (BizException e) {
            if (e.getCode() >= 500) {
                e.printStackTrace(); // 服务端错误堆栈仅入日志
            }
            JsonUtil.write(resp, Result.err(e));
        } catch (Exception e) {
            e.printStackTrace();
            JsonUtil.write(resp, Result.err(500, "服务器繁忙，请稍后重试"));
        }
    }

    /** 子类实现业务分发；返回 null 表示已自行写出响应 */
    protected abstract Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception;

    // ---------------- 工具助手 ----------------

    /** 子路径动作名：如 /api/order/list -> "list" */
    protected String action(HttpServletRequest req) {
        String path = req.getPathInfo();
        return path == null ? "" : path.replaceFirst("^/", "");
    }

    /** 当前登录用户（Session 判定键 "user"） */
    protected User user(HttpServletRequest req) {
        Object u = req.getSession().getAttribute("user");
        return u instanceof User ? (User) u : null;
    }

    /** 角色授权：未登录抛 401，角色不符抛 403 */
    protected void requireRole(HttpServletRequest req, String... roles) {
        User u = user(req);
        if (u == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        for (String role : roles) {
            if (role.equals(u.role)) {
                return;
            }
        }
        throw new BizException(403, "当前角色无权执行该操作");
    }

    protected String str(JsonObject o, String key) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) {
            return null;
        }
        return o.get(key).getAsString();
    }

    protected String str(JsonObject o, String key, String def) {
        String v = str(o, key);
        return v == null || v.isEmpty() ? def : v;
    }

    protected int intVal(JsonObject o, String key, int def) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) {
            return def;
        }
        try {
            return o.get(key).getAsInt();
        } catch (Exception e) {
            return def;
        }
    }

    protected boolean bool(JsonObject o, String key, boolean def) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) {
            return def;
        }
        try {
            return o.get(key).getAsBoolean();
        } catch (Exception e) {
            return def;
        }
    }

    protected JsonArray arr(JsonObject o, String key) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) {
            return new JsonArray();
        }
        try {
            return o.get(key).getAsJsonArray();
        } catch (Exception e) {
            return new JsonArray();
        }
    }

    protected String param(HttpServletRequest req, String key) {
        String v = req.getParameter(key);
        return v == null ? null : v.trim();
    }

    /** 读取整数参数：优先 query string，非法/缺省返回默认值 */
    protected int intParam(HttpServletRequest req, String key, int def) {
        String v = param(req, key);
        if (v == null || v.isEmpty()) {
            return def;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** 读取请求 JSON body（读取失败返回空对象，参数默认走 JSON） */
    protected JsonObject body(HttpServletRequest req) {
        try {
            return JsonUtil.readBody(req);
        } catch (Exception e) {
            return new JsonObject();
        }
    }
}