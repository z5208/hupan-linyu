package com.hupanlinyu.service;

import com.hupanlinyu.dao.DashboardDao;
import com.hupanlinyu.dao.EvaluationDao;
import com.hupanlinyu.dao.OrderDao;
import com.hupanlinyu.dao.PriorityDao;
import com.hupanlinyu.dao.ScheduleDao;
import com.hupanlinyu.dao.WarehouseDao;
import com.hupanlinyu.model.WarehouseItem;
import com.hupanlinyu.util.BizException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 看板统计业务：汇总卡片 + 图表数据 + 维修人员绩效（v2）。
 */
public class DashboardService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DashboardService.class);

    private final DashboardDao dao = new DashboardDao();
    private final EvaluationDao evaluationDao = new EvaluationDao();
    private final ScheduleDao scheduleDao = new ScheduleDao();
    private final WarehouseDao warehouseDao = new WarehouseDao();

    public Map<String, Object> summary() {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("totalOrders", dao.countOrders(true, null));
            map.put("pending", dao.countOrders(true, 0));
            map.put("processing", dao.countOrders(true, 1));
            int done = dao.countOrders(true, 2);
            map.put("done", done);
            int onTime = dao.countOnTimeDone();
            map.put("onTimeRate", done == 0 ? 100 : Math.round(onTime * 100.0 / done));
            map.put("totalArchives", dao.countArchives());
            map.put("pendingUrgent", dao.countPendingUrgent());
            map.put("lowStockCount", dao.countLowStock());
            map.put("cancelled", dao.countOrders(true, 3));
            map.put("todayDuty", scheduleDao.countToday(LocalDate.now().toString()));
            return map;
        } catch (SQLException e) {
            log.error("看板汇总失败", e);
            throw new BizException(500, "看板汇总失败");
        }
    }

    /** 平台运行态势（v5）：设备/巡检/消防/电梯/保安/车辆/绿化/证书 指标聚合 */
    public Map<String, Object> platform() {
        try {
            com.hupanlinyu.dao.PlatformStatsDao ps = new com.hupanlinyu.dao.PlatformStatsDao();
            return ps.metrics();
        } catch (SQLException e) {
            log.error("平台运行态势统计失败", e);
            throw new BizException(500, "平台运行态势统计失败");
        }
    }

    public Map<String, Integer> byBuilding() {
        try {
            return new OrderDao().statsByBuilding();
        } catch (SQLException e) {
            log.error("楼栋统计失败", e);
            throw new BizException(500, "楼栋统计失败");
        }
    }

    /** 近 7 天工单提交趋势（补零） */
    public Map<String, Object> trend() {
        try {
            Map<String, Integer> byDay = new OrderDao().trendByDay();
            List<String> days = new ArrayList<>();
            List<Integer> counts = new ArrayList<>();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("M/d");
            for (int i = 6; i >= 0; i--) {
                LocalDate d = LocalDate.now().minusDays(i);
                days.add(d.format(fmt));
                counts.add(byDay.getOrDefault(d.toString(), 0));
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("days", days);
            result.put("counts", counts);
            return result;
        } catch (SQLException e) {
            log.error("趋势统计失败", e);
            throw new BizException(500, "趋势统计失败");
        }
    }

    public List<Map<String, Object>> statusDist() {
        try {
            Map<Integer, Integer> dist = dao.orderCountByStatus();
            List<Map<String, Object>> list = new ArrayList<>();
            list.add(row("待处理", dist.getOrDefault(0, 0)));
            list.add(row("处理中", dist.getOrDefault(1, 0)));
            list.add(row("已完成", dist.getOrDefault(2, 0)));
            list.add(row("已取消", dist.getOrDefault(3, 0)));
            return list;
        } catch (SQLException e) {
            log.error("状态分布统计失败", e);
            throw new BizException(500, "状态分布统计失败");
        }
    }

    public List<Map<String, Object>> evalDist() {
        try {
            Map<Integer, Integer> dist = evaluationDao.scoreDist();
            List<Map<String, Object>> list = new ArrayList<>();
            for (int i = 1; i <= 5; i++) {
                list.add(row(i + " 星", dist.getOrDefault(i, 0)));
            }
            return list;
        } catch (SQLException e) {
            log.error("评价分布统计失败", e);
            throw new BizException(500, "评价分布统计失败");
        }
    }

    public List<Map<String, Object>> workerRank() {
        try {
            return new OrderDao().workerRank();
        } catch (SQLException e) {
            log.error("人员排行失败", e);
            throw new BizException(500, "人员排行失败");
        }
    }

    /** 维修人员绩效报表（v2）：完成量/平均工时/及时率/平均评分/回访数 */
    public List<Map<String, Object>> workerReport() {
        try {
            return dao.workerReport();
        } catch (SQLException e) {
            log.error("人员绩效统计失败", e);
            throw new BizException(500, "人员绩效统计失败");
        }
    }

    public List<Map<String, Object>> urgentPending() {
        try {
            List<com.hupanlinyu.model.RepairOrder> orders = new PriorityDao().pendingUrgent();
            List<Map<String, Object>> list = new ArrayList<>();
            for (com.hupanlinyu.model.RepairOrder o : orders) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", o.id);
                row.put("orderNo", o.orderNo);
                row.put("priority", o.priority);
                row.put("ownerName", o.ownerName);
                row.put("room", o.room);
                row.put("faultType", o.faultType);
                row.put("createdAt", o.createdAt);
                list.add(row);
            }
            return list;
        } catch (SQLException e) {
            log.error("紧急工单查询失败", e);
            throw new BizException(500, "紧急工单查询失败");
        }
    }

    public List<WarehouseItem> lowStock() {
        try {
            return warehouseDao.lowStockTop();
        } catch (SQLException e) {
            log.error("库存预警查询失败", e);
            throw new BizException(500, "库存预警查询失败");
        }
    }

    public List<String> onDutyWorkers(String date) {
        try {
            List<com.hupanlinyu.model.Schedule> list = scheduleDao.dutyByDate(
                    date == null || date.isEmpty() ? LocalDate.now().toString() : date);
            List<String> names = new ArrayList<>();
            for (com.hupanlinyu.model.Schedule s : list) {
                if (!names.contains(s.workerName)) {
                    names.add(s.workerName);
                }
            }
            return names;
        } catch (SQLException e) {
            log.error("当班查询失败", e);
            throw new BizException(500, "当班查询失败");
        }
    }

    private Map<String, Object> row(String name, int value) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("name", name);
        row.put("value", value);
        return row;
    }
}