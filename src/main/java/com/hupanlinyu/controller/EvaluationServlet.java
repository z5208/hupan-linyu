package com.hupanlinyu.controller;

import com.hupanlinyu.model.User;
import com.hupanlinyu.service.EvaluationService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.CsvUtil;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 业主评价接口：/api/evaluation/{submit|list|stats|followup|followupAdd|followups|appeal|appealList|appealHandle|export}
 * v2：评价申诉、回访整改记录（多次闭环）、CSV 导出、低分通知后勤。
 */
@WebServlet("/api/evaluation/*")
public class EvaluationServlet extends BaseServlet {

    private final EvaluationService service = new EvaluationService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "submit": {
                requireRole(req, Constants.ROLE_OWNER);
                User u = user(req);
                return service.submit(intVal(body, "orderId", 0), u.name,
                        intVal(body, "score", 0), str(body, "content"));
            }
            case "list":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.list(parseMinScore(req, body), param(req, "keyword"),
                        intParam(req, "page", 1), intParam(req, "pageSize", 200));
            case "stats":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.stats();
            case "followup":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.handleFollowUp(intVal(body, "id", 0), str(body, "note"));
            case "followupAdd":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.addFollowUp(intVal(body, "evaluationId", 0),
                        str(body, "result"), str(body, "note"));
            case "followups":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.followUps(intVal(body, "evaluationId", intParam(req, "evaluationId", 0)));
            case "appeal":
                requireRole(req, Constants.ROLE_WORKER, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.appeal(intVal(body, "evaluationId", 0), str(body, "reason"));
            case "appealList":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.appealList(intVal(body, "status", intParam(req, "status", -1)),
                        intParam(req, "page", 1), intParam(req, "pageSize", 50));
            case "appealHandle":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.handleAppeal(intVal(body, "id", 0), intVal(body, "status", 1), str(body, "reply"));
            case "export":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                exportCsv(resp, service.listForExport(parseMinScore(req, body), param(req, "keyword")));
                return null;
            default:
                throw new BizException(404, "接口不存在");
        }
    }

    private void exportCsv(HttpServletResponse resp, List<Map<String, Object>> rows) throws IOException {
        List<String> headers = Arrays.asList("工单号", "业主", "楼栋", "房号", "评分", "评价内容", "时间", "是否待回访");
        List<Object[]> data = new ArrayList<>();
        for (Map<String, Object> e : rows) {
            data.add(new Object[]{
                    e.get("orderNo"), e.get("ownerName"), e.get("building"), e.get("room"),
                    e.get("score"), e.get("content"), e.get("time"),
                    Boolean.TRUE.equals(e.get("followUp")) ? "是" : "否"
            });
        }
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=" + CsvUtil.fileName("evaluations", "csv"));
        PrintWriter out = resp.getWriter();
        out.print(CsvUtil.build(headers, data));
        out.flush();
    }

    private Integer parseMinScore(HttpServletRequest req, JsonObject body) {
        String s = param(req, "minScore");
        if (s == null || s.isEmpty()) {
            return body.has("minScore") && !body.get("minScore").isJsonNull()
                    ? body.get("minScore").getAsInt() : null;
        }
        return Integer.parseInt(s);
    }

}