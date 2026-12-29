package com.hupanlinyu.controller;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hupanlinyu.service.VoteService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import java.util.ArrayList;
import java.util.List;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 业主议事投票接口：/api/vote/*
 *
 * <ul>
 *   <li>GET  list     —— owner / logistics / sysadmin（owner 返回本人投票标记）</li>
 *   <li>GET  overview —— logistics / sysadmin</li>
 *   <li>POST cast     —— owner（每议题一人一票）</li>
 *   <li>POST save     —— logistics / sysadmin（发起议题 + 选项）</li>
 *   <li>POST close    —— logistics / sysadmin（结束投票）</li>
 *   <li>POST delete   —— logistics / sysadmin（级联删除议题/选项/票）</li>
 * </ul>
 * 未登录 401、越权 403 由 BaseServlet.requireRole 统一处理；写接口 CSRF 由 AuthFilter 统一校验。
 */
@WebServlet("/api/vote/*")
public class VoteServlet extends BaseServlet {

    private final VoteService service = new VoteService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "list":
                requireRole(req, Constants.ROLE_OWNER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.list();

            case "overview":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.overview();

            case "cast":
                requireRole(req, Constants.ROLE_OWNER);
                return service.cast(intVal(body, "voteId", 0), intVal(body, "optionId", 0));

            case "save":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.save(str(body, "title"), str(body, "description"),
                        str(body, "startDate"), str(body, "endDate"), optionLabels(body));

            case "close":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.close(intVal(body, "id", 0));

            case "delete":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.delete(intVal(body, "id", 0));

            default:
                throw new BizException(404, "接口不存在");
        }
    }

    /** options 按字符串数组读取（非字符串元素/空元素由 Service 过滤校验）。 */
    private List<String> optionLabels(JsonObject body) {
        List<String> labels = new ArrayList<>();
        for (JsonElement el : arr(body, "options")) {
            if (el != null && el.isJsonPrimitive()) {
                labels.add(el.getAsString());
            }
        }
        return labels;
    }
}
