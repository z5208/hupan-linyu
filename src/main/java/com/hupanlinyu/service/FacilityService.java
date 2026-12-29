package com.hupanlinyu.service;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.hupanlinyu.dao.FacilityDao;
import com.hupanlinyu.dao.FacilityElevatorDao;
import com.hupanlinyu.dao.FacilityFireDao;
import com.hupanlinyu.dao.WorkerDao;
import com.hupanlinyu.model.User;
import com.hupanlinyu.model.Worker;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.Ctx;
import com.hupanlinyu.util.DBUtil;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 设施设备模块业务：设备台账、巡检计划/记录、消防设施、电梯年检、维保工单。
 * 约定：状态/到期天数统一由 Java LocalDate 计算；查看类均在当前小区范围内；
 * 巡检异常自动升级设备状态并生成维保工单、给设备责任人发站内消息（通知失败不影响主流程）。
 */
public class FacilityService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(FacilityService.class);

    private static final Set<String> EQUIP_CATEGORIES = new HashSet<>(Arrays.asList("WATER", "ELECTRIC", "ELEVATOR", "FIRE", "OTHER"));
    private static final Set<String> FREQUENCIES = new HashSet<>(Arrays.asList("DAILY", "WEEKLY", "MONTHLY"));
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter ORDER_TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Gson GSON = new Gson();

    private final FacilityDao dao = new FacilityDao();
    private final FacilityFireDao fireDao = new FacilityFireDao();
    private final FacilityElevatorDao elevatorDao = new FacilityElevatorDao();
    private final WorkerDao workerDao = new WorkerDao();
    private final MessageService messageService = new MessageService();

    // ==================== 通用小工具 ====================

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static String trimToNull(String s) {
        String t = trim(s);
        return t.isEmpty() ? null : t;
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    private static void maxLen(String v, int max, String label) {
        if (v != null && v.length() > max) {
            throw new BizException(label + "不能超过 " + max + " 个字符");
        }
    }

    private static LocalDate today() {
        return LocalDate.now();
    }

    private static String ds(LocalDate d) {
        return d == null ? null : d.toString();
    }

    private static String nowStr() {
        return LocalDateTime.now().format(DT);
    }

    /** 解析 yyyy-MM-dd；required=true 时空值抛业务异常，否则返回 null */
    private static LocalDate parseDate(String raw, String label, boolean required) {
        String s = trim(raw);
        if (s.isEmpty()) {
            if (required) {
                throw new BizException(label + "不能为空");
            }
            return null;
        }
        try {
            return LocalDate.parse(s);
        } catch (Exception e) {
            throw new BizException(label + "格式不正确，应为 yyyy-MM-dd");
        }
    }

    private static Integer daysBetween(LocalDate from, String toDate) {
        if (toDate == null || toDate.trim().isEmpty()) {
            return null;
        }
        try {
            return (int) ChronoUnit.DAYS.between(from, LocalDate.parse(toDate.trim()));
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean isDuplicateKey(SQLException e) {
        String msg = e.getMessage();
        return e instanceof java.sql.SQLIntegrityConstraintViolationException
                || (msg != null && msg.toLowerCase(Locale.ROOT).contains("duplicate entry"));
    }

    // ==================== 辅助：维修人员下拉 ====================

    /**
     * 维修人员基础列表（供本模块责任人/执行人下拉使用）。
     * 说明：/api/worker/list 仅后勤/系统管理员可访问，设备管理员无此权限，故在此提供设施模块专用只读下拉。
     */
    public List<Map<String, Object>> workerList() {
        try {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Worker w : workerDao.list()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", w.id);
                m.put("name", w.name);
                m.put("trade", nvl(w.trade));
                m.put("phone", nvl(w.phone));
                out.add(m);
            }
            return out;
        } catch (SQLException e) {
            log.error("维修人员下拉查询失败", e);
            throw new BizException(500, "维修人员查询失败");
        }
    }

    // ==================== 概览 ====================

    public Map<String, Object> overview() {
        try {
            List<Map<String, Object>> equipments = dao.listEquipment(null, null, null);
            List<Map<String, Object>> plans = decoratePlans(dao.listPlans(null));
            List<Map<String, Object>> fires = decorateFires(fireDao.listFireFacilities());
            List<Map<String, Object>> elevators = decorateElevators(elevatorDao.listElevators());
            List<Map<String, Object>> maintenance = dao.listMaintenance(null, null);

            int eqNormal = 0;
            int eqRepairing = 0;
            int eqStopped = 0;
            for (Map<String, Object> e : equipments) {
                int st = ((Number) e.get("status")).intValue();
                if (st == 1) {
                    eqRepairing++;
                } else if (st == 2) {
                    eqStopped++;
                } else {
                    eqNormal++;
                }
            }
            int planOverdue = 0;
            for (Map<String, Object> p : plans) {
                if (((Number) p.get("enabled")).intValue() == 1 && "overdue".equals(p.get("dueStatus"))) {
                    planOverdue++;
                }
            }
            int fireExpiring = 0;
            int fireExpired = 0;
            for (Map<String, Object> f : fires) {
                if ("已过期".equals(f.get("status"))) {
                    fireExpired++;
                } else if ("临期".equals(f.get("status"))) {
                    fireExpiring++;
                }
            }
            int elevatorNear = 0;
            int elevatorOverdue = 0;
            for (Map<String, Object> e : elevators) {
                if ("超期".equals(e.get("status"))) {
                    elevatorOverdue++;
                } else if ("临期".equals(e.get("status"))) {
                    elevatorNear++;
                }
            }
            int maintenanceOpen = 0;
            for (Map<String, Object> m : maintenance) {
                int st = ((Number) m.get("status")).intValue();
                if (st == 0 || st == 1) {
                    maintenanceOpen++;
                }
            }

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("equipmentTotal", equipments.size());
            res.put("equipmentNormal", eqNormal);
            res.put("equipmentRepairing", eqRepairing);
            res.put("equipmentStopped", eqStopped);
            res.put("planTotal", plans.size());
            res.put("planOverdue", planOverdue);
            res.put("fireTotal", fires.size());
            res.put("fireExpiring", fireExpiring);
            res.put("fireExpired", fireExpired);
            res.put("elevatorTotal", elevators.size());
            res.put("elevatorNear", elevatorNear);
            res.put("elevatorOverdue", elevatorOverdue);
            res.put("maintenanceOpen", maintenanceOpen);
            return res;
        } catch (SQLException e) {
            log.error("设施概览查询失败", e);
            throw new BizException(500, "设施概览查询失败");
        }
    }

    // ==================== 设备台账 ====================

    public List<Map<String, Object>> equipmentList(String keyword, String category, Integer status) {
        try {
            return dao.listEquipment(trimToNull(keyword), trimToNull(category), status);
        } catch (SQLException e) {
            log.error("设备台账查询失败", e);
            throw new BizException(500, "设备台账查询失败");
        }
    }

    public Map<String, Object> saveEquipment(Integer id, String code, String name, String category, String location,
                                             String brand, String model, String startDate, Integer status,
                                             Integer ownerId, String ownerName, Integer inspectCycle, String remark) {
        code = trim(code);
        name = trim(name);
        if (code.isEmpty()) {
            throw new BizException("设备编号不能为空");
        }
        if (name.isEmpty()) {
            throw new BizException("设备名称不能为空");
        }
        maxLen(code, 30, "设备编号");
        maxLen(name, 80, "设备名称");
        category = trim(category).isEmpty() ? "OTHER" : trim(category).toUpperCase(Locale.ROOT);
        if (!EQUIP_CATEGORIES.contains(category)) {
            throw new BizException("设备类别不正确，应为 WATER/ELECTRIC/ELEVATOR/FIRE/OTHER");
        }
        maxLen(trim(location), 120, "安装位置");
        maxLen(trim(brand), 60, "品牌");
        maxLen(trim(model), 60, "型号");
        maxLen(trim(remark), 200, "备注");
        try {
            Map<String, Object> existing = null;
            if (id != null) {
                existing = dao.findEquipment(id);
                if (existing == null) {
                    throw new BizException(404, "设备不存在");
                }
            }
            int finalStatus = status != null ? status : (existing != null ? ((Number) existing.get("status")).intValue() : 0);
            if (finalStatus < 0 || finalStatus > 2) {
                throw new BizException("设备状态不正确，应为 0正常/1维修中/2停用");
            }
            int cycle = inspectCycle != null ? inspectCycle : (existing != null ? ((Number) existing.get("inspectCycle")).intValue() : 30);
            if (cycle <= 0 || cycle > 3650) {
                throw new BizException("巡检周期应为 1~3650 天");
            }
            Integer finalOwnerId;
            String finalOwnerName;
            if (ownerId != null) {
                if (ownerId > 0) {
                    Worker w = workerDao.findById(ownerId);
                    if (w == null) {
                        throw new BizException("责任人（维修人员）不存在");
                    }
                    finalOwnerId = w.id;
                    finalOwnerName = w.name;
                } else {
                    finalOwnerId = null;
                    finalOwnerName = trim(ownerName);
                }
            } else if (existing != null) {
                finalOwnerId = (Integer) existing.get("ownerId");
                finalOwnerName = nvl((String) existing.get("ownerName"));
            } else {
                finalOwnerId = null;
                finalOwnerName = trim(ownerName);
            }
            maxLen(finalOwnerName, 50, "责任人");
            LocalDate sd = parseDate(startDate, "启用日期", false);
            String start = sd != null ? ds(sd) : (existing != null ? (String) existing.get("startDate") : null);

            if (dao.equipmentCodeExists(code, id)) {
                throw new BizException(409, "设备编号已存在：" + code);
            }
            try {
                if (existing == null) {
                    id = dao.insertEquipment(code, name, category, trim(location), trim(brand), trim(model), start,
                            finalStatus, finalOwnerId, finalOwnerName, cycle, trim(remark), Ctx.communityId());
                } else {
                    dao.updateEquipment(id, code, name, category, trim(location), trim(brand), trim(model), start,
                            finalStatus, finalOwnerId, finalOwnerName, cycle, trim(remark));
                }
            } catch (SQLException e) {
                if (isDuplicateKey(e)) {
                    throw new BizException(409, "设备编号已存在：" + code);
                }
                throw e;
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("id", id);
            res.put("message", existing == null ? "设备已新增" : "设备已保存");
            return res;
        } catch (SQLException e) {
            log.error("保存设备失败 code={}", code, e);
            throw new BizException(500, "保存设备失败");
        }
    }

    /** 删除设备：同时清理其巡检计划与巡检记录（维保工单保留作为历史档案） */
    public String deleteEquipment(int id) {
        if (id <= 0) {
            throw new BizException("设备ID不正确");
        }
        try {
            if (dao.findEquipment(id) == null) {
                throw new BizException(404, "设备不存在");
            }
            DBUtil.beginTx();
            try {
                dao.deleteInspectionsByEquipment(id);
                dao.deletePlansByEquipment(id);
                dao.deleteEquipment(id);
                DBUtil.commitTx();
            } catch (SQLException e) {
                DBUtil.rollbackTx();
                throw e;
            } catch (RuntimeException e) {
                DBUtil.rollbackTx();
                throw e;
            }
            return "设备已删除";
        } catch (SQLException e) {
            log.error("删除设备失败 id={}", id, e);
            throw new BizException(500, "删除设备失败");
        }
    }

    /** 设备一键发起维保：生成待处理维保工单，责任人与计划日期默认取设备责任人与今天 */
    public Map<String, Object> maintainEquipment(int id, String title, String faultDesc, Integer priority) {
        if (id <= 0) {
            throw new BizException("设备ID不正确");
        }
        try {
            Map<String, Object> eq = dao.findEquipment(id);
            if (eq == null) {
                throw new BizException(404, "设备不存在");
            }
            String t = trim(title);
            if (t.isEmpty()) {
                t = nvl((String) eq.get("name")) + " 维保工单";
            }
            maxLen(t, 120, "工单标题");
            String desc = trim(faultDesc);
            maxLen(desc, 500, "故障描述");
            int pri = priority == null ? 0 : priority;
            if (pri < 0 || pri > 2) {
                throw new BizException("优先级不正确，应为 0普通/1紧急/2特急");
            }
            String orderNo = generateOrderNo();
            int newId = dao.insertMaintenance(orderNo, (Integer) eq.get("id"), nvl((String) eq.get("name")), t, desc, pri, 0,
                    (Integer) eq.get("ownerId"), nvl((String) eq.get("ownerName")), ds(today()), null, "",
                    ((Number) eq.get("communityId")).intValue());
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("id", newId);
            res.put("orderNo", orderNo);
            res.put("message", "已生成维保工单 " + orderNo);
            return res;
        } catch (SQLException e) {
            log.error("设备发起维保失败 equipmentId={}", id, e);
            throw new BizException(500, "发起维保失败");
        }
    }

    // ==================== 巡检计划 ====================

    private List<Map<String, Object>> decoratePlans(List<Map<String, Object>> list) {
        LocalDate today = today();
        for (Map<String, Object> p : list) {
            String next = (String) p.get("nextDate");
            long diff = 0;
            boolean has = false;
            if (next != null && !next.trim().isEmpty()) {
                try {
                    diff = ChronoUnit.DAYS.between(today, LocalDate.parse(next.trim()));
                    has = true;
                } catch (Exception ignored) {
                    // 脏数据按待巡检处理
                }
            }
            if (!has || diff > 0) {
                p.put("dueStatus", "upcoming");
                p.put("overdueDays", 0);
            } else if (diff == 0) {
                p.put("dueStatus", "today");
                p.put("overdueDays", 0);
            } else {
                p.put("dueStatus", "overdue");
                p.put("overdueDays", (int) -diff);
            }
        }
        return list;
    }

    public List<Map<String, Object>> planList(Integer equipmentId) {
        try {
            return decoratePlans(dao.listPlans(equipmentId));
        } catch (SQLException e) {
            log.error("巡检计划查询失败", e);
            throw new BizException(500, "巡检计划查询失败");
        }
    }

    public Map<String, Object> savePlan(Integer id, Integer equipmentId, String checkItem, String frequency,
                                        String nextDate, Integer ownerId, String ownerName, Boolean enabled) {
        checkItem = trim(checkItem);
        try {
            Map<String, Object> existing = null;
            if (id != null) {
                existing = dao.findPlan(id);
                if (existing == null) {
                    throw new BizException(404, "巡检计划不存在");
                }
            }
            Integer eqId = equipmentId != null ? equipmentId : (existing != null ? (Integer) existing.get("equipmentId") : null);
            if (eqId == null || eqId <= 0) {
                throw new BizException("请选择设备");
            }
            Map<String, Object> eq = dao.findEquipment(eqId);
            if (eq == null) {
                throw new BizException("设备不存在");
            }
            if (checkItem.isEmpty()) {
                throw new BizException("检查项不能为空");
            }
            maxLen(checkItem, 200, "检查项");
            String freq = trim(frequency).isEmpty()
                    ? (existing != null ? nvl((String) existing.get("frequency")) : "WEEKLY")
                    : trim(frequency).toUpperCase(Locale.ROOT);
            if (!FREQUENCIES.contains(freq)) {
                throw new BizException("巡检频次不正确，应为 DAILY/WEEKLY/MONTHLY");
            }
            String ndRaw = trim(nextDate);
            if (ndRaw.isEmpty() && existing != null) {
                ndRaw = nvl((String) existing.get("nextDate"));
            }
            if (ndRaw.isEmpty()) {
                throw new BizException("请选择下次巡检日期");
            }
            String nd = ds(parseDate(ndRaw, "下次巡检日期", true));

            Integer finalOwnerId;
            String finalOwnerName;
            if (ownerId != null) {
                if (ownerId > 0) {
                    Worker w = workerDao.findById(ownerId);
                    if (w == null) {
                        throw new BizException("责任人（维修人员）不存在");
                    }
                    finalOwnerId = w.id;
                    finalOwnerName = w.name;
                } else {
                    finalOwnerId = null;
                    finalOwnerName = trim(ownerName);
                }
            } else if (existing != null) {
                finalOwnerId = (Integer) existing.get("ownerId");
                finalOwnerName = nvl((String) existing.get("ownerName"));
            } else {
                finalOwnerId = (Integer) eq.get("ownerId");
                finalOwnerName = nvl((String) eq.get("ownerName"));
            }
            maxLen(finalOwnerName, 50, "责任人");
            int en = enabled == null ? (existing != null ? ((Number) existing.get("enabled")).intValue() : 1) : (enabled ? 1 : 0);

            if (existing == null) {
                id = dao.insertPlan(eqId, nvl((String) eq.get("name")), checkItem, freq, nd, finalOwnerId, finalOwnerName,
                        en, ((Number) eq.get("communityId")).intValue());
            } else {
                dao.updatePlan(id, eqId, nvl((String) eq.get("name")), checkItem, freq, nd, finalOwnerId, finalOwnerName, en);
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("id", id);
            res.put("message", existing == null ? "巡检计划已新增" : "巡检计划已保存");
            return res;
        } catch (SQLException e) {
            log.error("保存巡检计划失败", e);
            throw new BizException(500, "保存巡检计划失败");
        }
    }

    public String deletePlan(int id) {
        if (id <= 0) {
            throw new BizException("巡检计划ID不正确");
        }
        try {
            if (dao.findPlan(id) == null) {
                throw new BizException(404, "巡检计划不存在");
            }
            dao.deletePlan(id);
            return "巡检计划已删除";
        } catch (SQLException e) {
            log.error("删除巡检计划失败 id={}", id, e);
            throw new BizException(500, "删除巡检计划失败");
        }
    }

    // ==================== 巡检记录 ====================

    private List<String> parsePhotos(String raw) {
        List<String> list = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) {
            return list;
        }
        try {
            JsonElement el = JsonParser.parseString(raw);
            if (el.isJsonArray()) {
                for (JsonElement x : el.getAsJsonArray()) {
                    if (x != null && x.isJsonPrimitive()) {
                        list.add(x.getAsString());
                    }
                }
            } else if (el.isJsonPrimitive()) {
                list.add(el.getAsString());
            }
        } catch (Exception ignored) {
            // 历史脏数据按无照片处理
        }
        return list;
    }

    private List<Map<String, Object>> decorateInspections(List<Map<String, Object>> list) {
        for (Map<String, Object> m : list) {
            String raw = (String) m.get("photos");
            m.put("photos", parsePhotos(raw));
        }
        return list;
    }

    /** 当前用户执行巡检时使用的执行人 ID：worker 取 worker.id，其余取 user.id */
    private int inspectorIdOf(User user) {
        if (user != null && "worker".equals(user.role)) {
            try {
                Worker w = workerDao.findByUserId(user.id);
                if (w != null) {
                    return w.id;
                }
            } catch (SQLException e) {
                log.warn("查询维修人员档案失败 userId={}", user.id, e);
            }
        }
        return user == null || user.id == null ? 0 : user.id;
    }

    private String inspectorNameOf(User user) {
        if (user != null && "worker".equals(user.role)) {
            try {
                Worker w = workerDao.findByUserId(user.id);
                if (w != null) {
                    return w.name;
                }
            } catch (SQLException e) {
                log.warn("查询维修人员档案失败 userId={}", user.id, e);
            }
        }
        return user == null ? "" : nvl(user.name);
    }

    public List<Map<String, Object>> inspectionList(Integer planId, Integer equipmentId, String result,
                                                    Integer limit, boolean mine, User user) {
        int lim = limit == null || limit <= 0 ? 50 : Math.min(limit, 500);
        Integer inspectorId = null;
        if (user != null && "worker".equals(user.role)) {
            inspectorId = inspectorIdOf(user);
        } else if (mine) {
            inspectorId = user == null ? null : user.id;
        }
        try {
            return decorateInspections(dao.listInspections(planId, equipmentId, trimToNull(result), inspectorId, lim));
        } catch (SQLException e) {
            log.error("巡检记录查询失败", e);
            throw new BizException(500, "巡检记录查询失败");
        }
    }

    /** 巡检打卡：写记录 → 推进 next_date → 异常时设备置维修中、生成维保工单并通知责任人 */
    public Map<String, Object> inspectionSave(int planId, String result, String remark, List<String> photos, User user) {
        if (planId <= 0) {
            throw new BizException("请选择巡检计划");
        }
        result = trim(result);
        if (!"正常".equals(result) && !"异常".equals(result)) {
            throw new BizException("巡检结果只能为 正常 或 异常");
        }
        remark = trim(remark);
        maxLen(remark, 300, "备注");
        List<String> photoList = new ArrayList<>();
        if (photos != null) {
            for (String p : photos) {
                String t = trim(p);
                if (t.isEmpty()) {
                    continue;
                }
                if (t.length() > 500) {
                    throw new BizException("照片地址过长");
                }
                photoList.add(t);
                if (photoList.size() >= 20) {
                    break;
                }
            }
        }
        String photosJson = GSON.toJson(photoList);
        try {
            Map<String, Object> plan = dao.findPlan(planId);
            if (plan == null) {
                throw new BizException(404, "巡检计划不存在");
            }
            if (((Number) plan.get("enabled")).intValue() == 0) {
                throw new BizException("该巡检计划已停用，无法执行巡检");
            }
            int equipmentId = ((Number) plan.get("equipmentId")).intValue();
            Map<String, Object> equipment = dao.findEquipment(equipmentId);
            String equipmentName = equipment != null ? nvl((String) equipment.get("name")) : nvl((String) plan.get("equipmentName"));
            String checkItem = nvl((String) plan.get("checkItem"));

            int inspectorId = inspectorIdOf(user);
            String inspectorName = inspectorNameOf(user);

            // 推进下次巡检日期：以原 next_date 为基准（无则今天），按频次顺延
            LocalDate base;
            try {
                base = LocalDate.parse(nvl((String) plan.get("nextDate")).trim());
            } catch (Exception e) {
                base = today();
            }
            String frequency = nvl((String) plan.get("frequency")).trim().toUpperCase(Locale.ROOT);
            LocalDate next;
            if ("DAILY".equals(frequency)) {
                next = base.plusDays(1);
            } else if ("MONTHLY".equals(frequency)) {
                next = base.plusMonths(1);
            } else {
                next = base.plusDays(7);
            }
            String nextDate = ds(next);

            int communityId = plan.get("communityId") == null ? Ctx.communityId() : ((Number) plan.get("communityId")).intValue();
            boolean abnormal = "异常".equals(result);
            String orderNo = null;
            int orderId = 0;

            DBUtil.beginTx();
            try {
                dao.insertInspection(planId, equipmentId, equipmentName, checkItem, inspectorId, inspectorName,
                        result, remark, photosJson, communityId);
                dao.updatePlanNextDate(planId, nextDate);
                if (abnormal && equipment != null) {
                    dao.updateEquipmentStatus(equipmentId, 1);
                    orderNo = generateOrderNo();
                    String title = equipmentName + " 巡检异常维保";
                    if (title.length() > 120) {
                        title = title.substring(0, 120);
                    }
                    String desc = "巡检发现异常：" + checkItem;
                    if (!remark.isEmpty()) {
                        desc += "；" + remark;
                    }
                    if (desc.length() > 500) {
                        desc = desc.substring(0, 500);
                    }
                    orderId = dao.insertMaintenance(orderNo, equipmentId, equipmentName, title, desc, 1, 0,
                            (Integer) equipment.get("ownerId"), nvl((String) equipment.get("ownerName")), ds(today()), null, "",
                            communityId);
                }
                DBUtil.commitTx();
            } catch (SQLException e) {
                DBUtil.rollbackTx();
                throw e;
            } catch (RuntimeException e) {
                DBUtil.rollbackTx();
                throw e;
            }

            // 站内消息在事务提交后发送，失败不影响巡检主流程
            if (abnormal && equipment != null) {
                notifyInspectionAbnormal(equipment, equipmentName, checkItem, remark, orderNo, orderId);
            }

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("message", abnormal
                    ? (orderId > 0 ? "巡检记录已保存，已生成维保工单并通知设备责任人" : "巡检记录已保存")
                    : "巡检记录已保存");
            res.put("nextDate", nextDate);
            return res;
        } catch (SQLException e) {
            log.error("提交巡检失败 planId={}", planId, e);
            throw new BizException(500, "提交巡检失败");
        }
    }

    /** 巡检异常通知设备责任人（设备 owner_id → worker.user_id）；异常全部吞掉只记日志 */
    private void notifyInspectionAbnormal(Map<String, Object> equipment, String equipmentName, String checkItem,
                                          String remark, String orderNo, int orderId) {
        try {
            Integer ownerId = (Integer) equipment.get("ownerId");
            if (ownerId == null || ownerId <= 0) {
                return;
            }
            Worker w = workerDao.findById(ownerId);
            if (w == null) {
                log.warn("巡检异常通知跳过：设备责任人 worker 档案不存在 equipment={} ownerId={}", equipmentName, ownerId);
                return;
            }
            String content = "设备「" + equipmentName + "」巡检发现异常（" + checkItem + "）"
                    + (remark.isEmpty() ? "" : "：" + remark) + "，已生成维保工单" + (orderNo == null ? "" : " " + orderNo) + "，请及时处理。";
            if (content.length() > 500) {
                content = content.substring(0, 500);
            }
            messageService.notifyUser(w.userId, Constants.ROLE_WORKER, Constants.MSG_SYSTEM, "设备巡检异常提醒", content,
                    "maintenance_order", orderId > 0 ? orderId : null);
        } catch (Exception e) {
            log.warn("巡检异常站内消息发送失败 equipment={}", equipmentName, e);
        }
    }

    /** 巡检台数据：worker 仅看本人负责的启用计划与本人记录；其他角色看全部 */
    public Map<String, Object> inspectionMy(User user) {
        try {
            boolean workerRole = user != null && "worker".equals(user.role);
            List<Map<String, Object>> plans;
            List<Map<String, Object>> records;
            int completed;
            int todayCount = 0;
            int overdueCount = 0;

            if (workerRole) {
                int workerId = -1;
                Worker w = workerDao.findByUserId(user.id);
                if (w != null) {
                    workerId = w.id;
                }
                plans = new ArrayList<>();
                for (Map<String, Object> p : decoratePlans(dao.listPlans(null))) {
                    Integer ownerId = (Integer) p.get("ownerId");
                    if (((Number) p.get("enabled")).intValue() == 1 && ownerId != null && ownerId == workerId) {
                        plans.add(p);
                    }
                }
                int inspectorId = inspectorIdOf(user);
                records = decorateInspections(dao.listInspections(null, null, null, inspectorId, 20));
                completed = dao.countInspections(inspectorId);
            } else {
                plans = decoratePlans(dao.listPlans(null));
                records = decorateInspections(dao.listInspections(null, null, null, null, 20));
                completed = dao.countInspections(null);
            }
            for (Map<String, Object> p : plans) {
                if (((Number) p.get("enabled")).intValue() != 1) {
                    continue;
                }
                if ("today".equals(p.get("dueStatus"))) {
                    todayCount++;
                } else if ("overdue".equals(p.get("dueStatus"))) {
                    overdueCount++;
                }
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("plans", plans);
            res.put("records", records);
            res.put("todayCount", todayCount);
            res.put("overdueCount", overdueCount);
            res.put("completedCount", completed);
            return res;
        } catch (SQLException e) {
            log.error("巡检台数据查询失败", e);
            throw new BizException(500, "巡检台数据查询失败");
        }
    }

    /** 到期提醒：对启用且 next_date <= 今天 的计划，给责任人（worker 账号）逐条发站内消息 */
    public Map<String, Object> inspectionRemind() {
        try {
            List<Map<String, Object>> plans = decoratePlans(dao.listPlans(null));
            int count = 0;
            for (Map<String, Object> p : plans) {
                if (((Number) p.get("enabled")).intValue() != 1) {
                    continue;
                }
                String due = (String) p.get("dueStatus");
                if (!"overdue".equals(due) && !"today".equals(due)) {
                    continue;
                }
                Integer ownerId = (Integer) p.get("ownerId");
                if (ownerId == null || ownerId <= 0) {
                    continue;
                }
                Worker w = workerDao.findById(ownerId);
                if (w == null) {
                    log.warn("到期提醒跳过：责任人 worker 档案不存在 planId={} ownerId={}", p.get("id"), ownerId);
                    continue;
                }
                String content = "您负责的巡检计划「" + nvl((String) p.get("equipmentName")) + " · " + nvl((String) p.get("checkItem"))
                        + "」下次巡检日期为 " + nvl((String) p.get("nextDate"))
                        + ("overdue".equals(due) ? "，已超期 " + p.get("overdueDays") + " 天" : "，今日到期")
                        + "，请及时完成巡检。";
                if (content.length() > 500) {
                    content = content.substring(0, 500);
                }
                try {
                    messageService.notifyUser(w.userId, Constants.ROLE_WORKER, Constants.MSG_OVERDUE, "巡检到期提醒", content,
                            "inspection_plan", (Integer) p.get("id"));
                    count++;
                } catch (Exception ex) {
                    log.warn("到期提醒发送失败 planId={}", p.get("id"), ex);
                }
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("count", count);
            return res;
        } catch (SQLException e) {
            log.error("巡检到期提醒失败", e);
            throw new BizException(500, "巡检到期提醒失败");
        }
    }

    // ==================== 消防安全 ====================

    private static String fireViewStatus(Integer daysLeft) {
        if (daysLeft == null) {
            return "正常";
        }
        if (daysLeft < 0) {
            return "已过期";
        }
        if (daysLeft <= 30) {
            return "临期";
        }
        return "正常";
    }

    /** 落库状态沿用表注释约定：正常 / 临期 / 过期 */
    private static String fireDbStatus(Integer daysLeft) {
        if (daysLeft == null) {
            return "正常";
        }
        if (daysLeft < 0) {
            return "过期";
        }
        if (daysLeft <= 30) {
            return "临期";
        }
        return "正常";
    }

    private List<Map<String, Object>> decorateFires(List<Map<String, Object>> list) {
        LocalDate today = today();
        for (Map<String, Object> f : list) {
            Integer daysLeft = daysBetween(today, (String) f.get("expireDate"));
            f.put("daysLeft", daysLeft);
            f.put("status", fireViewStatus(daysLeft));
        }
        return list;
    }

    public List<Map<String, Object>> fireList(String keyword, String category, String status) {
        try {
            List<Map<String, Object>> all = decorateFires(fireDao.listFireFacilities());
            String kw = trimToNull(keyword);
            String cat = trimToNull(category);
            String st = trimToNull(status);
            List<Map<String, Object>> out = new ArrayList<>();
            for (Map<String, Object> f : all) {
                if (cat != null && !cat.equals(f.get("category"))) {
                    continue;
                }
                if (st != null && !st.equals(f.get("status"))) {
                    continue;
                }
                if (kw != null) {
                    String hay = nvl((String) f.get("code")) + " " + nvl((String) f.get("name")) + " "
                            + nvl((String) f.get("location")) + " " + nvl((String) f.get("category")) + " "
                            + nvl((String) f.get("remark"));
                    if (!hay.toLowerCase(Locale.ROOT).contains(kw.toLowerCase(Locale.ROOT))) {
                        continue;
                    }
                }
                out.add(f);
            }
            return out;
        } catch (SQLException e) {
            log.error("消防设施查询失败", e);
            throw new BizException(500, "消防设施查询失败");
        }
    }

    public Map<String, Object> saveFire(Integer id, String code, String name, String category, String location,
                                        Integer quantity, String expireDate, String remark) {
        code = trim(code);
        name = trim(name);
        if (code.isEmpty()) {
            throw new BizException("设施编号不能为空");
        }
        if (name.isEmpty()) {
            throw new BizException("设施名称不能为空");
        }
        maxLen(code, 30, "设施编号");
        maxLen(name, 80, "设施名称");
        category = trim(category).isEmpty() ? "灭火器" : trim(category);
        maxLen(category, 20, "设施类别");
        maxLen(trim(location), 120, "安装位置");
        maxLen(trim(remark), 200, "备注");
        int qty = quantity == null ? 1 : quantity;
        if (qty <= 0) {
            throw new BizException("数量必须大于 0");
        }
        LocalDate exp = parseDate(expireDate, "有效期", false);
        Integer daysLeft = exp == null ? null : (int) ChronoUnit.DAYS.between(today(), exp);
        String dbStatus = fireDbStatus(daysLeft);
        try {
            if (id != null) {
                if (fireDao.findFireFacility(id) == null) {
                    throw new BizException(404, "消防设施不存在");
                }
                fireDao.updateFireFacility(id, code, name, category, trim(location), qty, ds(exp), dbStatus, trim(remark));
            } else {
                id = fireDao.insertFireFacility(code, name, category, trim(location), qty, ds(exp), dbStatus,
                        trim(remark), Ctx.communityId());
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("id", id);
            res.put("message", "消防设施已保存");
            res.put("status", fireViewStatus(daysLeft));
            res.put("daysLeft", daysLeft);
            return res;
        } catch (SQLException e) {
            log.error("保存消防设施失败 code={}", code, e);
            throw new BizException(500, "保存消防设施失败");
        }
    }

    /** 删除消防设施：同时清理其检查记录 */
    public String deleteFire(int id) {
        if (id <= 0) {
            throw new BizException("消防设施ID不正确");
        }
        try {
            if (fireDao.findFireFacility(id) == null) {
                throw new BizException(404, "消防设施不存在");
            }
            DBUtil.beginTx();
            try {
                fireDao.deleteFireChecksByFacility(id);
                fireDao.deleteFireFacility(id);
                DBUtil.commitTx();
            } catch (SQLException e) {
                DBUtil.rollbackTx();
                throw e;
            } catch (RuntimeException e) {
                DBUtil.rollbackTx();
                throw e;
            }
            return "消防设施已删除";
        } catch (SQLException e) {
            log.error("删除消防设施失败 id={}", id, e);
            throw new BizException(500, "删除消防设施失败");
        }
    }

    /** 登记消防检查：写 fire_check，并刷新 last_check_date 与按有效期重算的 status */
    public Map<String, Object> fireCheck(int facilityId, String result, String remark, User user) {
        if (facilityId <= 0) {
            throw new BizException("请选择消防设施");
        }
        result = trim(result);
        if (!"正常".equals(result) && !"异常".equals(result)) {
            throw new BizException("检查结果只能为 正常 或 异常");
        }
        remark = trim(remark);
        maxLen(remark, 200, "备注");
        try {
            Map<String, Object> f = fireDao.findFireFacility(facilityId);
            if (f == null) {
                throw new BizException(404, "消防设施不存在");
            }
            int communityId = ((Number) f.get("communityId")).intValue();
            LocalDate t = today();
            Integer daysLeft = daysBetween(t, (String) f.get("expireDate"));
            String dbStatus = fireDbStatus(daysLeft);
            String checkerName = user == null ? "" : nvl(user.name);
            DBUtil.beginTx();
            try {
                fireDao.insertFireCheck(facilityId, nvl((String) f.get("name")), checkerName, result, remark, communityId);
                fireDao.updateFireCheck(facilityId, ds(t), dbStatus);
                DBUtil.commitTx();
            } catch (SQLException e) {
                DBUtil.rollbackTx();
                throw e;
            } catch (RuntimeException e) {
                DBUtil.rollbackTx();
                throw e;
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("message", "检查记录已登记");
            res.put("lastCheckDate", ds(t));
            res.put("status", fireViewStatus(daysLeft));
            res.put("daysLeft", daysLeft);
            return res;
        } catch (SQLException e) {
            log.error("登记消防检查失败 facilityId={}", facilityId, e);
            throw new BizException(500, "登记消防检查失败");
        }
    }

    public List<Map<String, Object>> fireChecks(Integer facilityId, Integer limit) {
        int lim = limit == null || limit <= 0 ? 20 : Math.min(limit, 200);
        try {
            return fireDao.listFireChecks(facilityId, lim);
        } catch (SQLException e) {
            log.error("消防检查记录查询失败", e);
            throw new BizException(500, "消防检查记录查询失败");
        }
    }

    // ==================== 电梯年检 / 维保 ====================

    private List<Map<String, Object>> decorateElevators(List<Map<String, Object>> list) {
        LocalDate today = today();
        for (Map<String, Object> e : list) {
            Integer daysLeft = daysBetween(today, (String) e.get("nextCheckDate"));
            Integer daysToMaintain = daysBetween(today, (String) e.get("nextMaintenanceDate"));
            e.put("daysLeft", daysLeft);
            e.put("daysToMaintain", daysToMaintain);
            String status;
            if (daysLeft == null) {
                status = "正常";
            } else if (daysLeft < 0) {
                status = "超期";
            } else if (daysLeft <= 30) {
                status = "临期";
            } else {
                status = "正常";
            }
            e.put("status", status);
        }
        return list;
    }

    public List<Map<String, Object>> elevatorList(String keyword) {
        try {
            List<Map<String, Object>> all = decorateElevators(elevatorDao.listElevators());
            String kw = trimToNull(keyword);
            if (kw == null) {
                return all;
            }
            String low = kw.toLowerCase(Locale.ROOT);
            List<Map<String, Object>> out = new ArrayList<>();
            for (Map<String, Object> e : all) {
                String hay = nvl((String) e.get("elevatorCode")) + " " + nvl((String) e.get("building")) + " "
                        + nvl((String) e.get("brand")) + " " + nvl((String) e.get("maintenanceUnit")) + " "
                        + nvl((String) e.get("remark"));
                if (hay.toLowerCase(Locale.ROOT).contains(low)) {
                    out.add(e);
                }
            }
            return out;
        } catch (SQLException e) {
            log.error("电梯台账查询失败", e);
            throw new BizException(500, "电梯台账查询失败");
        }
    }

    public Map<String, Object> saveElevator(Integer id, String elevatorCode, String building, String brand,
                                            String maintenanceUnit, String lastCheckDate, String nextCheckDate,
                                            String nextMaintenanceDate, String remark) {
        elevatorCode = trim(elevatorCode);
        if (elevatorCode.isEmpty()) {
            throw new BizException("梯号不能为空");
        }
        maxLen(elevatorCode, 30, "梯号");
        maxLen(trim(building), 10, "楼栋");
        maxLen(trim(brand), 50, "品牌");
        maxLen(trim(maintenanceUnit), 80, "维保单位");
        maxLen(trim(remark), 200, "备注");
        LocalDate last = parseDate(lastCheckDate, "上次年检日期", false);
        LocalDate next = parseDate(nextCheckDate, "下次年检日期", false);
        LocalDate nextMaint = parseDate(nextMaintenanceDate, "下次维保日期", false);
        Integer daysLeft = next == null ? null : (int) ChronoUnit.DAYS.between(today(), next);
        String status;
        if (daysLeft == null) {
            status = "正常";
        } else if (daysLeft < 0) {
            status = "超期";
        } else if (daysLeft <= 30) {
            status = "临期";
        } else {
            status = "正常";
        }
        try {
            if (id != null) {
                if (elevatorDao.findElevator(id) == null) {
                    throw new BizException(404, "电梯记录不存在");
                }
                elevatorDao.updateElevator(id, elevatorCode, trim(building), trim(brand), trim(maintenanceUnit),
                        ds(last), ds(next), ds(nextMaint), status, trim(remark));
            } else {
                id = elevatorDao.insertElevator(elevatorCode, trim(building), trim(brand), trim(maintenanceUnit),
                        ds(last), ds(next), ds(nextMaint), status, trim(remark), Ctx.communityId());
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("id", id);
            res.put("message", "电梯记录已保存");
            res.put("status", status);
            res.put("daysLeft", daysLeft);
            res.put("daysToMaintain", nextMaint == null ? null : (int) ChronoUnit.DAYS.between(today(), nextMaint));
            return res;
        } catch (SQLException e) {
            log.error("保存电梯记录失败 code={}", elevatorCode, e);
            throw new BizException(500, "保存电梯记录失败");
        }
    }

    public String deleteElevator(int id) {
        if (id <= 0) {
            throw new BizException("电梯记录ID不正确");
        }
        try {
            if (elevatorDao.findElevator(id) == null) {
                throw new BizException(404, "电梯记录不存在");
            }
            elevatorDao.deleteElevator(id);
            return "电梯记录已删除";
        } catch (SQLException e) {
            log.error("删除电梯记录失败 id={}", id, e);
            throw new BizException(500, "删除电梯记录失败");
        }
    }

    // ==================== 维保工单 ====================

    public List<Map<String, Object>> maintenanceList(Integer status, String keyword) {
        try {
            return dao.listMaintenance(status, trimToNull(keyword));
        } catch (SQLException e) {
            log.error("维保工单查询失败", e);
            throw new BizException(500, "维保工单查询失败");
        }
    }

    public Map<String, Object> saveMaintenance(Integer id, Integer equipmentId, String equipmentName, String title,
                                               String faultDesc, Integer priority, Integer status, Integer assigneeId,
                                               String assigneeName, String planDate) {
        String inTitle = title == null ? null : trim(title);
        try {
            Map<String, Object> existing = null;
            if (id != null) {
                existing = dao.findMaintenance(id);
                if (existing == null) {
                    throw new BizException(404, "维保工单不存在");
                }
            }

            // 标题
            String finalTitle = inTitle != null ? inTitle : (existing != null ? nvl((String) existing.get("title")) : "");
            if (finalTitle.isEmpty()) {
                throw new BizException("工单标题不能为空");
            }
            maxLen(finalTitle, 120, "工单标题");

            // 设备（传入 equipmentId>0 时以设备台账名称为准）
            Integer finalEqId;
            String finalEqName;
            Integer eqCommunityId = null;
            if (equipmentId != null && equipmentId > 0) {
                Map<String, Object> eq = dao.findEquipment(equipmentId);
                if (eq == null) {
                    throw new BizException("设备不存在");
                }
                finalEqId = equipmentId;
                finalEqName = nvl((String) eq.get("name"));
                eqCommunityId = ((Number) eq.get("communityId")).intValue();
            } else if (equipmentId != null && equipmentId <= 0) {
                finalEqId = null;
                finalEqName = equipmentName != null ? trim(equipmentName)
                        : (existing != null ? nvl((String) existing.get("equipmentName")) : "");
            } else if (existing != null) {
                finalEqId = (Integer) existing.get("equipmentId");
                finalEqName = equipmentName != null && !trim(equipmentName).isEmpty() ? trim(equipmentName)
                        : nvl((String) existing.get("equipmentName"));
            } else {
                finalEqId = null;
                finalEqName = nvl(trim(equipmentName));
            }
            if (finalEqName.isEmpty() && finalEqId == null) {
                throw new BizException("请选择设备或填写设备名称");
            }
            maxLen(finalEqName, 80, "设备名称");

            // 故障描述
            String finalDesc = faultDesc != null ? trim(faultDesc)
                    : (existing != null ? nvl((String) existing.get("faultDesc")) : "");
            maxLen(finalDesc, 500, "故障描述");

            // 优先级
            int finalPriority = priority != null ? priority : (existing != null ? ((Number) existing.get("priority")).intValue() : 0);
            if (finalPriority < 0 || finalPriority > 2) {
                throw new BizException("优先级不正确，应为 0普通/1紧急/2特急");
            }

            // 状态
            int finalStatus = status != null ? status : (existing != null ? ((Number) existing.get("status")).intValue() : 0);
            if (finalStatus < 0 || finalStatus > 2) {
                throw new BizException("工单状态不正确，应为 0待处理/1处理中/2已完成");
            }

            // 责任人
            Integer finalAssigneeId;
            String finalAssigneeName;
            if (assigneeId != null) {
                if (assigneeId > 0) {
                    Worker w = workerDao.findById(assigneeId);
                    if (w == null) {
                        throw new BizException("责任人（维修人员）不存在");
                    }
                    finalAssigneeId = w.id;
                    finalAssigneeName = w.name;
                } else {
                    finalAssigneeId = null;
                    finalAssigneeName = trim(assigneeName);
                }
            } else if (existing != null) {
                finalAssigneeId = (Integer) existing.get("assigneeId");
                finalAssigneeName = nvl((String) existing.get("assigneeName"));
            } else if (finalEqId != null) {
                Map<String, Object> eq = dao.findEquipment(finalEqId);
                finalAssigneeId = eq == null ? null : (Integer) eq.get("ownerId");
                finalAssigneeName = eq == null ? "" : nvl((String) eq.get("ownerName"));
            } else {
                finalAssigneeId = null;
                finalAssigneeName = "";
            }
            maxLen(finalAssigneeName, 50, "责任人");

            // 计划日期
            String finalPlanDate;
            if (planDate != null && !trim(planDate).isEmpty()) {
                finalPlanDate = ds(parseDate(planDate, "计划日期", true));
            } else if (existing != null) {
                finalPlanDate = (String) existing.get("planDate");
            } else {
                finalPlanDate = ds(today());
            }

            // 完成时间/结果：保存时直接置已完成则补完成时间；回退到未完成则清空
            String finalFinishedAt = existing != null ? (String) existing.get("finishedAt") : null;
            String finalResult = existing != null ? nvl((String) existing.get("result")) : "";
            if (finalStatus == 2) {
                if (finalFinishedAt == null || finalFinishedAt.isEmpty()) {
                    finalFinishedAt = nowStr();
                }
            } else {
                finalFinishedAt = null;
                finalResult = "";
            }

            if (existing == null) {
                int communityId = eqCommunityId != null ? eqCommunityId : Ctx.communityId();
                String orderNo = generateOrderNo();
                int newId = dao.insertMaintenance(orderNo, finalEqId, finalEqName, finalTitle, finalDesc, finalPriority,
                        finalStatus, finalAssigneeId, finalAssigneeName, finalPlanDate, finalFinishedAt, finalResult, communityId);
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("id", newId);
                res.put("orderNo", orderNo);
                res.put("message", "维保工单已创建");
                return res;
            }
            dao.updateMaintenance(id, finalEqId, finalEqName, finalTitle, finalDesc, finalPriority, finalStatus,
                    finalAssigneeId, finalAssigneeName, finalPlanDate, finalFinishedAt, finalResult);
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("id", id);
            res.put("orderNo", existing.get("orderNo"));
            res.put("message", "维保工单已保存");
            return res;
        } catch (SQLException e) {
            log.error("保存维保工单失败", e);
            throw new BizException(500, "保存维保工单失败");
        }
    }

    /** 开始处理：0 待处理 → 1 处理中 */
    public String startMaintenance(int id) {
        if (id <= 0) {
            throw new BizException("维保工单ID不正确");
        }
        try {
            Map<String, Object> m = dao.findMaintenance(id);
            if (m == null) {
                throw new BizException(404, "维保工单不存在");
            }
            int st = ((Number) m.get("status")).intValue();
            if (st == 1) {
                throw new BizException(409, "工单已在处理中");
            }
            if (st == 2) {
                throw new BizException(409, "工单已完成，无法开始处理");
            }
            if (dao.startMaintenance(id) == 0) {
                throw new BizException(409, "工单状态已变化，请刷新后重试");
            }
            return "工单已开始处理";
        } catch (SQLException e) {
            log.error("开始维保工单失败 id={}", id, e);
            throw new BizException(500, "开始处理工单失败");
        }
    }

    /** 完成工单：→ 2 已完成，finished_at=NOW()，result 必填 */
    public String finishMaintenance(int id, String result) {
        if (id <= 0) {
            throw new BizException("维保工单ID不正确");
        }
        result = trim(result);
        if (result.isEmpty()) {
            throw new BizException("请填写处理结果");
        }
        maxLen(result, 300, "处理结果");
        try {
            Map<String, Object> m = dao.findMaintenance(id);
            if (m == null) {
                throw new BizException(404, "维保工单不存在");
            }
            if (((Number) m.get("status")).intValue() == 2) {
                throw new BizException(409, "工单已完成，请勿重复提交");
            }
            if (dao.finishMaintenance(id, result) == 0) {
                throw new BizException(409, "工单状态已变化，请刷新后重试");
            }
            return "工单已完成";
        } catch (SQLException e) {
            log.error("完成维保工单失败 id={}", id, e);
            throw new BizException(500, "完成工单失败");
        }
    }

    public String deleteMaintenance(int id) {
        if (id <= 0) {
            throw new BizException("维保工单ID不正确");
        }
        try {
            if (dao.findMaintenance(id) == null) {
                throw new BizException(404, "维保工单不存在");
            }
            dao.deleteMaintenance(id);
            return "维保工单已删除";
        } catch (SQLException e) {
            log.error("删除维保工单失败 id={}", id, e);
            throw new BizException(500, "删除维保工单失败");
        }
    }

    /** 工单号：MO + yyyyMMddHHmmss + 3 位随机数（同秒冲突时重试） */
    private String generateOrderNo() throws SQLException {
        String ts = LocalDateTime.now().format(ORDER_TS);
        String no = "";
        for (int i = 0; i < 10; i++) {
            no = "MO" + ts + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
            if (!dao.maintenanceOrderNoExists(no)) {
                return no;
            }
        }
        return no;
    }
}
