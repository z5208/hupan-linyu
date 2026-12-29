package com.hupanlinyu.controller;

import com.hupanlinyu.model.Community;
import com.hupanlinyu.model.Owner;
import com.hupanlinyu.model.User;
import com.hupanlinyu.model.Worker;
import com.hupanlinyu.service.AuthService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 认证接口：/api/auth/{captcha|login|register|logout|current|switch-community|change-password}
 * v2：图形题验证码（数学题）、登录失败锁定、PBKDF2 密码、多小区上下文、CSRF 令牌下发。
 */
@WebServlet("/api/auth/*")
public class AuthServlet extends BaseServlet {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AuthServlet.class);

    private final AuthService service = new AuthService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "captcha":
                return captcha(req);
            case "login":
                return login(req, resp, body);
            case "register":
                return service.register(str(body, "username"), str(body, "password"),
                        str(body, "name"), str(body, "phone"), str(body, "building"), str(body, "room"));
            case "logout": {
                HttpSession session = req.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                Cookie cookie = new Cookie("HL_CSRF", "");
                cookie.setPath(contextPath(req));
                cookie.setMaxAge(0);
                resp.addCookie(cookie);
                return "已退出登录";
            }
            case "current":
                return current(req);
            case "switch-community": {
                User login = requireLogin(req);
                int communityId = intVal(body, "communityId", 1);
                service.switchCommunity(login, communityId);
                req.getSession().setAttribute("communityId", communityId);
                return "已切换到：" + communityName(communityId);
            }
            case "change-password": {
                User login = requireLogin(req);
                return service.changePassword(login, str(body, "oldPassword"), str(body, "newPassword"));
            }
            default:
                throw new BizException(404, "接口不存在");
        }
    }

    // ---------------- 验证码 ----------------

    /** 生成数学题验证码：答案存 Session，5 分钟有效 */
    private Map<String, Object> captcha(HttpServletRequest req) {
        int a = 1 + (int) (Math.random() * 9);
        int b = 1 + (int) (Math.random() * 9);
        HttpSession session = req.getSession(true);
        session.setAttribute("captchaAnswer", String.valueOf(a + b));
        session.setAttribute("captchaExpire", System.currentTimeMillis() + 5 * 60 * 1000L);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("question", a + " + " + b + " = ?");
        return result;
    }

    private void checkCaptcha(HttpServletRequest req, JsonObject body) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            throw new BizException(400, "请先获取验证码");
        }
        String expected = (String) session.getAttribute("captchaAnswer");
        Long expire = (Long) session.getAttribute("captchaExpire");
        String input = str(body, "captcha");
        if (expected == null || expire == null || System.currentTimeMillis() > expire) {
            throw new BizException(400, "验证码已过期，请刷新后重试");
        }
        if (input == null || !expected.equals(input.trim())) {
            throw new BizException(400, "验证码错误");
        }
        session.removeAttribute("captchaAnswer");
        session.removeAttribute("captchaExpire");
    }

    // ---------------- 登录 ----------------

    private Map<String, Object> login(HttpServletRequest req, HttpServletResponse resp, JsonObject body) {
        checkCaptcha(req, body);
        User user = service.login(str(body, "username"), str(body, "password"));
        HttpSession session = req.getSession(true);
        session.setAttribute("user", user);
        int communityId = user.communityId == null ? 1 : user.communityId;
        session.setAttribute("communityId", communityId);
        // CSRF 令牌（双提交 Cookie 方案）
        String csrf = UUID.randomUUID().toString().replace("-", "");
        session.setAttribute("csrfToken", csrf);
        Cookie cookie = new Cookie("HL_CSRF", csrf);
        cookie.setPath(contextPath(req));
        cookie.setHttpOnly(false);
        cookie.setMaxAge(-1);
        try {
            cookie.setAttribute("SameSite", "Lax");
        } catch (Exception ignored) {
            // 旧容器不支持时忽略
        }
        resp.addCookie(cookie);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("user", user);
        result.put("home", homeOf(user.role));
        result.put("communityId", communityId);
        result.put("communities", communitiesOf(user));
        result.put("csrfToken", csrf);
        return result;
    }

    private Map<String, Object> current(HttpServletRequest req) {
        User login = requireLogin(req);
        User fresh = service.current(login);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("user", fresh);
        if (Constants.ROLE_OWNER.equals(fresh.role)) {
            Owner owner = service.ownerProfile(fresh.id);
            if (owner != null) {
                result.put("owner", owner);
            }
        }
        if (Constants.ROLE_WORKER.equals(fresh.role)) {
            Worker worker = service.workerProfile(fresh.id);
            if (worker != null) {
                result.put("worker", worker);
            }
        }
        HttpSession session = req.getSession(false);
        Object communityId = session == null ? null : session.getAttribute("communityId");
        result.put("communityId", communityId == null ? fresh.communityId : communityId);
        result.put("communities", communitiesOf(fresh));
        result.put("csrfToken", session == null ? null : session.getAttribute("csrfToken"));
        return result;
    }

    private List<Community> communitiesOf(User user) {
        return service.communities(user);
    }

    private String communityName(int id) {
        try {
            for (Community c : new com.hupanlinyu.dao.CommunityDao().listEnabled()) {
                if (c.id == id) {
                    return c.name;
                }
            }
            return String.valueOf(id);
        } catch (Exception e) {
            return String.valueOf(id);
        }
    }

    private User requireLogin(HttpServletRequest req) {
        User u = user(req);
        if (u == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        return u;
    }

    private String contextPath(HttpServletRequest req) {
        String ctx = req.getContextPath();
        return ctx == null || ctx.isEmpty() ? "/" : ctx;
    }

    /** 角色落地页映射（与前端 guard.js 保持一致） */
    private String homeOf(String role) {
        if (Constants.ROLE_SYSADMIN.equals(role)) {
            return "admin/users.html";
        }
        if (Constants.ROLE_LOGISTICS.equals(role)) {
            return "admin/orders.html";
        }
        if (Constants.ROLE_WORKER.equals(role)) {
            return "worker/tasks.html";
        }
        if (Constants.ROLE_DISPATCHER.equals(role)) {
            return "dispatcher/workbench.html";
        }
        if (Constants.ROLE_SECURITY.equals(role)) {
            return "security/workbench.html";
        }
        if (Constants.ROLE_GREENING.equals(role)) {
            return "gardener/tasks.html";
        }
        if (Constants.ROLE_EQUIPMENT.equals(role)) {
            return "admin/equipment.html";
        }
        return "owner/my-repairs.html";
    }
}