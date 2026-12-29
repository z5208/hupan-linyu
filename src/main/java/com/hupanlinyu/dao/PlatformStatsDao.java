package com.hupanlinyu.dao;

import com.hupanlinyu.util.Ctx;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 平台运行态势统计（v5）：设备 / 巡检 / 消防 / 电梯 / 维保 / 保安 / 车辆 / 绿化 / 证书。
 * 所有指标按当前小区范围聚合。
 */
public class PlatformStatsDao extends BaseDao {

    private String comm(String alias) {
        return Ctx.allCommunity() ? "" : " AND " + alias + "community_id = ?";
    }

    private Object[] args(Object... base) {
        List<Object> list = new ArrayList<>(Arrays.asList(base));
        if (!Ctx.allCommunity()) {
            list.add(Ctx.communityId());
        }
        return list.toArray();
    }

    private int count(String sql) throws SQLException {
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            params.add(Ctx.communityId());
        }
        // sql 末尾需含 1=1 + comm("") 占位（下面统一追加）
        return queryCount(sql + comm(""), params);
    }

    private int countWhere(String sql) throws SQLException {
        StringBuilder sb = new StringBuilder(sql);
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sb.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        return queryCount(sb.toString(), params);
    }

    public Map<String, Object> metrics() throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();

        // ---------- 设备与维保 ----------
        int eqTotal = countWhere("SELECT COUNT(*) FROM equipment WHERE 1=1");
        int eqGood = countWhere("SELECT COUNT(*) FROM equipment WHERE status = 0");
        m.put("equipmentTotal", eqTotal);
        m.put("equipmentGood", eqGood);
        m.put("equipmentGoodRate", eqTotal == 0 ? 100 : Math.round(eqGood * 100.0 / eqTotal));
        m.put("equipmentRepairing", countWhere("SELECT COUNT(*) FROM equipment WHERE status = 1"));
        m.put("equipmentStopped", countWhere("SELECT COUNT(*) FROM equipment WHERE status = 2"));
        m.put("maintenanceOpen", countWhere("SELECT COUNT(*) FROM maintenance_order WHERE status <> 2"));
        m.put("maintenanceDoneMonth", countWhere("SELECT COUNT(*) FROM maintenance_order WHERE status = 2 AND finished_at >= DATE_FORMAT(CURDATE(), '%Y-%m-01')"));

        // ---------- 巡检 ----------
        int planTotal = countWhere("SELECT COUNT(*) FROM inspection_plan WHERE enabled = 1");
        int planOverdue = countWhere("SELECT COUNT(*) FROM inspection_plan WHERE enabled = 1 AND next_date < CURDATE()");
        int planToday = countWhere("SELECT COUNT(*) FROM inspection_plan WHERE enabled = 1 AND next_date = CURDATE()");
        int inspPlansMonth = countWhere("SELECT COUNT(DISTINCT plan_id) FROM inspection_record WHERE check_time >= DATE_FORMAT(CURDATE(), '%Y-%m-01')");
        int inspRecordsMonth = countWhere("SELECT COUNT(*) FROM inspection_record WHERE check_time >= DATE_FORMAT(CURDATE(), '%Y-%m-01')");
        int inspAbnormalMonth = countWhere("SELECT COUNT(*) FROM inspection_record WHERE check_time >= DATE_FORMAT(CURDATE(), '%Y-%m-01') AND result = '异常'");
        m.put("planTotal", planTotal);
        m.put("planOverdue", planOverdue);
        m.put("planToday", planToday);
        m.put("inspectionRecordsMonth", inspRecordsMonth);
        m.put("inspectionAbnormalMonth", inspAbnormalMonth);
        m.put("inspectionRate", planTotal == 0 ? 100 : Math.min(100, Math.round(inspPlansMonth * 100.0 / planTotal)));

        // ---------- 消防 ----------
        int fireTotal = countWhere("SELECT COUNT(*) FROM fire_facility WHERE 1=1");
        int fireExpired = countWhere("SELECT COUNT(*) FROM fire_facility WHERE expire_date IS NOT NULL AND expire_date < CURDATE()");
        int fireExpiring = countWhere("SELECT COUNT(*) FROM fire_facility WHERE expire_date IS NOT NULL AND expire_date >= CURDATE() AND expire_date <= DATE_ADD(CURDATE(), INTERVAL 30 DAY)");
        m.put("fireTotal", fireTotal);
        m.put("fireExpired", fireExpired);
        m.put("fireExpiring", fireExpiring);
        m.put("fireOkRate", fireTotal == 0 ? 100 : Math.round((fireTotal - fireExpired) * 100.0 / fireTotal));

        // ---------- 电梯 ----------
        int elevatorTotal = countWhere("SELECT COUNT(*) FROM elevator_check WHERE 1=1");
        int elevatorOverdue = countWhere("SELECT COUNT(*) FROM elevator_check WHERE next_check_date IS NOT NULL AND next_check_date < CURDATE()");
        int elevatorDue = countWhere("SELECT COUNT(*) FROM elevator_check WHERE next_check_date IS NOT NULL AND next_check_date <= DATE_ADD(CURDATE(), INTERVAL 30 DAY)");
        m.put("elevatorTotal", elevatorTotal);
        m.put("elevatorOverdue", elevatorOverdue);
        m.put("elevatorDue", elevatorDue);

        // ---------- 保安 ----------
        m.put("visitorToday", countWhere("SELECT COUNT(*) FROM visitor WHERE DATE(visit_time) = CURDATE()"));
        m.put("visitorsIn", countWhere("SELECT COUNT(*) FROM visitor WHERE status = '在访'"));
        m.put("eventsOpen", countWhere("SELECT COUNT(*) FROM security_event WHERE status <> 2"));
        m.put("eventsUrgentOpen", countWhere("SELECT COUNT(*) FROM security_event WHERE status <> 2 AND level = '紧急'"));
        m.put("patrolToday", countWhere("SELECT COUNT(*) FROM patrol_record WHERE DATE(patrol_time) = CURDATE()"));
        m.put("patrolAbnormalToday", countWhere("SELECT COUNT(*) FROM patrol_record WHERE DATE(patrol_time) = CURDATE() AND status = '异常'"));
        int pointsTotal = countWhere("SELECT COUNT(*) FROM patrol_point WHERE enabled = 1");
        m.put("patrolPoints", pointsTotal);
        m.put("patrolRate", pointsTotal == 0 ? 100 : Math.min(100, Math.round(countWhere("SELECT COUNT(DISTINCT point_id) FROM patrol_record WHERE DATE(patrol_time) = CURDATE()") * 100.0 / pointsTotal)));

        // ---------- 车辆 ----------
        m.put("vehicleTotal", countWhere("SELECT COUNT(*) FROM vehicle WHERE 1=1"));
        m.put("vehicleExpiring", countWhere("SELECT COUNT(*) FROM vehicle WHERE valid_until IS NOT NULL AND valid_until >= CURDATE() AND valid_until <= DATE_ADD(CURDATE(), INTERVAL 30 DAY)"));
        m.put("vehicleExpired", countWhere("SELECT COUNT(*) FROM vehicle WHERE valid_until IS NOT NULL AND valid_until < CURDATE()"));
        m.put("vehicleBlacklist", countWhere("SELECT COUNT(*) FROM vehicle WHERE status = '黑名单'"));
        m.put("accessToday", countWhere("SELECT COUNT(*) FROM vehicle_access_log WHERE DATE(access_time) = CURDATE()"));
        List<Object> feeParams = new ArrayList<>();
        if (!Ctx.allCommunity()) feeParams.add(Ctx.communityId());
        Object feeObj = queryOne("SELECT COALESCE(SUM(fee),0) FROM vehicle_access_log WHERE DATE(access_time) = CURDATE()" + comm(""), feeParams, rs -> rs.getDouble(1));
        m.put("feeToday", feeObj == null ? 0 : feeObj);

        // ---------- 绿化 ----------
        int greenArea = countWhere("SELECT COUNT(*) FROM greening_area WHERE 1=1");
        List<Object> sqmParams = new ArrayList<>();
        if (!Ctx.allCommunity()) sqmParams.add(Ctx.communityId());
        Object sqmObj = queryOne("SELECT COALESCE(SUM(area_sqm),0) FROM greening_area WHERE 1=1" + comm(""), sqmParams, rs -> rs.getDouble(1));
        m.put("greeningAreas", greenArea);
        m.put("greeningAreaSqm", sqmObj == null ? 0 : sqmObj);
        int taskTotal = countWhere("SELECT COUNT(*) FROM greening_task WHERE 1=1");
        int taskDone = countWhere("SELECT COUNT(*) FROM greening_task WHERE status = 2");
        m.put("greeningTasks", taskTotal);
        m.put("greeningTasksDone", taskDone);
        m.put("greeningRate", taskTotal == 0 ? 100 : Math.round(taskDone * 100.0 / taskTotal));
        m.put("greeningPending", countWhere("SELECT COUNT(*) FROM greening_task WHERE status <> 2"));

        // ---------- 人员 / 证书 ----------
        m.put("staffTotal", countWhere("SELECT COUNT(*) FROM worker WHERE 1=1") + countWhere("SELECT COUNT(*) FROM staff WHERE 1=1"));
        m.put("workersTotal", countWhere("SELECT COUNT(*) FROM worker WHERE 1=1"));
        m.put("certTotal", countWhere("SELECT COUNT(*) FROM staff_certificate WHERE 1=1"));
        m.put("certExpiring", countWhere("SELECT COUNT(*) FROM staff_certificate WHERE expire_date IS NOT NULL AND expire_date >= CURDATE() AND expire_date <= DATE_ADD(CURDATE(), INTERVAL 30 DAY)"));
        m.put("certExpired", countWhere("SELECT COUNT(*) FROM staff_certificate WHERE expire_date IS NOT NULL AND expire_date < CURDATE()"));

        // ---------- 业主 / 楼栋 ----------
        m.put("ownerTotal", countWhere("SELECT COUNT(*) FROM owner WHERE status = 1"));
        m.put("buildingTotal", queryCount("SELECT COUNT(*) FROM sys_dict WHERE dict_type = 'building' AND enabled = 1", new ArrayList<>()));
        return m;
    }
}
