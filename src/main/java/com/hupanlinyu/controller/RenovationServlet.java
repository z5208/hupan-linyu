package com.hupanlinyu.controller;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hupanlinyu.service.RenovationService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 装修备案接口：/api/renovation/*（v9 小区综合治理）。
 *
 * <p>权限：</p>
 * <ul>
 *   <li>list / save：owner、logistics、sysadmin。owner 仅能查询本人、提交本人备案（由 Service 强制）；</li>
 *   <li>overview / review / finish / delete：仅 logistics、sysadmin。</li>
 * </ul>
 * <p>写操作（save/review/finish/delete）的 CSRF 校验由 AuthFilter 统一处理。</p>
 */
@WebServlet("/api/renovation/*")
public class RenovationServlet extends BaseServlet {

    private final RenovationService service = new RenovationService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "list":
                // 列表：owner 在 Service 层按当前登录账号的业主档案强制过滤，只返回本人申请
                requireRole(req, Constants.ROLE_OWNER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.list(param(req, "status"), param(req, "building"), param(req, "keyword"));

            case "overview":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.overview();

            case "save":
                // owner 传入的 ownerId 会被忽略（Service 强制取本人档案）；admin 必须传 ownerId
                requireRole(req, Constants.ROLE_OWNER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.save(nullableInt(body, "ownerId"), str(body, "company"), str(body, "content"),
                        str(body, "startDate"), str(body, "endDate"), str(body, "deposit"), str(body, "phone"));

            case "review":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.review(intVal(body, "id", 0), str(body, "action"), str(body, "note"));

            case "finish":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.finish(intVal(body, "id", 0), str(body, "note"));

            case "delete":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.delete(intVal(body, "id", 0));

            default:
                throw new BizException(404, "接口不存在");
        }
    }

    /** 兼容 JSON 数字 / 数字字符串 / 缺省；非法值按未传处理（由 Service 校验后返回 400）。 */
    private Integer nullableInt(JsonObject body, String key) {
        if (body == null || !body.has(key) || body.get(key).isJsonNull()) {
            return null;
        }
        try {
            JsonElement el = body.get(key);
            if (!el.isJsonPrimitive()) {
                return null;
            }
            return el.getAsInt();
        } catch (Exception e) {
            return null;
        }
    }
}
