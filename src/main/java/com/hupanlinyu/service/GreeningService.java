package com.hupanlinyu.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hupanlinyu.dao.GreeningDao;
import com.hupanlinyu.model.User;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Ctx;
import com.hupanlinyu.util.DBUtil;
import com.hupanlinyu.util.JsonUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 绿化养护业务：区域台账维护、养护任务派发/执行、打卡记录、个人养护台与统计。
 * 状态：greening_task.status 0 待执行 / 1 进行中 / 2 已完成；超期 = 未完成且 plan_date 早于今天。
 */
public class GreeningService {

    private static final Set<String> AREA_STATUS = new HashSet<>(Arrays.asList("良好", "一般", "需养护"));
    private static final Set<String> TASK_TYPES = new HashSet<>(Arrays.asList("修剪", "施肥", "浇水", "病虫害", "补种"));
    private static final Set<String> RESULTS = new HashSet<>(Arrays.asList("完成", "异常"));
    private static final BigDecimal AREA_MAX = new BigDecimal("9999999.9");
    private static final BigDecimal AREA_MIN = BigDecimal.ZERO;

    private final GreeningDao dao = new GreeningDao();

    // ==================== 统计 ====================

    public Map<String, Object> overview() {
        try {
            return dao.overviewStats();
        } catch (SQLException e) {
            throw new BizException(500, "养护统计加载失败");
        }
    }

    // ==================== 绿化区域台账 ====================

    public List<Map<String, Object>> listAreas(String keyword) {
        try {
            return dao.listAreas(trimToNull(keyword));
        } catch (SQLException e) {
            throw new BizException(500, "绿化区域查询失败");
        }
    }

    public Map<String, Object> saveArea(JsonObject body) {
        try {
            int id = toInt(body, "id", 0);
            Map<String, Object> old = null;
            if (id > 0) {
                old = dao.findAreaById(id);
                if (old == null) {
                    throw new BizException(404, "绿化区域不存在");
                }
            }
            String name = text(body, "name", old == null ? "" : asStr(old.get("name")));
            if (name.isEmpty()) {
                throw new BizException("请填写绿化区域名称");
            }
            if (name.length() > 80) {
                throw new BizException("区域名称不能超过 80 个字");
            }
            String location = text(body, "location", old == null ? "" : asStr(old.get("location")));
            if (location.length() > 120) {
                throw new BizException("位置描述不能超过 120 个字");
            }
            BigDecimal defArea = old == null ? BigDecimal.ZERO : BigDecimal.valueOf(asDouble(old.get("areaSqm")));
            BigDecimal areaSqm = decimal(body, "areaSqm", defArea, "绿地面积", AREA_MIN, AREA_MAX, 1);
            String plantType = text(body, "plantType", old == null ? "" : asStr(old.get("plantType")));
            if (plantType.length() > 100) {
                throw new BizException("植物种类不能超过 100 个字");
            }
            String managerName = text(body, "managerName", old == null ? "" : asStr(old.get("managerName")));
            if (managerName.length() > 50) {
                throw new BizException("责任人不能超过 50 个字");
            }
            String status = text(body, "status", old == null ? "良好" : asStr(old.get("status")));
            if (!AREA_STATUS.contains(status)) {
                throw new BizException("区域状态只能是：良好 / 一般 / 需养护");
            }

            Map<String, Object> result = new LinkedHashMap<>();
            if (id > 0) {
                dao.updateArea(id, name, location, areaSqm, plantType, managerName, status);
                result.put("id", id);
                result.put("message", "绿化区域已保存");
            } else {
                int newId = dao.insertArea(name, location, areaSqm, plantType, managerName, status);
                result.put("id", newId);
                result.put("message", "绿化区域已新增");
            }
            return result;
        } catch (SQLException e) {
            throw new BizException(500, "保存绿化区域失败");
        }
    }

    public String deleteArea(int id) {
        try {
            if (id <= 0) {
                throw new BizException("缺少绿化区域编号");
            }
            Map<String, Object> old = dao.findAreaById(id);
            if (old == null) {
                throw new BizException(404, "绿化区域不存在");
            }
            dao.deleteArea(id);
            return "绿化区域已删除";
        } catch (SQLException e) {
            throw new BizException(500, "删除绿化区域失败");
        }
    }

    // ==================== 养护任务 ====================

    public List<Map<String, Object>> listTasks(String status, String date, String keyword) {
        Integer st = parseStatus(status);
        String d = trimToNull(date);
        if (d != null) {
            try {
                d = LocalDate.parse(d).toString();
            } catch (Exception e) {
                throw new BizException("日期格式不正确，应为 yyyy-MM-dd");
            }
        }
        try {
            List<Map<String, Object>> rows = dao.listTasks(st, d, trimToNull(keyword), null, null);
            LocalDate today = LocalDate.now();
            for (Map<String, Object> row : rows) {
                decorateTask(row, today);
            }
            return rows;
        } catch (SQLException e) {
            throw new BizException(500, "养护任务查询失败");
        }
    }

    public Map<String, Object> saveTask(JsonObject body) {
        try {
            int id = toInt(body, "id", 0);
            Map<String, Object> old = null;
            if (id > 0) {
                old = dao.findTaskById(id);
                if (old == null) {
                    throw new BizException(404, "养护任务不存在");
                }
            }
            Map<String, Object> t = new LinkedHashMap<>();

            String title = text(body, "title", old == null ? "" : asStr(old.get("title")));
            if (title.isEmpty()) {
                throw new BizException("请填写任务标题");
            }
            if (title.length() > 120) {
                throw new BizException("任务标题不能超过 120 个字");
            }
            t.put("title", title);

            // 区域：areaId 优先（回填台账名称）；未传 areaId 时既可用旧值也可直接传 areaName
            Object oldAreaId = old == null ? null : old.get("areaId");
            String areaName = old == null ? "" : asStr(old.get("areaName"));
            Integer areaId = oldAreaId == null ? null : ((Number) oldAreaId).intValue();
            if (has(body, "areaId")) {
                int aid = toInt(body, "areaId", 0);
                if (aid > 0) {
                    Map<String, Object> area = dao.findAreaById(aid);
                    if (area == null) {
                        throw new BizException("绿化区域不存在，请重新选择");
                    }
                    areaId = aid;
                    areaName = asStr(area.get("name"));
                } else {
                    areaId = null;
                    areaName = text(body, "areaName", "");
                }
            } else if (has(body, "areaName")) {
                areaName = text(body, "areaName", areaName);
            }
            if (areaName.length() > 80) {
                throw new BizException("区域名称不能超过 80 个字");
            }
            t.put("areaId", areaId);
            t.put("areaName", areaName);

            String type = text(body, "type", old == null ? "浇水" : asStr(old.get("type")));
            if (type.isEmpty()) {
                type = "浇水";
            }
            if (!TASK_TYPES.contains(type)) {
                throw new BizException("任务类型只能是：修剪 / 施肥 / 浇水 / 病虫害 / 补种");
            }
            t.put("type", type);

            String oldPlanDate = old == null ? null : (String) old.get("planDate");
            t.put("planDate", dateVal(body, "planDate", oldPlanDate, "计划日期"));

            // 责任人：assigneeId 优先（回填 staff 姓名）；也允许只传 assigneeName
            Object oldAssigneeId = old == null ? null : old.get("assigneeId");
            String assigneeName = old == null ? "" : asStr(old.get("assigneeName"));
            Integer assigneeId = oldAssigneeId == null ? null : ((Number) oldAssigneeId).intValue();
            if (has(body, "assigneeId")) {
                int sid = toInt(body, "assigneeId", 0);
                if (sid > 0) {
                    Map<String, Object> staff = dao.findStaffById(sid);
                    if (staff == null) {
                        throw new BizException("责任人不存在，请重新选择");
                    }
                    assigneeId = sid;
                    assigneeName = asStr(staff.get("name"));
                } else {
                    assigneeId = null;
                    assigneeName = text(body, "assigneeName", "");
                }
            } else if (has(body, "assigneeName")) {
                assigneeName = text(body, "assigneeName", assigneeName);
            }
            if (assigneeName.length() > 50) {
                throw new BizException("责任人姓名不能超过 50 个字");
            }
            t.put("assigneeId", assigneeId);
            t.put("assigneeName", assigneeName);

            int status = old == null ? 0 : asInt(old.get("status"), 0);
            if (has(body, "status")) {
                status = toInt(body, "status", -1);
                if (status < 0 || status > 2) {
                    throw new BizException("任务状态只能是 0 待执行 / 1 进行中 / 2 已完成");
                }
            }
            t.put("status", status);

            String cycle = text(body, "cycle", old == null ? "" : asStr(old.get("cycle")));
            if (cycle.length() > 30) {
                throw new BizException("养护周期不能超过 30 个字");
            }
            t.put("cycle", cycle);

            String remark = text(body, "remark", old == null ? "" : asStr(old.get("remark")));
            if (remark.length() > 200) {
                throw new BizException("任务备注不能超过 200 个字");
            }
            t.put("remark", remark);

            Map<String, Object> result = new LinkedHashMap<>();
            if (id > 0) {
                t.put("id", id);
                dao.updateTask(t);
                result.put("id", id);
                result.put("message", "养护任务已保存");
            } else {
                t.put("communityId", Ctx.communityId());
                int newId = dao.insertTask(t);
                result.put("id", newId);
                result.put("message", "养护任务已新增");
            }
            return result;
        } catch (SQLException e) {
            throw new BizException(500, "保存养护任务失败");
        }
    }

    /** 开始执行：0 → 1；已完成不可回退；已在进行中幂等返回 */
    public String startTask(int id) {
        try {
            if (id <= 0) {
                throw new BizException("缺少任务编号");
            }
            Map<String, Object> task = dao.findTaskById(id);
            if (task == null) {
                throw new BizException(404, "养护任务不存在");
            }
            int status = asInt(task.get("status"), 0);
            if (status == 2) {
                throw new BizException(409, "任务已完成，无法重新开始执行");
            }
            if (status == 1) {
                return "任务已在进行中";
            }
            dao.updateTaskStatus(id, 1);
            return "任务已开始执行";
        } catch (SQLException e) {
            throw new BizException(500, "开始养护任务失败");
        }
    }

    public String deleteTask(int id) {
        try {
            if (id <= 0) {
                throw new BizException("缺少任务编号");
            }
            Map<String, Object> task = dao.findTaskById(id);
            if (task == null) {
                throw new BizException(404, "养护任务不存在");
            }
            dao.deleteTask(id);
            return "养护任务已删除";
        } catch (SQLException e) {
            throw new BizException(500, "删除养护任务失败");
        }
    }

    // ==================== 养护记录 ====================

    public List<Map<String, Object>> listRecords(Integer taskId, int limit) {
        int lim = limit <= 0 ? 30 : Math.min(limit, 200);
        try {
            List<Map<String, Object>> rows = dao.listRecords(
                    taskId != null && taskId > 0 ? taskId : null, null, null, lim);
            for (Map<String, Object> row : rows) {
                normalizeRecord(row);
            }
            return rows;
        } catch (SQLException e) {
            throw new BizException(500, "养护记录查询失败");
        }
    }

    /**
     * 完成打卡：插入 greening_record 并将任务状态置为 2（同一事务）。
     * 执行人：greening 角色取 staff.user_id 对应档案（id/name），logistics/sysadmin 取当前账号。
     */
    public Map<String, Object> saveRecord(JsonObject body, User user) {
        if (user == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        try {
            int taskId = toInt(body, "taskId", 0);
            if (taskId <= 0) {
                throw new BizException("请选择要打卡的养护任务");
            }
            Map<String, Object> task = dao.findTaskById(taskId);
            if (task == null) {
                throw new BizException(404, "养护任务不存在");
            }
            String result = text(body, "result", "");
            if (!RESULTS.contains(result)) {
                throw new BizException("请选择打卡结果：完成 / 异常");
            }
            String remark = text(body, "remark", "");
            if (remark.length() > 300) {
                throw new BizException("打卡备注不能超过 300 个字");
            }
            List<String> photos = readPhotos(body);
            if (photos.size() > 20) {
                throw new BizException("养护照片最多上传 20 张");
            }
            int status = asInt(task.get("status"), 0);
            if (status == 2 && dao.countRecordsByTask(taskId) > 0) {
                throw new BizException(409, "该任务已完成打卡，请勿重复提交");
            }

            Integer executorId = user.id;
            String executorName = user.name == null ? "" : user.name;
            if ("greening".equals(user.role)) {
                Map<String, Object> staff = dao.findStaffByUserId(user.id);
                if (staff != null) {
                    executorId = asInt(staff.get("id"), user.id);
                    executorName = asStr(staff.get("name"));
                }
            }
            String photosJson = JsonUtil.gson().toJson(photos);
            int communityId = asInt(task.get("communityId"), Ctx.communityId());

            DBUtil.beginTx();
            try {
                int recordId = dao.insertRecord(taskId, asStr(task.get("title")), executorId, executorName,
                        result, remark, photosJson, communityId);
                dao.updateTaskStatus(taskId, 2);
                DBUtil.commitTx();
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("message", "养护打卡成功，记录已保存");
                out.put("id", recordId);
                return out;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            throw new BizException(500, "保存养护记录失败");
        }
    }

    // ==================== 我的养护台 ====================

    /**
     * 当前登录人的养护台数据。
     * greening：该 staff 的任务 + 本人最近记录；logistics/sysadmin：全部任务 + 最近记录。
     * 返回 tasks（含 overdue/today 标记）、records、todayCount（今日未完成）、pendingCount（待执行）、
     * doingCount、doneCount、overdueCount。
     */
    public Map<String, Object> my(User user) {
        if (user == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        try {
            boolean greening = "greening".equals(user.role);
            Integer assigneeId = null;
            String assigneeName = null;
            if (greening) {
                Map<String, Object> staff = dao.findStaffByUserId(user.id);
                if (staff != null) {
                    assigneeId = asInt(staff.get("id"), user.id);
                    assigneeName = asStr(staff.get("name"));
                } else {
                    assigneeId = user.id;
                    assigneeName = user.name == null ? "" : user.name;
                }
            }
            List<Map<String, Object>> tasks = dao.listTasks(null, null, null, assigneeId, assigneeName);
            LocalDate today = LocalDate.now();
            int todayCount = 0;
            int pendingCount = 0;
            int doingCount = 0;
            int doneCount = 0;
            int overdueCount = 0;
            for (Map<String, Object> t : tasks) {
                decorateTask(t, today);
                int st = asInt(t.get("status"), 0);
                if (st == 0) {
                    pendingCount++;
                } else if (st == 1) {
                    doingCount++;
                } else if (st == 2) {
                    doneCount++;
                }
                if (Boolean.TRUE.equals(t.get("overdue"))) {
                    overdueCount++;
                }
                if (Boolean.TRUE.equals(t.get("today")) && st != 2) {
                    todayCount++;
                }
            }
            List<Map<String, Object>> records = greening
                    ? dao.listRecords(null, assigneeId, assigneeName, 20)
                    : dao.listRecords(null, null, null, 20);
            for (Map<String, Object> r : records) {
                normalizeRecord(r);
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("tasks", tasks);
            out.put("records", records);
            out.put("todayCount", todayCount);
            out.put("pendingCount", pendingCount);
            out.put("doingCount", doingCount);
            out.put("doneCount", doneCount);
            out.put("overdueCount", overdueCount);
            if (greening) {
                Map<String, Object> staffInfo = new LinkedHashMap<>();
                staffInfo.put("id", assigneeId);
                staffInfo.put("name", assigneeName);
                out.put("staff", staffInfo);
            }
            return out;
        } catch (SQLException e) {
            throw new BizException(500, "养护台数据加载失败");
        }
    }

    // ==================== 员工下拉 ====================

    public List<Map<String, Object>> listStaff(String post) {
        try {
            return dao.listStaff(trimToNull(post));
        } catch (SQLException e) {
            throw new BizException(500, "员工列表查询失败");
        }
    }

    // ==================== 私有工具 ====================

    /** 给任务行补充 overdue / overdueDays / today 派生字段 */
    private void decorateTask(Map<String, Object> t, LocalDate today) {
        String planDate = asStr(t.get("planDate"));
        int status = asInt(t.get("status"), 0);
        boolean overdue = false;
        int overdueDays = 0;
        if (!planDate.isEmpty() && status != 2) {
            try {
                LocalDate pd = LocalDate.parse(planDate);
                if (pd.isBefore(today)) {
                    overdue = true;
                    overdueDays = (int) ChronoUnit.DAYS.between(pd, today);
                }
            } catch (Exception ignored) {
                // 脏日期不影响列表返回
            }
        }
        t.put("overdue", overdue);
        t.put("overdueDays", overdueDays);
        t.put("today", planDate.equals(today.toString()));
    }

    /** 把 greening_record.photos 的 JSON 字符串转为字符串数组 */
    private void normalizeRecord(Map<String, Object> r) {
        List<String> list = new ArrayList<>();
        Object raw = r.get("photos");
        if (raw != null) {
            String s = String.valueOf(raw).trim();
            if (!s.isEmpty()) {
                try {
                    JsonElement el = JsonUtil.gson().fromJson(s, JsonElement.class);
                    if (el != null && el.isJsonArray()) {
                        for (JsonElement item : el.getAsJsonArray()) {
                            if (item == null || item.isJsonNull()) {
                                continue;
                            }
                            if (item.isJsonPrimitive()) {
                                String u = item.getAsString();
                                if (u != null && !u.trim().isEmpty()) {
                                    list.add(u.trim());
                                }
                            } else if (item.isJsonObject()) {
                                JsonElement u = item.getAsJsonObject().get("url");
                                if (u != null && !u.isJsonNull()) {
                                    String url = u.getAsString();
                                    if (url != null && !url.trim().isEmpty()) {
                                        list.add(url.trim());
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception ignored) {
                    // 非 JSON 数组按空照片处理
                }
            }
        }
        r.put("photos", list);
    }

    /** 解析 record/save 的 photos：兼容 ["url"] 与 [{url:'...'}] */
    private List<String> readPhotos(JsonObject body) {
        List<String> out = new ArrayList<>();
        if (body == null || !body.has("photos") || body.get("photos").isJsonNull()) {
            return out;
        }
        try {
            JsonElement el = body.get("photos");
            if (el.isJsonArray()) {
                for (JsonElement item : el.getAsJsonArray()) {
                    if (item == null || item.isJsonNull()) {
                        continue;
                    }
                    String url = null;
                    if (item.isJsonPrimitive()) {
                        url = item.getAsString();
                    } else if (item.isJsonObject()) {
                        JsonElement u = item.getAsJsonObject().get("url");
                        if (u != null && !u.isJsonNull()) {
                            url = u.getAsString();
                        }
                    }
                    if (url != null && !url.trim().isEmpty()) {
                        out.add(url.trim());
                    }
                }
            } else if (el.isJsonPrimitive()) {
                String url = el.getAsString();
                if (url != null && !url.trim().isEmpty()) {
                    out.add(url.trim());
                }
            }
        } catch (Exception ignored) {
            // 忽略格式异常，按无照片处理
        }
        return out;
    }

    private Integer parseStatus(String status) {
        String s = trimToNull(status);
        if (s == null) {
            return null;
        }
        try {
            int v = Integer.parseInt(s);
            if (v < 0 || v > 2) {
                throw new BizException("任务状态参数不合法");
            }
            return v;
        } catch (NumberFormatException e) {
            throw new BizException("任务状态参数不合法");
        }
    }

    /** 读取面积等小数字段：未传/空串沿用默认值；传值则校验范围并按 scale 四舍五入 */
    private static BigDecimal decimal(JsonObject o, String key, BigDecimal def, String label,
                                      BigDecimal min, BigDecimal max, int scale) {
        if (!has(o, key)) {
            return def;
        }
        String s = o.get(key).getAsString();
        if (s == null || s.trim().isEmpty()) {
            return def;
        }
        BigDecimal v;
        try {
            v = new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            throw new BizException(label + "格式不正确");
        }
        if (v.compareTo(min) < 0) {
            throw new BizException(label + "不能小于 " + min.toPlainString());
        }
        if (v.compareTo(max) > 0) {
            throw new BizException(label + "不能超过 " + max.toPlainString());
        }
        return v.setScale(scale, RoundingMode.HALF_UP);
    }

    private static String dateVal(JsonObject o, String key, String def, String label) {
        if (!has(o, key)) {
            return def;
        }
        String v = o.get(key).getAsString();
        if (v == null || v.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(v.trim()).toString();
        } catch (Exception e) {
            throw new BizException(label + "格式不正确，应为 yyyy-MM-dd");
        }
    }

    private static boolean has(JsonObject o, String key) {
        return o != null && o.has(key) && !o.get(key).isJsonNull();
    }

    /** 读取文本字段：未传/null 用默认值；传空串表示清空 */
    private static String text(JsonObject o, String key, String def) {
        if (!has(o, key)) {
            return def;
        }
        String v = o.get(key).getAsString();
        return v == null ? def : v.trim();
    }

    private static int toInt(JsonObject o, String key, int def) {
        if (!has(o, key)) {
            return def;
        }
        try {
            return o.get(key).getAsInt();
        } catch (Exception e) {
            return def;
        }
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static String asStr(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private static int asInt(Object v, int def) {
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception e) {
            return def;
        }
    }

    private static double asDouble(Object v) {
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(v));
        } catch (Exception e) {
            return 0d;
        }
    }
}
