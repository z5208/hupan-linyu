package com.hupanlinyu.service;

import com.hupanlinyu.dao.ArchiveDao;
import com.hupanlinyu.model.RepairArchive;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.JsonUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 维修留档业务：检索（楼栋/时间范围/工单号/关键字）+ 详情。
 */
public class ArchiveService {

    private final ArchiveDao dao = new ArchiveDao();

    public Map<String, Object> list(String building, String startDate, String endDate,
                                    String keyword, int page, int pageSize) {
        try {
            List<RepairArchive> archives = dao.list(building, startDate, endDate, keyword, page, pageSize);
            int total = dao.count(building, startDate, endDate, keyword);
            List<Map<String, Object>> list = new ArrayList<>();
            for (RepairArchive a : archives) {
                list.add(toMap(a));
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("list", list);
            result.put("total", total);
            return result;
        } catch (SQLException e) {
            throw new BizException(500, "留档查询失败");
        }
    }

    public Map<String, Object> detail(int id) {
        try {
            RepairArchive a = dao.findById(id);
            if (a == null) {
                throw new BizException(404, "留档不存在");
            }
            // 回填楼栋/房号/故障类型
            com.hupanlinyu.dao.OrderDao orderDao = new com.hupanlinyu.dao.OrderDao();
            com.hupanlinyu.model.RepairOrder order = orderDao.findById(a.orderId);
            if (order != null) {
                a.building = order.building;
                a.room = order.room;
                a.faultType = order.faultType;
            }
            return toMap(a);
        } catch (SQLException e) {
            throw new BizException(500, "留档查询失败");
        }
    }

    private Map<String, Object> toMap(RepairArchive a) throws SQLException {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", a.id);
        map.put("orderId", a.orderId);
        map.put("orderNo", a.orderNo);
        map.put("workerId", a.workerId);
        map.put("workerName", a.workerName);
        map.put("content", a.content);
        map.put("materials", parseArray(a.materials));
        map.put("repairTime", a.repairTime);
        map.put("photos", parseArray(a.photos));
        map.put("building", a.building);
        map.put("room", a.room);
        map.put("faultType", a.faultType);
        return map;
    }

    private List<Object> parseArray(String json) {
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            JsonElement el = JsonUtil.gson().fromJson(json, JsonElement.class);
            if (el.isJsonArray()) {
                JsonArray arr = el.getAsJsonArray();
                List<Object> list = new ArrayList<>();
                for (JsonElement item : arr) {
                    list.add(JsonUtil.gson().fromJson(item, Object.class));
                }
                return list;
            }
        } catch (Exception ignored) {
        }
        return new ArrayList<>();
    }
}