package com.hupanlinyu.controller;

import com.hupanlinyu.service.PriorityService;
import com.hupanlinyu.util.BizException;
import com.google.gson.JsonObject;
import java.util.Arrays;
import java.util.List;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 优先级管理接口：/api/priority/{levels|update|create|delete|alerts|rules}
 * 角色：后勤/系统管理员。
 */
@WebServlet("/api/priority/*")
public class PriorityServlet extends BaseServlet {

    private final PriorityService service = new PriorityService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        requireRole(req, "logistics", "sysadmin");
        JsonObject body = body(req);
        switch (action) {
            case "levels":
                return toClientLevels(service.levels());
            case "update": {
                // 兼容前端 {key, patch:{...}} 传参
                JsonObject patch = body.has("patch") && body.get("patch").isJsonObject()
                        ? body.get("patch").getAsJsonObject() : body;
                return service.update(str(body, "key"), str(patch, "label"),
                        str(patch, "color", "#f56c6c"),
                        patch.has("responseHours") ? patch.get("responseHours").getAsDouble() : 4,
                        str(patch, "desc"), bool(patch, "enabled", true));
            }
            case "create":
                return service.create(str(body, "label"), str(body, "color"),
                        body.has("responseHours") ? body.get("responseHours").getAsDouble() : 4,
                        str(body, "desc"));
            case "delete":
                service.delete(str(body, "key"));
                return "等级已删除";
            case "alerts":
                return service.overdueAlerts();
            case "rules":
                return rules();
            default:
                throw new BizException(404, "接口不存在");
        }
    }

    /** 等级返回结构对齐前端契约（key/desc 字段名） */
    private List<java.util.Map<String, Object>> toClientLevels(List<com.hupanlinyu.model.UrgentLevel> levels) {
        List<java.util.Map<String, Object>> list = new java.util.ArrayList<>();
        for (com.hupanlinyu.model.UrgentLevel l : levels) {
            java.util.Map<String, Object> row = new java.util.LinkedHashMap<>();
            row.put("key", l.levelKey);
            row.put("label", l.label);
            row.put("color", l.color);
            row.put("responseHours", l.responseHours);
            row.put("desc", l.description);
            row.put("enabled", l.enabled != null && l.enabled == 1);
            list.add(row);
        }
        return list;
    }

    /** 调度规则说明（静态文案，与页面展示一致） */
    private List<Object> rules() {
        List<Object> list = new java.util.ArrayList<>();
        list.add(rule("紧急工单置顶", "列表按「优先级 + 创建时间」复合排序，紧急/特急工单分区置顶并标红展示。"));
        list.add(rule("优先派单", "新提交的突发事件工单进入派单池后自动置顶，后勤管理员优先指派当班维修人员。"));
        list.add(rule("超时升级", "超过响应时限未处理的紧急工单自动升级提醒（黄→红），并通知当班负责人。"));
        list.add(rule("应急联动", "水管爆裂、电梯困人、漏电等按当日排班通知当班维修人员，必要时全员加派。"));
        return list;
    }

    private java.util.Map<String, String> rule(String title, String desc) {
        java.util.Map<String, String> map = new java.util.LinkedHashMap<>();
        map.put("title", title);
        map.put("desc", desc);
        return map;
    }
}