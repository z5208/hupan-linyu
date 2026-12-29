package com.hupanlinyu.controller;

import com.hupanlinyu.service.DashboardService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 看板统计接口：/api/dashboard/{summary|building|trend|statusDist|evalDist|workerRank|urgent|lowStock|duty|workerReport}
 * v2 新增 workerReport：维修人员绩效（完成量/平均工时/及时率/评分/回访）。
 */
@WebServlet("/api/dashboard/*")
public class DashboardServlet extends BaseServlet {

    private final DashboardService service = new DashboardService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
        String action = action(req);
        switch (action) {
            case "summary":
                return service.summary();
            case "building":
                return service.byBuilding();
            case "trend":
                return service.trend();
            case "statusDist":
                return service.statusDist();
            case "evalDist":
                return service.evalDist();
            case "workerRank":
                return service.workerRank();
            case "workerReport":
                return service.workerReport();
            case "urgent":
                return service.urgentPending();
            case "lowStock":
                return service.lowStock();
            case "platform":
                return service.platform();
            case "duty":
                return service.onDutyWorkers(param(req, "date"));
            default:
                throw new BizException(404, "接口不存在");
        }
    }
}