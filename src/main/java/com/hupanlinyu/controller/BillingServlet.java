package com.hupanlinyu.controller;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hupanlinyu.service.BillingService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import java.util.ArrayList;
import java.util.List;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 物业收费接口：/api/billing/*
 *
 * 权限矩阵（同时受 AuthFilter 登录与 CSRF 校验保护）：
 * - GET  overview / owners           → logistics, sysadmin
 * - GET  list                        → logistics, sysadmin（全量）；owner（强制仅本人）；其它角色 403
 * - GET  standards                   → logistics, sysadmin, owner
 * - POST save / generate / remind    → logistics, sysadmin
 * - POST pay                         → logistics, sysadmin（任意账单）；owner（仅本人账单，Service 校验）；其它 403
 */
@WebServlet("/api/billing/*")
public class BillingServlet extends BaseServlet {

    private final BillingService service = new BillingService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "overview":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.overview();

            case "list":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_OWNER);
                return service.list(param(req, "status"), param(req, "feeType"), param(req, "period"),
                        param(req, "building"), param(req, "keyword"),
                        intParam(req, "page", 1), intParam(req, "pageSize", 10));

            case "standards":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_OWNER);
                return service.standards();

            case "owners":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.owners();

            case "save":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.save(intVal(body, "ownerId", 0), str(body, "feeType"), str(body, "period"),
                        str(body, "amount"), str(body, "dueDate"), str(body, "remark"));

            case "generate":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.generate(str(body, "period"), str(body, "feeType"));

            case "pay":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_OWNER);
                return service.pay(intVal(body, "id", 0), str(body, "method"));

            case "remind":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.remind(remindIds(body));

            default:
                throw new BizException(404, "接口不存在");
        }
    }

    /**
     * 解析催缴目标 ids：未传/非数组 → null（Service 按“全部待缴”处理）；空数组同样按未传处理。
     * 非数字、非正数项忽略；不做越权判断，DAO 在查询时按当前小区范围收窄。
     */
    private List<Integer> remindIds(JsonObject body) {
        if (body == null || !body.has("ids") || body.get("ids").isJsonNull()) {
            return null;
        }
        JsonElement element = body.get("ids");
        if (!element.isJsonArray()) {
            return null;
        }
        List<Integer> ids = new ArrayList<>();
        for (JsonElement item : element.getAsJsonArray()) {
            if (item == null || item.isJsonNull() || !item.isJsonPrimitive()) {
                continue;
            }
            try {
                int id = item.getAsInt();
                if (id > 0) {
                    ids.add(id);
                }
            } catch (Exception ignored) {
                // 非法项忽略，不让整批催缴失败
            }
        }
        return ids;
    }
}
