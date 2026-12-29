package com.hupanlinyu.controller;

import com.hupanlinyu.model.DictItem;
import com.hupanlinyu.service.DictService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.google.gson.JsonObject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 字典接口：/api/dict/{all|save|delete}
 * all 任意登录用户可读（页面渲染下拉用），save/delete 仅系统管理员。
 */
@WebServlet("/api/dict/*")
public class DictServlet extends BaseServlet {

    private final DictService service = new DictService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        JsonObject body = body(req);
        switch (action) {
            case "all":
                requireRole(req, Constants.ROLE_SYSADMIN, Constants.ROLE_LOGISTICS,
                        Constants.ROLE_WORKER, Constants.ROLE_OWNER);
                return service.all();
            case "save": {
                requireRole(req, Constants.ROLE_SYSADMIN);
                DictItem item = new DictItem();
                item.id = intVal(body, "id", 0);
                item.dictType = str(body, "dictType");
                item.dictKey = str(body, "dictKey");
                item.dictValue = str(body, "dictValue");
                item.sortNo = intVal(body, "sortNo", 0);
                item.enabled = bool(body, "enabled", true) ? 1 : 0;
                return service.save(item);
            }
            case "delete": {
                requireRole(req, Constants.ROLE_SYSADMIN);
                service.delete(intVal(body, "id", 0));
                return "字典项已删除";
            }
            default:
                throw new BizException(404, "接口不存在");
        }
    }
}