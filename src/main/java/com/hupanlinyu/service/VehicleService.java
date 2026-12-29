package com.hupanlinyu.service;

import com.hupanlinyu.dao.OwnerDao;
import com.hupanlinyu.dao.VehicleDao;
import com.hupanlinyu.model.Owner;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Ctx;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 车辆出入业务：车位台账、车辆档案、出入记录、放行核心规则、统计。
 * 放行规则：黑名单禁止；已过期/月租过期按临停 10 元；有效月租免费；访客免费；临停 10 元；未登记按访客登记放行。
 */
public class VehicleService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(VehicleService.class);

    private static final Set<String> SPACE_TYPES = new HashSet<>(Arrays.asList("地上", "地下"));
    private static final Set<String> SPACE_STATUS = new HashSet<>(Arrays.asList("空闲", "已绑定", "维修"));
    private static final Set<String> VEHICLE_TYPES = new HashSet<>(Arrays.asList("月租", "临停", "访客"));
    private static final Set<String> VEHICLE_STATUS = new HashSet<>(Arrays.asList("正常", "即将到期", "已过期", "黑名单"));
    private static final Set<String> ACCESS_WAYS = new HashSet<>(Arrays.asList("月租自动", "临停", "访客登记", "人工放行"));

    private final VehicleDao dao = new VehicleDao();
    private final OwnerDao ownerDao = new OwnerDao();

    // ==================== 车位 ====================

    public List<Map<String, Object>> listSpaces(String area, String status) {
        String st = hasText(status) ? status.trim() : null;
        if (st != null && !SPACE_STATUS.contains(st)) {
            throw new BizException("车位状态不正确");
        }
        try {
            return dao.listSpaces(hasText(area) ? area.trim() : null, st);
        } catch (SQLException e) {
            log.error("车位查询失败", e);
            throw new BizException(500, "车位查询失败");
        }
    }

    public Map<String, Object> saveSpace(Integer id, String code, String area, String type, String status,
                                         String plateNo, String ownerName) {
        try {
            Map<String, Object> existing = null;
            if (id != null && id > 0) {
                existing = dao.findSpaceById(id);
                if (existing == null) {
                    throw new BizException(404, "车位记录不存在");
                }
            }
            String effCode = hasText(code) ? code.trim()
                    : existing == null ? null : str(existing.get("code"));
            if (!hasText(effCode)) {
                throw new BizException("请填写车位编号");
            }
            checkLength(effCode, 20, "车位编号");
            String effArea = area == null ? existing == null ? "" : nvl(str(existing.get("area")))
                    : area.trim();
            checkLength(effArea, 30, "车位区域");
            String effType = hasText(type) ? type.trim()
                    : existing == null ? "地下" : nvl(str(existing.get("type")));
            if (!SPACE_TYPES.contains(effType)) {
                throw new BizException("车位类型只能为地上或地下");
            }
            String effStatus = hasText(status) ? status.trim()
                    : existing == null ? "空闲" : nvl(str(existing.get("status")));
            if (!SPACE_STATUS.contains(effStatus)) {
                throw new BizException("车位状态只能为空闲、已绑定或维修");
            }
            String effPlate = plateNo == null ? existing == null ? "" : nvl(str(existing.get("plateNo")))
                    : cleanDisplayPlate(plateNo);
            checkLength(effPlate, 20, "绑定车牌");
            String effOwner = ownerName == null ? existing == null ? "" : nvl(str(existing.get("ownerName")))
                    : ownerName.trim();
            checkLength(effOwner, 50, "业主姓名");

            Integer excludeId = existing == null ? null : toInt(existing.get("id"));
            Map<String, Object> duplicate = dao.findSpaceByCode(effCode, excludeId);
            if (duplicate != null) {
                throw new BizException("车位编号已存在：" + effCode);
            }

            int rowId;
            if (existing == null) {
                rowId = dao.insertSpace(effCode, effArea, effType, effStatus, effPlate, effOwner);
            } else {
                rowId = (Integer) existing.get("id");
                dao.updateSpace(rowId, effCode, effArea, effType, effStatus, effPlate, effOwner);
            }
            return dao.findSpaceById(rowId);
        } catch (SQLException e) {
            log.error("保存车位失败", e);
            throw new BizException(500, "保存车位失败");
        }
    }

    public boolean deleteSpace(int id) {
        try {
            Map<String, Object> existing = dao.findSpaceById(id);
            if (existing == null) {
                throw new BizException(404, "车位记录不存在");
            }
            dao.deleteSpace(id);
            return true;
        } catch (SQLException e) {
            log.error("删除车位失败 id={}", id, e);
            throw new BizException(500, "删除车位失败");
        }
    }

    // ==================== 车辆档案 ====================

    public List<Map<String, Object>> listVehicles(String keyword, String status, String type, Integer ownerId) {
        String st = hasText(status) ? status.trim() : null;
        if (st != null && !VEHICLE_STATUS.contains(st)) {
            throw new BizException("车辆状态不正确");
        }
        String tp = hasText(type) ? type.trim() : null;
        if (tp != null && !VEHICLE_TYPES.contains(tp)) {
            throw new BizException("车辆类型不正确");
        }
        try {
            return dao.listVehicles(hasText(keyword) ? keyword.trim() : null, st, tp,
                    ownerId != null && ownerId > 0 ? ownerId : null);
        } catch (SQLException e) {
            log.error("车辆档案查询失败", e);
            throw new BizException(500, "车辆档案查询失败");
        }
    }

    public Map<String, Object> saveVehicle(Integer id, String plateNo, Integer ownerId, String ownerName,
                                           String type, String spaceCode, String phone, String validUntil,
                                           String status) {
        try {
            Map<String, Object> existing = null;
            if (id != null && id > 0) {
                existing = dao.findVehicleById(id);
                if (existing == null) {
                    throw new BizException(404, "车辆档案不存在");
                }
            }

            String effPlate = hasText(plateNo) ? cleanDisplayPlate(plateNo)
                    : existing == null ? null : str(existing.get("plateNo"));
            if (!hasText(effPlate)) {
                throw new BizException("请填写车牌号");
            }
            checkLength(effPlate, 20, "车牌号");

            String effType = hasText(type) ? type.trim()
                    : existing == null ? "月租" : nvl(str(existing.get("type")));
            if (!VEHICLE_TYPES.contains(effType)) {
                throw new BizException("车辆类型只能为月租、临停或访客");
            }

            // 业主关联：显式传 ownerId=0 表示解除关联；未传则沿用原值。
            Integer effOwnerId = ownerId != null ? (ownerId > 0 ? ownerId : null)
                    : existing == null ? null : toInt(existing.get("ownerId"));
            Map<String, Object> owner = null;
            if (effOwnerId != null) {
                owner = dao.findOwnerBasic(effOwnerId);
                if (owner == null) {
                    throw new BizException("关联业主不存在");
                }
            }
            String effOwnerName = ownerName != null ? ownerName.trim() : null;
            if (owner != null && !hasText(effOwnerName)) {
                effOwnerName = nvl(str(owner.get("name")));
            }
            if (effOwnerName == null) {
                effOwnerName = existing == null ? "" : nvl(str(existing.get("ownerName")));
            }
            checkLength(effOwnerName, 50, "业主姓名");

            String effSpace = spaceCode == null ? existing == null ? "" : nvl(str(existing.get("spaceCode")))
                    : spaceCode.trim();
            checkLength(effSpace, 20, "车位编号");

            String effPhone = phone == null ? existing == null ? "" : nvl(str(existing.get("phone")))
                    : phone.trim();
            if (existing == null && !hasText(effPhone) && owner != null) {
                effPhone = nvl(str(owner.get("phone")));
            }
            checkLength(effPhone, 20, "联系电话");

            String effValid;
            if (validUntil != null) {
                String raw = validUntil.trim();
                effValid = raw.isEmpty() ? null : parseDate(raw, "有效期");
            } else {
                effValid = existing == null ? null : str(existing.get("validUntil"));
            }
            // 非月租车辆不保留旧的月租有效期（显式传入的除外）。
            if (!"月租".equals(effType) && validUntil == null) {
                effValid = null;
            }

            String effStatus;
            if (hasText(status)) {
                effStatus = status.trim();
                if (!VEHICLE_STATUS.contains(effStatus)) {
                    throw new BizException("车辆状态只能为正常、即将到期、已过期或黑名单");
                }
            } else if (existing != null) {
                effStatus = nvl(str(existing.get("status")));
            } else {
                effStatus = deriveStatus(effType, effValid);
            }

            Integer excludeId = existing == null ? null : toInt(existing.get("id"));
            Map<String, Object> duplicate = dao.findVehicleByPlate(normalizePlateKey(effPlate), excludeId);
            if (duplicate != null) {
                throw new BizException("车牌号已存在：" + nvl(str(duplicate.get("plateNo"))));
            }

            int rowId;
            if (existing == null) {
                rowId = dao.insertVehicle(effPlate, effOwnerId, effOwnerName, effType, effSpace, effPhone,
                        effValid, effStatus);
            } else {
                rowId = (Integer) existing.get("id");
                dao.updateVehicle(rowId, effPlate, effOwnerId, effOwnerName, effType, effSpace, effPhone,
                        effValid, effStatus);
            }
            return dao.findVehicleById(rowId);
        } catch (SQLException e) {
            log.error("保存车辆档案失败", e);
            throw new BizException(500, "保存车辆档案失败");
        }
    }

    public boolean deleteVehicle(int id) {
        try {
            Map<String, Object> existing = dao.findVehicleById(id);
            if (existing == null) {
                throw new BizException(404, "车辆档案不存在");
            }
            dao.deleteVehicle(id);
            return true;
        } catch (SQLException e) {
            log.error("删除车辆档案失败 id={}", id, e);
            throw new BizException(500, "删除车辆档案失败");
        }
    }

    /** 业主端：仅返回当前登录业主名下车辆。 */
    public List<Map<String, Object>> mine() {
        try {
            Owner owner = ownerDao.findByUserId(Ctx.userId());
            if (owner == null) {
                throw new BizException(404, "业主档案不存在");
            }
            return dao.listVehicles(null, null, null, owner.id);
        } catch (SQLException e) {
            log.error("我的车辆查询失败", e);
            throw new BizException(500, "我的车辆查询失败");
        }
    }

    // ==================== 出入记录 ====================

    public List<Map<String, Object>> listAccess(String keyword, String direction, String date, Integer limit) {
        String dir = hasText(direction) ? normalizeDirection(direction) : null;
        String dateValue = hasText(date) ? parseDate(date.trim(), "出入日期") : null;
        try {
            return dao.listAccess(hasText(keyword) ? keyword.trim() : null, dir, dateValue,
                    normalizeLimit(limit, 50, 500));
        } catch (SQLException e) {
            log.error("出入记录查询失败", e);
            throw new BizException(500, "出入记录查询失败");
        }
    }

    /** 手动登记一条出入记录（不改变车辆状态，也不重新计算放行方式）。 */
    public Map<String, Object> addAccess(String plateNo, String direction, String gate, String way,
                                         String feeRaw, String remark) {
        String plate = cleanDisplayPlate(plateNo);
        if (plate.isEmpty()) {
            throw new BizException("请填写车牌号");
        }
        checkLength(plate, 20, "车牌号");
        String dir = normalizeDirection(direction);
        String gt = hasText(gate) ? gate.trim() : "南门";
        checkLength(gt, 30, "通道");
        String wy = hasText(way) ? way.trim() : "人工放行";
        if (!ACCESS_WAYS.contains(wy)) {
            throw new BizException("放行方式只能为月租自动、临停、访客登记或人工放行");
        }
        BigDecimal fee = parseFee(feeRaw);
        String rm = checkLength(nvl(remark).trim(), 200, "备注");
        String operator = nvl(Ctx.name());
        try {
            // 已建档车辆沿用档案中的标准车牌展示，避免同一车牌多种写法。
            Map<String, Object> vehicle = dao.findVehicleByPlate(normalizePlateKey(plate), null);
            String storedPlate = vehicle == null ? plate : nvl(str(vehicle.get("plateNo")));
            int id = dao.insertAccess(storedPlate, dir, gt, wy, fee, rm, operator);
            return dao.findAccessById(id);
        } catch (SQLException e) {
            log.error("手动登记出入失败", e);
            throw new BizException(500, "登记出入记录失败");
        }
    }

    // ==================== 放行核心逻辑 ====================

    /**
     * 车辆放行：按车牌查车辆档案并套用规则；允许时写 vehicle_access_log，黑名单不写日志、不放行。
     * 返回字段：allowed, way, fee, message, logId。
     */
    public Map<String, Object> release(String plateNo, String gate, String direction) {
        String inputPlate = cleanDisplayPlate(plateNo);
        if (inputPlate.isEmpty()) {
            throw new BizException("请输入车牌号");
        }
        checkLength(inputPlate, 20, "车牌号");
        String dir = normalizeDirection(direction);
        String gt = hasText(gate) ? gate.trim() : "南门";
        checkLength(gt, 30, "通道");
        String operator = nvl(Ctx.name());
        String today = LocalDate.now().toString();

        try {
            Map<String, Object> vehicle = dao.findVehicleByPlate(normalizePlateKey(inputPlate), null);
            if (vehicle == null) {
                String message = "未登记车辆，已按访客临时放行，请核实来访信息";
                String way = "访客登记";
                int logId = dao.insertAccess(inputPlate, dir, gt, way, BigDecimal.ZERO, message, operator);
                return releaseResult(true, way, 0, message, logId);
            }

            String plate = nvl(str(vehicle.get("plateNo")));
            String status = nvl(str(vehicle.get("status")));
            String type = nvl(str(vehicle.get("type")));
            String validUntil = str(vehicle.get("validUntil"));

            if ("黑名单".equals(status)) {
                return releaseResult(false, "人工放行", 0,
                        "该车辆在黑名单中，禁止自动放行，请人工核实", null);
            }

            boolean monthExpired = "月租".equals(type) && validUntil != null && validUntil.compareTo(today) < 0;
            if ("已过期".equals(status) || monthExpired) {
                String way = "临停";
                int fee = 10;
                String message = "月租已过期，已按临停收费 10 元";
                int logId = dao.insertAccess(plate, dir, gt, way, BigDecimal.valueOf(fee), message, operator);
                return releaseResult(true, way, fee, message, logId);
            }

            if ("月租".equals(type)) {
                String way = "月租自动";
                String message = "月租有效，已自动放行";
                int logId = dao.insertAccess(plate, dir, gt, way, BigDecimal.ZERO, "", operator);
                return releaseResult(true, way, 0, message, logId);
            }

            if ("访客".equals(type)) {
                String way = "访客登记";
                String message = "访客车辆，已登记放行";
                int logId = dao.insertAccess(plate, dir, gt, way, BigDecimal.ZERO, "", operator);
                return releaseResult(true, way, 0, message, logId);
            }

            if ("临停".equals(type)) {
                String way = "临停";
                int fee = 10;
                String message = "临停车辆，已按临停收费 10 元";
                int logId = dao.insertAccess(plate, dir, gt, way, BigDecimal.valueOf(fee), message, operator);
                return releaseResult(true, way, fee, message, logId);
            }

            // 理论上不会出现的未知类型：保守按人工核实放行。
            String way = "人工放行";
            String message = "车辆类型未识别，已按人工核实放行";
            int logId = dao.insertAccess(plate, dir, gt, way, BigDecimal.ZERO, message, operator);
            return releaseResult(true, way, 0, message, logId);
        } catch (SQLException e) {
            log.error("车辆放行失败 plate={}", inputPlate, e);
            throw new BizException(500, "车辆放行处理失败");
        }
    }

    private Map<String, Object> releaseResult(boolean allowed, String way, int fee, String message, Integer logId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("allowed", allowed);
        m.put("way", way);
        m.put("fee", fee);
        m.put("message", message);
        m.put("logId", logId);
        return m;
    }

    // ==================== 统计 / 可放行车辆 / 业主下拉 ====================

    public Map<String, Object> stats() {
        String today = LocalDate.now().toString();
        try {
            Map<String, Object> spaces = dao.spaceCounts();
            Map<String, Object> vehicles = dao.vehicleCounts();
            Map<String, Object> access = dao.accessTodayStats(today);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("spaceTotal", spaces.get("total"));
            m.put("spaceBound", spaces.get("bound"));
            m.put("spaceFree", spaces.get("free"));
            m.put("vehicleTotal", vehicles.get("total"));
            // 即将到期：有效档案状态为“即将到期”，或 valid_until 落在今天起 30 天内（两者并集，避免状态与日期不一致时漏计）。
            m.put("expiring", vehicles.get("expiring"));
            m.put("expired", vehicles.get("expired"));
            m.put("blacklist", vehicles.get("blacklist"));
            m.put("accessToday", access.get("count"));
            m.put("feeToday", access.get("fee"));
            return m;
        } catch (SQLException e) {
            log.error("车辆统计查询失败", e);
            throw new BizException(500, "车辆统计加载失败");
        }
    }

    /** 门岗放行输入提示：排除黑名单后的车辆简表。 */
    public List<Map<String, Object>> gateOptions() {
        try {
            List<Map<String, Object>> all = dao.listGateVehicles();
            List<Map<String, Object>> out = new ArrayList<>();
            for (Map<String, Object> v : all) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", v.get("id"));
                m.put("plateNo", v.get("plateNo"));
                m.put("ownerName", v.get("ownerName"));
                m.put("type", v.get("type"));
                m.put("status", v.get("status"));
                m.put("validUntil", v.get("validUntil"));
                out.add(m);
            }
            return out;
        } catch (SQLException e) {
            log.error("可放行车辆查询失败", e);
            throw new BizException(500, "可放行车辆查询失败");
        }
    }

    public List<Map<String, Object>> owners(String keyword) {
        try {
            return dao.listOwnerOptions(hasText(keyword) ? keyword.trim() : null);
        } catch (SQLException e) {
            log.error("业主下拉查询失败", e);
            throw new BizException(500, "业主列表查询失败");
        }
    }

    // ==================== 工具 ====================

    private String deriveStatus(String type, String validUntil) {
        if (!"月租".equals(type) || validUntil == null) {
            return "正常";
        }
        try {
            LocalDate d = LocalDate.parse(validUntil);
            LocalDate today = LocalDate.now();
            if (d.isBefore(today)) {
                return "已过期";
            }
            if (!d.isAfter(today.plusDays(30))) {
                return "即将到期";
            }
            return "正常";
        } catch (Exception e) {
            return "正常";
        }
    }

    private String normalizeDirection(String direction) {
        String d = nvl(direction).trim();
        if ("入场".equals(d)) {
            d = "IN";
        } else if ("出场".equals(d)) {
            d = "OUT";
        }
        d = d.toUpperCase(Locale.ROOT);
        if (!"IN".equals(d) && !"OUT".equals(d)) {
            throw new BizException("通行方向只能为入场(IN)或出场(OUT)");
        }
        return d;
    }

    private String normalizePlateKey(String plateNo) {
        return nvl(plateNo).trim().replaceAll("[\\s·•．.\\-]", "").toUpperCase(Locale.ROOT);
    }

    private String cleanDisplayPlate(String plateNo) {
        if (plateNo == null) {
            return "";
        }
        String s = plateNo.trim().replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        s = s.replace('•', '·').replace('．', '·').replace('.', '·').replace('-', '·');
        return s;
    }

    private BigDecimal parseFee(String feeRaw) {
        BigDecimal fee;
        if (!hasText(feeRaw)) {
            fee = BigDecimal.ZERO;
        } else {
            try {
                fee = new BigDecimal(feeRaw.trim());
            } catch (Exception e) {
                throw new BizException("费用格式不正确");
            }
        }
        if (fee.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("费用不能为负数");
        }
        if (fee.compareTo(new BigDecimal("999999.99")) > 0) {
            throw new BizException("费用超出允许范围");
        }
        return fee.setScale(2, RoundingMode.HALF_UP);
    }

    private String parseDate(String value, String label) {
        try {
            return LocalDate.parse(value).toString();
        } catch (Exception e) {
            throw new BizException(label + "格式不正确，应为 yyyy-MM-dd");
        }
    }

    private String checkLength(String value, int max, String label) {
        String v = value == null ? "" : value;
        if (v.length() > max) {
            throw new BizException(label + "不能超过 " + max + " 个字符");
        }
        return v;
    }

    private int normalizeLimit(Integer limit, int def, int max) {
        if (limit == null || limit <= 0) {
            return def;
        }
        return Math.min(limit, max);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String nvl(String value) {
        return value == null ? "" : value;
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Integer toInt(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(String.valueOf(value));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
