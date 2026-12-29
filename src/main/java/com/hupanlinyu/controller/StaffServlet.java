package com.hupanlinyu.controller;

import com.hupanlinyu.service.StaffService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;

/**
 * 工作人员档案接口：/api/staff/{list|detail|me|overview|certs/expiring|cert/save|cert/delete}
 * v5 新增：覆盖维修人员 / 保安 / 绿化养护员 / 设备管理员全部岗位。
 */
@WebServlet("/api/staff/*")
public class StaffServlet extends BaseServlet {

    private final StaffService service = new StaffService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        switch (action) {
            case "list":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_DISPATCHER);
                return service.list(str(body(req), "post", param(req, "post")), str(body(req), "keyword", param(req, "keyword")));
            case "detail": {
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_DISPATCHER,
                        Constants.ROLE_WORKER, Constants.ROLE_SECURITY, Constants.ROLE_GREENING, Constants.ROLE_EQUIPMENT);
                String type = str(body(req), "type", param(req, "type"));
                int id = intVal(body(req), "id", intParam(req, "id", 0));
                String role = user(req).role;
                if (Constants.ROLE_WORKER.equals(role) || Constants.ROLE_SECURITY.equals(role)
                        || Constants.ROLE_GREENING.equals(role) || Constants.ROLE_EQUIPMENT.equals(role)) {
                    Map<String, Object> mine = service.me();
                    @SuppressWarnings("unchecked")
                    Map<String, Object> mp = (Map<String, Object>) mine.get("profile");
                    int myId = ((Number) mp.get("id")).intValue();
                    if (myId != id || !String.valueOf(mp.get("post")).equals(type == null || type.isEmpty() ? role : type)) {
                        throw new BizException(403, "仅可查看本人档案");
                    }
                }
                return service.detail(type, id);
            }
            case "me":
                requireRole(req, Constants.ROLE_WORKER, Constants.ROLE_SECURITY, Constants.ROLE_GREENING, Constants.ROLE_EQUIPMENT);
                return service.me();
            case "overview":
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_DISPATCHER);
                return service.overview();
            case "certs/expiring": {
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN, Constants.ROLE_DISPATCHER);
                int days = intVal(body(req), "days", intParam(req, "days", 30));
                return service.expiringCerts(days);
            }
            case "cert/save": {
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                return service.saveCert(str(body(req), "type", "worker"), intVal(body(req), "staffId", 0),
                        str(body(req), "certName"), str(body(req), "certNo"), str(body(req), "issuer"),
                        str(body(req), "issueDate"), str(body(req), "expireDate"));
            }
            case "cert/delete": {
                requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
                service.deleteCert(intVal(body(req), "id", intParam(req, "id", 0)));
                return "证书已删除";
            }
            default:
                throw new BizException(404, "接口不存在");
        }
    }
}
