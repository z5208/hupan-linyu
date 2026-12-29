package com.hupanlinyu.service;

import com.hupanlinyu.dao.SecurityDao;
import com.hupanlinyu.dao.VehicleDao;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Ctx;
import com.hupanlinyu.util.JsonUtil;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 保安业务：排班、巡逻点/巡逻记录、访客登记、事件上报、门岗工作台聚合。
 * 角色边界与状态流转在 Controller 与 Service 两层共同约束；当前操作人统一取 Ctx。
 */
public class SecurityService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SecurityService.class);

    private static final Set<String> SHIFT_KEYS = new HashSet<>(Arrays.asList("MORNING", "EVENING", "NIGHT"));
    private static final Set<String> PATROL_STATUS = new HashSet<>(Arrays.asList("正常", "异常"));
    private static final Set<String> PATROL_AREAS = new HashSet<>(Arrays.asList("A区", "B区", "C区", "全区"));
    private static final Set<String> VISITOR_STATUS = new HashSet<>(Arrays.asList("在访", "已离开", "已婉拒"));
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SecurityDao dao = new SecurityDao();
    private final VehicleDao vehicleDao = new VehicleDao();

    // ==================== 工作台 / 总览 ====================

    /** 保安管理页顶部统计（只返回约定字段）。 */
    public Map<String, Object> overview() {
        String today = LocalDate.now().toString();
        try {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("todayShifts", dao.listShifts(today, today).size());
            m.put("visitorsToday", dao.countVisitorsOn(today));
            m.put("visitorsIn", dao.countVisitorsByStatus("在访"));
            m.put("eventsPending", dao.countEventsByStatus(0));
            m.put("patrolsToday", dao.countPatrolsOn(today));
            m.put("patrolAbnormal", dao.countAbnormalPatrolsOn(today));
            m.put("todayPatrolShifts", dao.listPatrolShifts(today, today).size());
            return m;
        } catch (SQLException e) {
            log.error("保安总览统计失败", e);
            throw new BizException(500, "保安统计加载失败");
        }
    }

    /** 门岗工作台初始化聚合。 */
    public Map<String, Object> board() {
        String today = LocalDate.now().toString();
        String userName = nvl(Ctx.name());
        try {
            Map<String, Object> staff = dao.findStaffByUserId(Ctx.userId());
            List<Map<String, Object>> todayShifts = dao.listShifts(today, today);
            List<Map<String, Object>> myShifts = new ArrayList<>();
            for (Map<String, Object> s : todayShifts) {
                boolean mine;
                if (staff != null) {
                    mine = String.valueOf(staff.get("id")).equals(String.valueOf(s.get("staffId")))
                            || nvl(str(staff.get("name"))).equals(nvl(str(s.get("staffName"))));
                } else {
                    mine = !userName.isEmpty() && userName.equals(nvl(str(s.get("staffName"))));
                }
                if (mine) {
                    myShifts.add(s);
                }
            }

            // v8：今日巡逻排班 + 本人今日巡逻任务
            List<Map<String, Object>> todayPatrolShifts = dao.listPatrolShifts(today, today);
            List<Map<String, Object>> myPatrolShifts = new ArrayList<>();
            for (Map<String, Object> ps : todayPatrolShifts) {
                boolean minePatrol;
                if (staff != null) {
                    minePatrol = String.valueOf(staff.get("id")).equals(String.valueOf(ps.get("staffId")))
                            || nvl(str(staff.get("name"))).equals(nvl(str(ps.get("staffName"))));
                } else {
                    minePatrol = !userName.isEmpty() && userName.equals(nvl(str(ps.get("staffName"))));
                }
                if (minePatrol) {
                    myPatrolShifts.add(ps);
                }
            }

            List<Map<String, Object>> points = dao.listPoints();
            List<Map<String, Object>> visitorsIn = dao.listVisitors(null, "在访");
            List<Map<String, Object>> pendingEvents = dao.listEvents(0, null, null);
            List<Map<String, Object>> processingEvents = dao.listEvents(1, null, null);
            Map<String, Object> access = vehicleDao.accessTodayStats(today);
            int visitorsToday = dao.countVisitorsOn(today);
            int patrolsToday = dao.countPatrolsOn(today);
            int patrolAbnormal = dao.countAbnormalPatrolsOn(today);

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("today", today);
            m.put("now", LocalDateTime.now().format(DT));
            m.put("userName", userName);
            m.put("staffId", staff == null ? null : staff.get("id"));
            m.put("staffName", staff == null ? null : staff.get("name"));
            m.put("staffInfo", staff);
            m.put("todayShifts", todayShifts);
            m.put("myShifts", myShifts);
            m.put("points", points);
            m.put("todayPatrolShifts", todayPatrolShifts);
            m.put("myPatrolShifts", myPatrolShifts);
            m.put("visitorsIn", visitorsIn);
            m.put("pendingEvents", pendingEvents);
            m.put("processingEvents", processingEvents);
            m.put("visitorsToday", visitorsToday);
            m.put("visitorsInCount", visitorsIn.size());
            m.put("eventsPending", pendingEvents.size());
            m.put("eventsInProgress", processingEvents.size());
            m.put("patrolsToday", patrolsToday);
            m.put("patrolAbnormal", patrolAbnormal);
            m.put("vehicleAccessToday", access.get("count"));
            m.put("vehicleAccessInToday", access.get("inCount"));
            m.put("vehicleAccessOutToday", access.get("outCount"));
            m.put("feeToday", access.get("fee"));
            return m;
        } catch (SQLException e) {
            log.error("门岗工作台聚合查询失败", e);
            throw new BizException(500, "工作台数据加载失败");
        }
    }

    // ==================== 保安排班 ====================

    public List<Map<String, Object>> listShifts(String startDate, String endDate) {
        LocalDate start = LocalDate.now();
        LocalDate end;
        try {
            if (hasText(startDate)) {
                start = LocalDate.parse(startDate.trim());
            }
            if (hasText(endDate)) {
                end = LocalDate.parse(endDate.trim());
            } else {
                end = start.plusDays(6);
            }
        } catch (Exception e) {
            throw new BizException("日期格式不正确，应为 yyyy-MM-dd");
        }
        if (end.isBefore(start)) {
            throw new BizException("结束日期不能早于开始日期");
        }
        try {
            return dao.listShifts(start.toString(), end.toString());
        } catch (SQLException e) {
            log.error("排班查询失败", e);
            throw new BizException(500, "排班查询失败");
        }
    }

    public List<Map<String, Object>> staffList(String post) {
        try {
            return dao.listStaff(nvl(post));
        } catch (SQLException e) {
            log.error("保安人员查询失败", e);
            throw new BizException(500, "保安人员查询失败");
        }
    }

    public Map<String, Object> saveShift(Integer id, String date, String shift, Integer staffId,
                                         String staffName, String post, String phone) {
        Map<String, Object> existing = null;
        try {
            if (id != null && id > 0) {
                existing = dao.findShift(id);
                if (existing == null) {
                    throw new BizException(404, "排班记录不存在");
                }
            }
            String effDate = hasText(date) ? parseDate(date.trim(), "排班日期")
                    : existing == null ? null : str(existing.get("date"));
            if (!hasText(effDate)) {
                throw new BizException("请选择排班日期");
            }
            String effShift = hasText(shift) ? shift.trim().toUpperCase(Locale.ROOT)
                    : existing == null ? null : str(existing.get("shift"));
            if (!hasText(effShift) || !SHIFT_KEYS.contains(effShift)) {
                throw new BizException("班次必须为早班、晚班或夜班");
            }
            Integer effStaffId = staffId != null && staffId > 0 ? staffId
                    : existing == null ? null : toInt(existing.get("staffId"));
            if (effStaffId == null || effStaffId <= 0) {
                throw new BizException("请选择值班保安");
            }
            Map<String, Object> staff = dao.findStaffById(effStaffId);
            if (staff == null) {
                throw new BizException("保安人员不存在");
            }
            if (!"security".equals(str(staff.get("post")))) {
                throw new BizException("请选择保安岗位人员");
            }
            String effName = hasText(staffName) ? staffName.trim()
                    : hasText(str(staff.get("name"))) ? str(staff.get("name"))
                    : existing == null ? "" : nvl(str(existing.get("staffName")));
            String effPhone = hasText(phone) ? phone.trim()
                    : hasText(str(staff.get("phone"))) ? str(staff.get("phone"))
                    : existing == null ? "" : nvl(str(existing.get("phone")));
            String effPost = hasText(post) ? post.trim()
                    : existing == null ? "门岗" : nvl(str(existing.get("post")));
            checkLength(effName, 50, "保安姓名");
            checkLength(effPhone, 20, "联系电话");
            checkLength(effPost, 50, "值班岗位");

            int rowId;
            if (existing == null) {
                rowId = dao.insertShift(effDate, effShift, effStaffId, effName, effPost, effPhone);
            } else {
                rowId = (Integer) existing.get("id");
                dao.updateShift(rowId, effDate, effShift, effStaffId, effName, effPost, effPhone);
            }
            return dao.findShift(rowId);
        } catch (SQLException e) {
            log.error("保存排班失败", e);
            throw new BizException(500, "保存排班失败");
        }
    }

    public boolean deleteShift(int id) {
        try {
            Map<String, Object> existing = dao.findShift(id);
            if (existing == null) {
                throw new BizException(404, "排班记录不存在");
            }
            dao.deleteShift(id);
            return true;
        } catch (SQLException e) {
            log.error("删除排班失败 id={}", id, e);
            throw new BizException(500, "删除排班失败");
        }
    }

    // ==================== 巡逻人员排班（v8） ====================

    public List<Map<String, Object>> listPatrolShifts(String startDate, String endDate) {
        LocalDate start = LocalDate.now();
        LocalDate end;
        try {
            if (hasText(startDate)) {
                start = LocalDate.parse(startDate.trim());
            }
            if (hasText(endDate)) {
                end = LocalDate.parse(endDate.trim());
            } else {
                end = start.plusDays(6);
            }
        } catch (Exception e) {
            throw new BizException("日期格式不正确，应为 yyyy-MM-dd");
        }
        if (end.isBefore(start)) {
            throw new BizException("结束日期不能早于开始日期");
        }
        try {
            return dao.listPatrolShifts(start.toString(), end.toString());
        } catch (SQLException e) {
            log.error("巡逻排班查询失败", e);
            throw new BizException(500, "巡逻排班查询失败");
        }
    }

    public Map<String, Object> savePatrolShift(Integer id, String date, String shift, Integer staffId,
                                               String area, String note) {
        try {
            Map<String, Object> existing = null;
            if (id != null && id > 0) {
                existing = dao.findPatrolShift(id);
                if (existing == null) {
                    throw new BizException(404, "巡逻排班记录不存在");
                }
            }
            String effDate = hasText(date) ? parseDate(date.trim(), "巡逻日期")
                    : existing == null ? null : str(existing.get("date"));
            if (!hasText(effDate)) {
                throw new BizException("请选择巡逻日期");
            }
            String effShift = hasText(shift) ? shift.trim().toUpperCase(Locale.ROOT)
                    : existing == null ? null : str(existing.get("shift"));
            if (!hasText(effShift) || !SHIFT_KEYS.contains(effShift)) {
                throw new BizException("班次必须为早班、晚班或夜班");
            }
            Integer effStaffId = staffId != null && staffId > 0 ? staffId
                    : existing == null ? null : toInt(existing.get("staffId"));
            if (effStaffId == null || effStaffId <= 0) {
                throw new BizException("请选择巡逻保安");
            }
            Map<String, Object> staff = dao.findStaffById(effStaffId);
            if (staff == null) {
                throw new BizException("保安人员不存在");
            }
            if (!"security".equals(str(staff.get("post")))) {
                throw new BizException("请选择保安岗位人员");
            }
            String effArea = hasText(area) ? area.trim()
                    : existing == null ? "A区" : nvl(str(existing.get("area")));
            if (!PATROL_AREAS.contains(effArea)) {
                throw new BizException("巡逻区域必须为 A区、B区、C区 或 全区");
            }
            String effNote = note == null ? (existing == null ? "" : nvl(str(existing.get("note")))) : note.trim();
            checkLength(effNote, 200, "巡逻备注");
            String effName = str(staff.get("name"));
            String effPhone = str(staff.get("phone"));

            // 冲突校验：同一保安同一日期同一班次仅允许一条巡逻排班
            int selfId = existing == null ? 0 : toInt(existing.get("id"));
            for (Map<String, Object> row : dao.listPatrolShifts(effDate, effDate)) {
                if (effShift.equals(str(row.get("shift")))
                        && String.valueOf(effStaffId).equals(String.valueOf(row.get("staffId")))
                        && toInt(row.get("id")) != selfId) {
                    throw new BizException(409, "该保安当日该班次已有巡逻排班，请勿重复安排");
                }
            }

            int rowId;
            if (existing == null) {
                rowId = dao.insertPatrolShift(effDate, effShift, effStaffId, effName, effArea, effPhone, effNote);
            } else {
                rowId = selfId;
                dao.updatePatrolShift(rowId, effDate, effShift, effStaffId, effName, effArea, effPhone, effNote);
            }
            return dao.findPatrolShift(rowId);
        } catch (SQLException e) {
            log.error("保存巡逻排班失败", e);
            throw new BizException(500, "保存巡逻排班失败");
        }
    }

    public boolean deletePatrolShift(int id) {
        try {
            Map<String, Object> existing = dao.findPatrolShift(id);
            if (existing == null) {
                throw new BizException(404, "巡逻排班记录不存在");
            }
            dao.deletePatrolShift(id);
            return true;
        } catch (SQLException e) {
            log.error("删除巡逻排班失败 id={}", id, e);
            throw new BizException(500, "删除巡逻排班失败");
        }
    }

    // ==================== 巡逻点位 ====================

    public List<Map<String, Object>> listPoints() {
        try {
            return dao.listPoints();
        } catch (SQLException e) {
            log.error("巡逻点查询失败", e);
            throw new BizException(500, "巡逻点查询失败");
        }
    }

    public Map<String, Object> savePoint(Integer id, String name, String location, String area,
                                         Integer sortNo, Boolean enabled) {
        try {
            Map<String, Object> existing = null;
            if (id != null && id > 0) {
                existing = dao.findPoint(id);
                if (existing == null) {
                    throw new BizException(404, "巡逻点不存在");
                }
            }
            String effName = hasText(name) ? name.trim()
                    : existing == null ? null : str(existing.get("name"));
            if (!hasText(effName)) {
                throw new BizException("请填写巡逻点名称");
            }
            String effLocation = location == null ? existing == null ? "" : nvl(str(existing.get("location")))
                    : location.trim();
            String effArea = area == null ? existing == null ? "" : nvl(str(existing.get("area")))
                    : area.trim();
            int effSort = sortNo != null ? sortNo
                    : existing == null ? 0 : toIntOrDefault(existing.get("sortNo"), 0);
            boolean effEnabled = enabled != null ? enabled
                    : existing == null || Boolean.TRUE.equals(existing.get("enabled"));
            checkLength(effName, 60, "巡逻点名称");
            checkLength(effLocation, 120, "巡逻点位置");
            checkLength(effArea, 30, "所属区域");

            int rowId;
            if (existing == null) {
                rowId = dao.insertPoint(effName, effLocation, effArea, effSort, effEnabled);
            } else {
                rowId = (Integer) existing.get("id");
                dao.updatePoint(rowId, effName, effLocation, effArea, effSort, effEnabled);
            }
            return dao.findPoint(rowId);
        } catch (SQLException e) {
            log.error("保存巡逻点失败", e);
            throw new BizException(500, "保存巡逻点失败");
        }
    }

    public boolean deletePoint(int id) {
        try {
            Map<String, Object> existing = dao.findPoint(id);
            if (existing == null) {
                throw new BizException(404, "巡逻点不存在");
            }
            dao.deletePoint(id);
            return true;
        } catch (SQLException e) {
            log.error("删除巡逻点失败 id={}", id, e);
            throw new BizException(500, "删除巡逻点失败");
        }
    }

    // ==================== 巡逻记录 ====================

    public List<Map<String, Object>> listPatrol(String date, String status, Integer limit) {
        String dateValue = hasText(date) ? parseDate(date.trim(), "巡逻日期") : null;
        String st = hasText(status) ? status.trim() : null;
        if (st != null && !PATROL_STATUS.contains(st)) {
            throw new BizException("巡逻结果只能为正常或异常");
        }
        try {
            return dao.listPatrol(dateValue, st, normalizeLimit(limit, 30, 200));
        } catch (SQLException e) {
            log.error("巡逻记录查询失败", e);
            throw new BizException(500, "巡逻记录查询失败");
        }
    }

    public List<Map<String, Object>> myPatrol(Integer limit) {
        String userName = nvl(Ctx.name());
        try {
            Map<String, Object> staff = dao.findStaffByUserId(Ctx.userId());
            Integer staffId = staff == null ? null : toInt(staff.get("id"));
            return dao.listMyPatrol(Ctx.userId() == null ? 0 : Ctx.userId(), userName, staffId,
                    normalizeLimit(limit, 30, 200));
        } catch (SQLException e) {
            log.error("我的巡逻记录查询失败", e);
            throw new BizException(500, "我的巡逻记录查询失败");
        }
    }

    public Map<String, Object> savePatrol(Integer pointId, String status, String remark, List<String> photos) {
        if (pointId == null || pointId <= 0) {
            throw new BizException("请选择巡逻点");
        }
        String st = hasText(status) ? status.trim() : "";
        if (!PATROL_STATUS.contains(st)) {
            throw new BizException("巡逻结果只能为正常或异常");
        }
        String rm = checkLength(nvl(remark).trim(), 200, "备注");
        try {
            Map<String, Object> point = dao.findPoint(pointId);
            if (point == null) {
                throw new BizException(404, "巡逻点不存在");
            }
            if (!Boolean.TRUE.equals(point.get("enabled"))) {
                throw new BizException("该巡逻点已停用，无法打卡");
            }
            String userName = nvl(Ctx.name());
            int guardId = Ctx.userId() == null ? 0 : Ctx.userId();
            String photosJson = JsonUtil.gson().toJson(cleanPhotos(photos));
            int rowId = dao.insertPatrol(pointId, nvl(str(point.get("name"))), guardId, userName, st, rm, photosJson);
            return dao.findPatrol(rowId);
        } catch (SQLException e) {
            log.error("巡逻打卡失败", e);
            throw new BizException(500, "巡逻打卡失败");
        }
    }

    // ==================== 访客 ====================

    public List<Map<String, Object>> listVisitors(String keyword, String status) {
        String st = hasText(status) ? status.trim() : null;
        if (st != null && !VISITOR_STATUS.contains(st)) {
            throw new BizException("访客状态不正确");
        }
        try {
            return dao.listVisitors(hasText(keyword) ? keyword.trim() : null, st);
        } catch (SQLException e) {
            log.error("访客查询失败", e);
            throw new BizException(500, "访客记录查询失败");
        }
    }

    public Map<String, Object> saveVisitor(String visitorName, String phone, String reason, String ownerName,
                                           String ownerRoom, String plateNo, String remark) {
        String name = nvl(visitorName).trim();
        if (name.isEmpty()) {
            throw new BizException("请填写访客姓名");
        }
        checkLength(name, 50, "访客姓名");
        String ph = checkLength(nvl(phone).trim(), 20, "联系电话");
        String rs = checkLength(nvl(reason).trim(), 100, "来访事由");
        String on = checkLength(nvl(ownerName).trim(), 50, "受访业主");
        String room = checkLength(nvl(ownerRoom).trim(), 60, "受访房号");
        String plate = checkLength(cleanPlate(plateNo), 20, "车牌号");
        String rm = checkLength(nvl(remark).trim(), 200, "备注");
        String handler = nvl(Ctx.name());
        try {
            int rowId = dao.insertVisitor(name, ph, rs, on, room, plate, handler, rm);
            return dao.findVisitor(rowId);
        } catch (SQLException e) {
            log.error("访客登记失败", e);
            throw new BizException(500, "访客登记失败");
        }
    }

    public Map<String, Object> leaveVisitor(int id) {
        try {
            Map<String, Object> v = requireVisitor(id);
            String status = nvl(str(v.get("status")));
            if ("已离开".equals(status)) {
                if (v.get("leaveTime") == null) {
                    dao.markVisitorLeft(id);
                    return dao.findVisitor(id);
                }
                return v;
            }
            if (!"在访".equals(status)) {
                throw new BizException("当前访客状态不可办理离开");
            }
            dao.markVisitorLeft(id);
            return dao.findVisitor(id);
        } catch (SQLException e) {
            log.error("访客离开办理失败 id={}", id, e);
            throw new BizException(500, "办理离开失败");
        }
    }

    public Map<String, Object> refuseVisitor(int id) {
        try {
            Map<String, Object> v = requireVisitor(id);
            String status = nvl(str(v.get("status")));
            if ("已婉拒".equals(status)) {
                return v;
            }
            if (!"在访".equals(status)) {
                throw new BizException("当前访客状态不可办理婉拒");
            }
            dao.markVisitorRefused(id);
            return dao.findVisitor(id);
        } catch (SQLException e) {
            log.error("访客婉拒办理失败 id={}", id, e);
            throw new BizException(500, "办理婉拒失败");
        }
    }

    public boolean deleteVisitor(int id) {
        try {
            requireVisitor(id);
            dao.deleteVisitor(id);
            return true;
        } catch (SQLException e) {
            log.error("删除访客失败 id={}", id, e);
            throw new BizException(500, "删除访客失败");
        }
    }

    private Map<String, Object> requireVisitor(int id) throws SQLException {
        if (id <= 0) {
            throw new BizException("访客记录不存在");
        }
        Map<String, Object> v = dao.findVisitor(id);
        if (v == null) {
            throw new BizException(404, "访客记录不存在");
        }
        return v;
    }

    // ==================== 事件 ====================

    public List<Map<String, Object>> listEvents(Integer status, String level, String keyword) {
        if (status != null && (status < 0 || status > 2)) {
            throw new BizException("事件状态不正确");
        }
        String lv = hasText(level) ? level.trim() : null;
        if (lv != null && !"一般".equals(lv) && !"紧急".equals(lv)) {
            throw new BizException("事件等级只能为一般或紧急");
        }
        try {
            return dao.listEvents(status, lv, hasText(keyword) ? keyword.trim() : null);
        } catch (SQLException e) {
            log.error("事件查询失败", e);
            throw new BizException(500, "事件记录查询失败");
        }
    }

    public Map<String, Object> saveEvent(String title, String type, String level, String location,
                                         String description, List<String> photos) {
        String tt = nvl(title).trim();
        if (tt.isEmpty()) {
            throw new BizException("请填写事件标题");
        }
        checkLength(tt, 100, "事件标题");
        String tp = nvl(type).trim();
        if (tp.isEmpty()) {
            tp = "其他";
        }
        checkLength(tp, 20, "事件类型");
        String lv = nvl(level).trim();
        if (lv.isEmpty()) {
            lv = "一般";
        }
        if (!"一般".equals(lv) && !"紧急".equals(lv)) {
            throw new BizException("事件等级只能为一般或紧急");
        }
        String loc = checkLength(nvl(location).trim(), 120, "事发位置");
        String desc = checkLength(nvl(description).trim(), 500, "事件描述");
        String reporter = nvl(Ctx.name());
        String photosJson = JsonUtil.gson().toJson(cleanPhotos(photos));
        try {
            int rowId = dao.insertEvent(tt, tp, lv, loc, desc, reporter, photosJson);
            return dao.findEvent(rowId);
        } catch (SQLException e) {
            log.error("事件上报失败", e);
            throw new BizException(500, "事件上报失败");
        }
    }

    /**
     * 处置事件：默认直接办结（status=2）；传 status=1 表示标记处理中。
     * 办结必须填写处置结果；处理中也记录受理人、结果与受理时间。
     */
    public Map<String, Object> handleEvent(int id, String result, Integer status) {
        if (id <= 0) {
            throw new BizException("事件记录不存在");
        }
        int target = status == null ? 2 : status;
        if (target != 1 && target != 2) {
            throw new BizException("处置状态只能为处理中或已处置");
        }
        String rs = checkLength(nvl(result).trim(), 300, "处置结果");
        if (target == 2 && rs.isEmpty()) {
            throw new BizException("请填写处置结果");
        }
        String handler = nvl(Ctx.name());
        try {
            Map<String, Object> event = dao.findEvent(id);
            if (event == null) {
                throw new BizException(404, "事件记录不存在");
            }
            int oldStatus = toIntOrDefault(event.get("status"), 0);
            if (oldStatus == 2) {
                throw new BizException("该事件已处置完成");
            }
            dao.handleEvent(id, target, handler, rs);
            return dao.findEvent(id);
        } catch (SQLException e) {
            log.error("事件处置失败 id={}", id, e);
            throw new BizException(500, "事件处置失败");
        }
    }

    public boolean deleteEvent(int id) {
        try {
            if (id <= 0) {
                throw new BizException("事件记录不存在");
            }
            Map<String, Object> event = dao.findEvent(id);
            if (event == null) {
                throw new BizException(404, "事件记录不存在");
            }
            dao.deleteEvent(id);
            return true;
        } catch (SQLException e) {
            log.error("删除事件失败 id={}", id, e);
            throw new BizException(500, "删除事件失败");
        }
    }

    // ==================== 工具 ====================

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

    private List<String> cleanPhotos(List<String> photos) {
        List<String> out = new ArrayList<>();
        if (photos == null) {
            return out;
        }
        for (String p : photos) {
            if (p != null && !p.trim().isEmpty()) {
                String v = p.trim();
                if (v.length() > 500) {
                    v = v.substring(0, 500);
                }
                out.add(v);
                if (out.size() >= 20) {
                    break;
                }
            }
        }
        return out;
    }

    private String cleanPlate(String plateNo) {
        if (plateNo == null) {
            return "";
        }
        return plateNo.trim().replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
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

    private static int toIntOrDefault(Object value, int def) {
        Integer v = toInt(value);
        return v == null ? def : v;
    }
}
