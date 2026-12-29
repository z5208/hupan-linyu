package com.hupanlinyu.service;

import com.hupanlinyu.dao.CommunityDao;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Ctx;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 小区总览 / 楼栋档案业务（v9「小区综合治理」A 模块）。
 *
 * <p>只读聚合：所有数据按 Ctx 的当前小区隔离；系统管理员（全部小区）时汇总所有小区。
 * 比率类字段统一为 0-100 的整数（四舍五入）；满意度保留 1 位小数；金额保留 2 位小数。
 * 分母为 0 时：及时率 / 完好率 / 巡检完成率 / 消防正常率沿用平台看板口径返回 100；
 * 收费率与投票参与率返回 0（避免把「没有账单 / 没有业主」显示成 100%）。</p>
 */
public class CommunityService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CommunityService.class);

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String[] ZONE_ORDER = {"A区", "B区", "C区"};

    private final CommunityDao dao = new CommunityDao();

    // ==================== 小区总览 ====================

    public Map<String, Object> overview() {
        try {
            Map<String, Object> m = new LinkedHashMap<>();
            m.putAll(dao.buildingStats());
            m.putAll(dao.ownerStats());
            m.putAll(dao.staffStats());
            m.putAll(dao.orderStats());
            m.putAll(dao.evaluationStats());
            m.putAll(dao.equipmentStats());
            m.putAll(dao.inspectionStats());
            m.putAll(dao.fireStats());
            m.putAll(dao.feeStats());
            m.putAll(dao.renovationStats());
            m.putAll(dao.voteStats());

            // ---------- 比率（0-100 整数） ----------
            int ordersDone = intVal(m.get("ordersDone"));
            int onTimeDone = intVal(m.get("onTimeDone"));
            m.put("onTimeRate", ordersDone <= 0 ? 100 : (int) Math.round(onTimeDone * 100.0 / ordersDone));

            int equipmentTotal = intVal(m.get("equipmentTotal"));
            int equipmentGood = intVal(m.get("equipmentGood"));
            m.put("equipmentGoodRate", equipmentTotal <= 0 ? 100 : (int) Math.round(equipmentGood * 100.0 / equipmentTotal));

            int planTotal = intVal(m.get("inspectionPlanTotal"));
            int inspected = intVal(m.get("inspectedPlansMonth"));
            m.put("inspectionRate", planTotal <= 0 ? 100 : Math.min(100, (int) Math.round(inspected * 100.0 / planTotal)));

            int fireTotal = intVal(m.get("fireTotal"));
            int fireExpired = intVal(m.get("fireExpired"));
            m.put("fireOkRate", fireTotal <= 0 ? 100 : (int) Math.round((fireTotal - fireExpired) * 100.0 / fireTotal));

            double feeAmount = doubleVal(m.get("feeAmount"));
            double feePaid = doubleVal(m.get("feePaid"));
            m.put("collectionRate", feeAmount <= 0 ? 0 : (int) Math.round(feePaid * 100.0 / feeAmount));

            int ownerTotal = intVal(m.get("ownerTotal"));
            int voted = intVal(m.get("ownerVotedCount"));
            m.put("ownerVoteRate", ownerTotal <= 0 ? 0 : (int) Math.round(voted * 100.0 / ownerTotal));

            // 其它派生字段（页面/联调可直接使用）
            int fireExpiring = intVal(m.get("fireExpiring"));
            m.put("fireNormal", Math.max(0, fireTotal - fireExpired - fireExpiring));

            m.put("communityId", Ctx.communityId());
            m.put("today", LocalDate.now().toString());
            m.put("generatedAt", LocalDateTime.now().format(DT));
            return m;
        } catch (SQLException e) {
            log.error("小区总览聚合查询失败", e);
            throw new BizException(500, "小区总览加载失败，请稍后重试");
        }
    }

    // ==================== 楼栋列表 ====================

    public List<Map<String, Object>> listBuildings() {
        try {
            return dao.listBuildings();
        } catch (SQLException e) {
            log.error("楼栋档案列表查询失败", e);
            throw new BizException(500, "楼栋档案加载失败，请稍后重试");
        }
    }

    // ==================== 楼栋详情 ====================

    /**
     * 楼栋详情。key 可为楼栋编号（B1）或数字主键（1）。
     *
     * @return {building, owners, orders(最近 10 条), equipment, fireCount, elevatorCount, inspectionPlanCount}
     */
    public Map<String, Object> buildingDetail(String key) {
        String value = key == null ? "" : key.trim();
        if (value.isEmpty()) {
            throw new BizException(400, "缺少楼栋参数");
        }
        try {
            Map<String, Object> building = dao.findBuilding(value);
            if (building == null && !value.matches("\\d{1,9}")) {
                // 兼容小写编号（数据库排序规则通常不区分大小写，这里再兜底一次）
                building = dao.findBuilding(value.toUpperCase(Locale.ROOT));
            }
            if (building == null) {
                throw new BizException(404, "楼栋不存在");
            }
            String code = String.valueOf(building.get("code"));
            int communityId = intVal(building.get("communityId"));

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("building", building);
            m.put("owners", dao.listOwnersByBuilding(code, communityId));
            m.put("orders", dao.listRecentOrdersByBuilding(code, communityId, 10));
            m.put("equipment", dao.listEquipmentByBuilding(code, communityId));
            m.put("fireCount", dao.countFireByBuilding(code, communityId));
            m.put("elevatorCount", dao.countElevatorsByBuilding(code, communityId));
            m.put("inspectionPlanCount", dao.countInspectionPlansByBuilding(code, communityId));
            return m;
        } catch (BizException e) {
            throw e;
        } catch (SQLException e) {
            log.error("楼栋详情查询失败：{}", value, e);
            throw new BizException(500, "楼栋档案加载失败，请稍后重试");
        }
    }

    // ==================== 分区统计（可选） ====================

    /** 按 A区/B区/C区 聚合楼栋、户数、业主、工单、设备、消防、电梯等数量（仅返回有楼栋的分区）。 */
    public List<Map<String, Object>> zoneStats() {
        try {
            List<Map<String, Object>> buildings = dao.listBuildings();
            Map<String, Map<String, Object>> byZone = new LinkedHashMap<>();
            for (String zone : ZONE_ORDER) {
                byZone.put(zone, newZone(zone));
            }
            for (Map<String, Object> b : buildings) {
                String zone = b.get("zone") == null ? "未分区" : String.valueOf(b.get("zone"));
                Map<String, Object> z = byZone.get(zone);
                if (z == null) {
                    z = newZone(zone);
                    byZone.put(zone, z);
                }
                z.put("buildingCount", intVal(z.get("buildingCount")) + 1);
                z.put("unitTotal", intVal(z.get("unitTotal")) + intVal(b.get("units")));
                z.put("householdTotal", intVal(z.get("householdTotal")) + intVal(b.get("households")));
                z.put("areaTotal", doubleVal(z.get("areaTotal")) + doubleVal(b.get("area")));
                z.put("ownerCount", intVal(z.get("ownerCount")) + intVal(b.get("ownerCount")));
                z.put("orderCount", intVal(z.get("orderCount")) + intVal(b.get("orderCount")));
                z.put("ordersPending", intVal(z.get("ordersPending")) + intVal(b.get("ordersPending")));
                z.put("equipmentCount", intVal(z.get("equipmentCount")) + intVal(b.get("equipmentCount")));
                z.put("fireCount", intVal(z.get("fireCount")) + intVal(b.get("fireCount")));
                z.put("elevatorCount", intVal(z.get("elevatorCount")) + intVal(b.get("elevatorCount")));
            }
            List<Map<String, Object>> out = new ArrayList<>();
            for (Map<String, Object> z : byZone.values()) {
                if (intVal(z.get("buildingCount")) <= 0) {
                    continue;
                }
                z.put("areaTotal", Math.round(doubleVal(z.get("areaTotal")) * 10.0) / 10.0);
                out.add(z);
            }
            return out;
        } catch (SQLException e) {
            log.error("分区统计查询失败", e);
            throw new BizException(500, "分区统计加载失败，请稍后重试");
        }
    }

    private Map<String, Object> newZone(String zone) {
        Map<String, Object> z = new LinkedHashMap<>();
        z.put("zone", zone);
        z.put("buildingCount", 0);
        z.put("unitTotal", 0);
        z.put("householdTotal", 0);
        z.put("areaTotal", 0.0);
        z.put("ownerCount", 0);
        z.put("orderCount", 0);
        z.put("ordersPending", 0);
        z.put("equipmentCount", 0);
        z.put("fireCount", 0);
        z.put("elevatorCount", 0);
        return z;
    }

    // ==================== 数值助手 ====================

    private static int intVal(Object v) {
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        if (v == null) {
            return 0;
        }
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static double doubleVal(Object v) {
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        if (v == null) {
            return 0d;
        }
        try {
            return Double.parseDouble(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            return 0d;
        }
    }
}
