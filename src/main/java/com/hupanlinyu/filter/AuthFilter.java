package com.hupanlinyu.filter;

import com.hupanlinyu.model.User;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.Ctx;
import com.hupanlinyu.util.JsonUtil;
import com.hupanlinyu.util.Result;
import java.io.IOException;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 统一鉴权过滤器（模拟/替代前端 guard.js 的服务端安全边界）：
 * 1) 白名单放行：登录注册、验证码、门户公开接口、静态资源；
 * 2) 未登录：页面 302 到登录页，接口返回 JSON 401；
 * 3) 页面按目录校验角色（/admin/、/worker/、/owner/）；
 * 4) v2 新增：把登录用户写入 Ctx（供 DAO 做数据范围/小区隔离）、CSRF 双提交校验、请求结束清理 Ctx。
 */
@WebFilter(urlPatterns = "/*", filterName = "authFilter")
public class AuthFilter implements Filter {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AuthFilter.class);

    /** 白名单：页面与静态资源前缀 */
    private static final String[] PUBLIC_PREFIX = {
            "/assets/", "/login.html", "/register.html", "/index.html",
            "/guide.html", "/403.html", "/404.html", "/favicon.ico"
    };

    /** 白名单：无需登录的接口 */
    private static final String[] PUBLIC_API = {
            "/api/auth/login", "/api/auth/register", "/api/auth/captcha", "/api/auth/logout",
            "/api/public/stats", "/api/public/notices", "/api/public/dict", "/api/public/templates",
            "/api/public/map"
    };

    /** CSRF 豁免（登录/注册/验证码/退出本身无副作用或用于建立会话） */
    private static final String[] CSRF_EXEMPT = {
            "/api/auth/login", "/api/auth/register", "/api/auth/captcha", "/api/auth/logout"
    };

    private static final String[][] PAGE_ROLES = {
            {"/admin/staff.html", Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_DISPATCHER},
            {"/admin/owners.html", Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_DISPATCHER},
            {"/admin/", Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_EQUIPMENT},
            {"/worker/", Constants.ROLE_WORKER, Constants.ROLE_EQUIPMENT},
            {"/owner/", Constants.ROLE_OWNER},
            {"/dispatcher/", Constants.ROLE_DISPATCHER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN},
            {"/security/", Constants.ROLE_SECURITY, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN},
            {"/gardener/", Constants.ROLE_GREENING, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN}
    };

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String ctx = req.getContextPath();
        String uri = req.getRequestURI().substring(ctx.length());

        boolean isPublic = matches(uri, PUBLIC_PREFIX) || matchesExact(uri, PUBLIC_API);
        if (isPublic) {
            chain.doFilter(request, response);
            return;
        }

        Object sessionUser = req.getSession().getAttribute("user");
        if (sessionUser == null) {
            if (uri.startsWith("/api/")) {
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().print(JsonUtil.gson().toJson(Result.err(401, "未登录或登录已过期")));
            } else {
                resp.sendRedirect(ctx + "/login.html");
            }
            return;
        }

        User user = (User) sessionUser;
        Object communityId = req.getSession().getAttribute("communityId");
        Ctx.set(user.id, user.role, user.name,
                communityId instanceof Integer ? (Integer) communityId : (user.communityId == null ? 1 : user.communityId));
        try {
            // 页面角色校验
            for (String[] rule : PAGE_ROLES) {
                if (uri.startsWith(rule[0])) {
                    boolean allowed = false;
                    for (int i = 1; i < rule.length; i++) {
                        if (rule[i].equals(user.role)) {
                            allowed = true;
                            break;
                        }
                    }
                    if (!allowed) {
                        resp.sendRedirect(ctx + "/403.html");
                        return;
                    }
                    break;
                }
            }
            // CSRF 校验（仅对状态变更类接口）
            String method = req.getMethod();
            boolean stateChanging = "POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
                    || "DELETE".equalsIgnoreCase(method);
            if (stateChanging && uri.startsWith("/api/") && !matchesExact(uri, CSRF_EXEMPT)) {
                Object token = req.getSession().getAttribute("csrfToken");
                String header = req.getHeader("X-CSRF-Token");
                if (token == null || header == null || !token.toString().equals(header)) {
                    resp.setContentType("application/json;charset=UTF-8");
                    resp.getWriter().print(JsonUtil.gson().toJson(Result.err(403, "请求校验失败，请刷新页面后重试")));
                    return;
                }
            }
            chain.doFilter(request, response);
        } finally {
            Ctx.clear();
        }
    }

    private boolean matches(String uri, String[] prefixes) {
        for (String p : prefixes) {
            if (uri.startsWith(p)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesExact(String uri, String[] paths) {
        for (String p : paths) {
            if (uri.equals(p)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void destroy() {
    }
}