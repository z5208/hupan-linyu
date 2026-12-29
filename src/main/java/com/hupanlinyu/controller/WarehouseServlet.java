package com.hupanlinyu.controller;

import com.hupanlinyu.service.WarehouseService;
import com.hupanlinyu.util.BizException;
import com.google.gson.JsonObject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 仓库与库存接口：/api/warehouse/{items|save|warnings|flows|stockIn|stockOut|stockCheck}
 * 角色：后勤管理员/系统管理员。
 */
@WebServlet("/api/warehouse/*")
public class WarehouseServlet extends BaseServlet {

    private final WarehouseService service = new WarehouseService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        requireRole(req, "logistics", "sysadmin");
        JsonObject body = body(req);
        switch (action) {
            case "items": {
                String only = req.getParameter("onlyWarning");
                return service.listItems(param(req, "category"), param(req, "keyword"),
                        "1".equals(only) || "true".equalsIgnoreCase(String.valueOf(only)));
            }
            case "save": {
                int id = intVal(body, "id", 0);
                if (id > 0) {
                    service.updateItem(id, str(body, "name"), str(body, "category"),
                            str(body, "spec"), str(body, "unit"),
                            intVal(body, "stock", 0), intVal(body, "threshold", 5),
                            body.has("price") ? body.get("price").getAsDouble() : 0);
                    return "物资已更新";
                }
                return service.createItem(str(body, "name"), str(body, "category"),
                        str(body, "spec"), str(body, "unit"),
                        intVal(body, "stock", 0), intVal(body, "threshold", 5),
                        body.has("price") ? body.get("price").getAsDouble() : 0);
            }
            case "warnings":
                return service.warnings();
            case "categories": {
                // 物资类别去重（物资档案页筛选下拉）
                java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
                for (com.hupanlinyu.model.WarehouseItem it : service.listItems(null, null, false)) {
                    if (it.category != null && !it.category.isEmpty()) {
                        set.add(it.category);
                    }
                }
                return new java.util.ArrayList<>(set);
            }
            case "flows":
                return service.flows(param(req, "type"), param(req, "keyword"),
                        intParam(req, "page", 1), intParam(req, "pageSize", 100));
            case "stockIn":
                return service.stockIn(intVal(body, "itemId", 0), intVal(body, "qty", 0),
                        str(body, "operatorName", user(req).name), str(body, "note"));
            case "stockOut":
                return service.stockOut(intVal(body, "itemId", 0), intVal(body, "qty", 0),
                        str(body, "operatorName", user(req).name), str(body, "relatedOrderNo"), str(body, "note"));
            case "stockCheck":
                return service.stockCheck(intVal(body, "itemId", 0), intVal(body, "actualStock", -1),
                        str(body, "operatorName", user(req).name), str(body, "note"));
            default:
                throw new BizException(404, "接口不存在");
        }
    }

}