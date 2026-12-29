package com.hupanlinyu.controller;

import com.hupanlinyu.dao.DashboardDao;
import com.hupanlinyu.dao.NoticeDao;
import com.hupanlinyu.dao.ScheduleDao;
import com.hupanlinyu.dao.WorkerDao;
import com.hupanlinyu.model.DictItem;
import com.hupanlinyu.model.Worker;
import java.util.ArrayList;
import com.hupanlinyu.model.Notice;
import com.hupanlinyu.service.DictService;
import com.hupanlinyu.util.BizException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 门户公开接口：/api/public/{stats|notices|dict|templates}
 * 仅输出非敏感的聚合统计、公告、字典与报修模板，供游客首页与业主报修页使用。
 */
@WebServlet("/api/public/*")
public class PublicServlet extends BaseServlet {

    private final DashboardDao dashboardDao = new DashboardDao();
    private final NoticeDao noticeDao = new NoticeDao();
    private final ScheduleDao scheduleDao = new ScheduleDao();
    private final DictService dictService = new DictService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = action(req);
        switch (action) {
            case "stats":
                return stats();
            case "notices":
                return notices();
            case "dict":
                return dictService.all();
            case "templates":
                return dictService.templates(param(req, "faultType"));
            case "map":
                return siteMap();
            default:
                throw new BizException(404, "接口不存在");
        }
    }

    private Map<String, Object> stats() {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            int total = dashboardDao.countOrders(true, null);
            int done = dashboardDao.countOrders(true, 2);
            int onTime = dashboardDao.countOnTimeDone();
            map.put("totalOrders", total);
            map.put("pending", dashboardDao.countOrders(true, 0));
            map.put("pendingUrgent", dashboardDao.countPendingUrgent());
            map.put("onTimeRate", done == 0 ? 100 : Math.round(onTime * 100.0 / done));
            map.put("lowStockCount", dashboardDao.countLowStock());
            map.put("todayDuty", scheduleDao.countToday(LocalDate.now().toString()));
            return map;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new BizException(500, "门户统计查询失败");
        }
    }

    /**
     * 小区平面图数据：35 栋楼 + 各栋累计报修/待处理数 + 责任维修人员（公开非敏感字段）。
     */
    private Map<String, Object> siteMap() {
        try {
            Map<String, Map<String, Object>> statByB = new LinkedHashMap<>();
            for (Map<String, Object> row : dashboardDao.buildingOrderStats()) {
                statByB.put(String.valueOf(row.get("building")), row);
            }
            List<Worker> workers = new WorkerDao().list();
            Map<Integer, Worker> workerById = new LinkedHashMap<>();
            for (Worker w : workers) {
                workerById.put(w.id, w);
            }
            Map<String, Integer> ownerByB = new LinkedHashMap<>();
            Object itemsObj = dictService.all().get("items");
            if (itemsObj instanceof List) {
                for (Object o : (List<?>) itemsObj) {
                    if (o instanceof DictItem) {
                        DictItem d = (DictItem) o;
                        if ("building_worker".equals(d.dictType)) {
                            try {
                                ownerByB.put(d.dictKey, Integer.parseInt(d.dictValue));
                            } catch (Exception ignored) { }
                        }
                    }
                }
            }
            List<Map<String, Object>> list = new ArrayList<>();
            int totalOrders = 0;
            for (int i = 1; i <= 35; i++) {
                String id = "B" + i;
                Map<String, Object> row = statByB.get(id);
                Worker w = workerById.get(ownerByB.get(id));
                Map<String, Object> b = new LinkedHashMap<>();
                b.put("id", id);
                b.put("orderCount", row == null ? 0 : row.get("orderCount"));
                b.put("pending", row == null ? 0 : row.get("pending"));
                b.put("workerName", w == null ? "" : w.name);
                b.put("workerTrade", w == null ? "" : w.trade);
                totalOrders += row == null ? 0 : ((Number) row.get("orderCount")).intValue();
                list.add(b);
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("buildings", list);
            result.put("total", list.size());
            result.put("totalOrders", totalOrders);
            return result;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new BizException(500, "小区平面图数据查询失败");
        }
    }

    private List<Notice> notices() {
        try {
            return noticeDao.list(20);
        } catch (SQLException e) {
            e.printStackTrace();
            throw new BizException(500, "公告查询失败");
        }
    }
}