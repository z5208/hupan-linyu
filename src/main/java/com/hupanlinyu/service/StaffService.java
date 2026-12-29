package com.hupanlinyu.service;

import com.hupanlinyu.dao.ScheduleDao;
import com.hupanlinyu.dao.StaffDao;
import com.hupanlinyu.model.Schedule;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Ctx;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工作人员档案（v5）：维修人员 + 保安 / 绿化 / 设备 等全部岗位，
 * 含证书（到期提醒）、排班、在工/工作量、评分等档案统计。
 */
public class StaffService {

    private final StaffDao dao = new StaffDao();
    private final ScheduleDao scheduleDao = new ScheduleDao();

    private static final String[] SHIFT_NAMES = {"MORNING", "EVENING", "NIGHT"};

    /** 岗位名称（用于展示） */
    public static String postLabel(String post) {
        if ("worker".equals(post)) return "维修人员";
        if ("security".equals(post)) return "保安";
        if ("greening".equals(post)) return "绿化养护员";
        if ("equipment".equals(post)) return "设备管理员";
        return post == null ? "" : post;
    }

    private String shiftName(String shift) {
        if ("MORNING".equals(shift)) return "早班";
        if ("EVENING".equals(shift)) return "晚班";
        if ("NIGHT".equals(shift)) return "夜班";
        return shift == null ? "" : shift;
    }

    private String shiftTime(String shift) {
        if ("MORNING".equals(shift)) return "08:00-16:00";
        if ("EVENING".equals(shift)) return "16:00-00:00";
        if ("NIGHT".equals(shift)) return "00:00-08:00";
        return "";
    }

    /** 证书附加到期信息：daysLeft / status（valid / expiring / expired） */
    private List<Map<String, Object>> decorateCerts(List<Map<String, Object>> certs) {
        LocalDate today = LocalDate.now();
        for (Map<String, Object> c : certs) {
            String expire = (String) c.get("expireDate");
            Long days = null;
            if (expire != null && expire.length() >= 10) {
                try {
                    LocalDate d = LocalDate.parse(expire.substring(0, 10));
                    days = ChronoUnit.DAYS.between(today, d);
                } catch (Exception ignored) { }
            }
            c.put("daysLeft", days);
            String st = "valid";
            if (days != null) {
                if (days < 0) st = "expired";
                else if (days <= 30) st = "expiring";
            }
            c.put("expireStatus", st);
            c.put("expireStatusLabel", "expired".equals(st) ? "已过期" : "expiring".equals(st) ? "即将到期" : "有效");
        }
        return certs;
    }

    /** 档案列表：维修人员 + 其他岗位，合并并按岗位排序 */
    public List<Map<String, Object>> list(String post, String keyword) {
        try {
            List<Map<String, Object>> list = new ArrayList<>();
            boolean wantWorker = post == null || post.isEmpty() || "worker".equals(post);
            if (wantWorker) {
                for (Map<String, Object> w : dao.listWorkers(keyword)) {
                    List<Map<String, Object>> certs = dao.certs("worker", ((Number) w.get("id")).intValue());
                    decorateCerts(certs);
                    w.put("certCount", certs.size());
                    w.put("certWarning", certs.stream().filter(c -> !"valid".equals(c.get("expireStatus"))).count());
                    w.put("postLabel", postLabel("worker"));
                    w.put("inHand", dao.inHandCount(((Number) w.get("id")).intValue()));
                    w.put("doneThisMonth", dao.doneThisMonth(((Number) w.get("id")).intValue()));
                    list.add(w);
                }
            }
            if (post == null || post.isEmpty() || !"worker".equals(post)) {
                for (Map<String, Object> st : dao.listOtherStaff(post, keyword)) {
                    String p = (String) st.get("post");
                    List<Map<String, Object>> certs = dao.certs(p, ((Number) st.get("id")).intValue());
                    decorateCerts(certs);
                    st.put("certCount", certs.size());
                    st.put("certWarning", certs.stream().filter(c -> !"valid".equals(c.get("expireStatus"))).count());
                    st.put("postLabel", postLabel(p));
                    list.add(st);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new BizException(500, "人员档案查询失败");
        }
    }

    /** 档案详情：基础信息 + 证书 + 排班 + 统计 */
    public Map<String, Object> detail(String type, int id) {
        try {
            Map<String, Object> profile;
            if (type == null || type.isEmpty() || "worker".equals(type)) {
                profile = dao.findWorker(id);
                type = "worker";
            } else {
                profile = dao.findOtherStaff(id);
            }
            if (profile == null) {
                throw new BizException(404, "人员档案不存在");
            }
            profile.put("postLabel", postLabel((String) profile.get("post")));
            String staffType = (String) profile.get("post");
            List<Map<String, Object>> certs = decorateCerts(dao.certs(staffType, id));
            Map<String, Object> stats = new LinkedHashMap<>();
            List<Map<String, Object>> schedule = new ArrayList<>();
            List<Map<String, Object>> works = new ArrayList<>();

            if ("worker".equals(staffType)) {
                stats.put("inHand", dao.inHandCount(id));
                stats.put("doneThisMonth", dao.doneThisMonth(id));
                double avg = dao.avgScore(id);
                stats.put("avgScore", Math.round(avg * 10) / 10.0);
                stats.put("shiftsThisMonth", dao.shiftsThisMonth(id));
                // 今日班次
                List<Map<String, Object>> todayShifts = dao.todayShifts(id);
                stats.put("todayShifts", todayShifts.size());
                // 近 7 天排班
                LocalDate today = LocalDate.now();
                for (int i = 0; i < 7; i++) {
                    String date = today.plusDays(i).toString();
                    for (Schedule s : scheduleDao.dutyByDate(date)) {
                        if (s.workerId != null && s.workerId == id) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            row.put("date", date);
                            row.put("shift", s.shift);
                            row.put("shiftLabel", shiftName(s.shift));
                            row.put("shiftTime", shiftTime(s.shift));
                            schedule.add(row);
                        }
                    }
                }
                stats.put("onDutyToday", !todayShifts.isEmpty());
            } else if ("security".equals(staffType)) {
                stats.put("shiftsToday", dao.securityShiftsToday(id));
                stats.put("shiftsThisMonth", dao.securityShiftsThisMonth(id));
                for (Map<String, Object> r : dao.securityShifts(id)) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("date", r.get("date"));
                    row.put("shift", r.get("shift"));
                    row.put("shiftLabel", shiftName((String) r.get("shift")));
                    row.put("shiftTime", shiftTime((String) r.get("shift")));
                    row.put("post", r.get("post"));
                    schedule.add(row);
                }
            } else if ("greening".equals(staffType)) {
                stats.put("pendingTasks", dao.greeningPending(id));
                stats.put("doneThisMonth", dao.greeningDoneThisMonth(id));
                works.addAll(dao.greeningTasksOf(id));
            } else if ("equipment".equals(staffType)) {
                stats.put("equipmentCount", dao.equipmentInCharge(id));
                stats.put("maintenanceOpen", dao.maintenanceOpen(id));
                works.addAll(dao.equipmentOf(id));
            }
            stats.put("certCount", certs.size());
            long expiring = certs.stream().filter(c -> "expiring".equals(c.get("expireStatus"))).count();
            long expired = certs.stream().filter(c -> "expired".equals(c.get("expireStatus"))).count();
            stats.put("certExpiring", expiring);
            stats.put("certExpired", expired);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("profile", profile);
            result.put("certificates", certs);
            result.put("stats", stats);
            result.put("schedule", schedule);
            result.put("works", works);
            return result;
        } catch (SQLException e) {
            throw new BizException(500, "人员档案详情查询失败");
        }
    }

    /** 全部即将到期/已过期证书（档案页顶部提醒） */
    public List<Map<String, Object>> expiringCerts(int days) {
        try {
            List<Map<String, Object>> all = decorateCerts(dao.allCerts());
            List<Map<String, Object>> list = new ArrayList<>();
            for (Map<String, Object> c : all) {
                Object d = c.get("daysLeft");
                if (d instanceof Long && ((Long) d) <= days) {
                    c.put("postLabel", postLabel((String) c.get("staffType")));
                    list.add(c);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new BizException(500, "证书到期查询失败");
        }
    }

    public Map<String, Object> overview() {
        try {
            List<Map<String, Object>> workers = dao.listWorkers(null);
            List<Map<String, Object>> others = dao.listOtherStaff(null, null);
            List<Map<String, Object>> certs = decorateCerts(dao.allCerts());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("total", workers.size() + others.size());
            m.put("workers", workers.size());
            int sec = 0, grn = 0, eqp = 0;
            for (Map<String, Object> o : others) {
                String p = (String) o.get("post");
                if ("security".equals(p)) sec++;
                else if ("greening".equals(p)) grn++;
                else if ("equipment".equals(p)) eqp++;
            }
            m.put("security", sec);
            m.put("greening", grn);
            m.put("equipment", eqp);
            long expiring = certs.stream().filter(c -> "expiring".equals(c.get("expireStatus"))).count();
            long expired = certs.stream().filter(c -> "expired".equals(c.get("expireStatus"))).count();
            m.put("certTotal", certs.size());
            m.put("certExpiring", expiring);
            m.put("certExpired", expired);
            m.put("onDutyToday", scheduleDao.dutyByDate(LocalDate.now().toString()).size());
            return m;
        } catch (SQLException e) {
            throw new BizException(500, "人员总览查询失败");
        }
    }

    /** 当前登录人员自己的档案（维修人员仅可看本人） */
    public Map<String, Object> me() {
        try {
            Map<String, Object> w = dao.findWorkerByUserId(Ctx.userId());
            if (w != null) {
                return detail("worker", ((Number) w.get("id")).intValue());
            }
            Map<String, Object> st = dao.findOtherStaffByUserId(Ctx.userId());
            if (st != null) {
                return detail((String) st.get("post"), ((Number) st.get("id")).intValue());
            }
            throw new BizException(404, "未找到你的工作人员档案");
        } catch (SQLException e) {
            throw new BizException(500, "个人档案查询失败");
        }
    }

    public Map<String, Object> saveCert(String type, int staffId, String certName, String certNo, String issuer,
                                        String issueDate, String expireDate) {
        if (certName == null || certName.trim().isEmpty()) {
            throw new BizException("请填写证书名称");
        }
        if (staffId <= 0) {
            throw new BizException("缺少人员参数");
        }
        try {
            Map<String, Object> profile = "worker".equals(type) ? dao.findWorker(staffId) : dao.findOtherStaff(staffId);
            if (profile == null) {
                throw new BizException(404, "人员档案不存在");
            }
            int id = dao.saveCert(type, staffId, (String) profile.get("name"), certName.trim(), certNo, issuer, issueDate, expireDate, "");
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", id);
            result.put("message", "证书已保存");
            return result;
        } catch (SQLException e) {
            throw new BizException(500, "证书保存失败");
        }
    }

    public void deleteCert(int id) {
        try {
            dao.deleteCert(id);
        } catch (SQLException e) {
            throw new BizException(500, "证书删除失败");
        }
    }

    public String postOf(String type, int id) {
        try {
            Map<String, Object> p = "worker".equals(type) ? dao.findWorker(id) : dao.findOtherStaff(id);
            return p == null ? null : (String) p.get("post");
        } catch (SQLException e) {
            return null;
        }
    }

    /** 供派单提示：维修人员的证书（名称 + 到期状态） */
    public List<Map<String, Object>> workerCertSummary(int workerId) {
        try {
            List<Map<String, Object>> certs = decorateCerts(dao.certs("worker", workerId));
            List<Map<String, Object>> list = new ArrayList<>();
            for (Map<String, Object> c : certs) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("certName", c.get("certName"));
                row.put("expireDate", c.get("expireDate"));
                row.put("daysLeft", c.get("daysLeft"));
                row.put("expireStatus", c.get("expireStatus"));
                list.add(row);
            }
            return list;
        } catch (SQLException e) {
            return new ArrayList<>();
        }
    }

    /** 供派单提示：维修人员档案扩展字段（入职日期/工号） */
    public Map<String, Object> workerBrief(int workerId) {
        try {
            Map<String, Object> w = dao.findWorker(workerId);
            return w == null ? new LinkedHashMap<>() : w;
        } catch (SQLException e) {
            return new LinkedHashMap<>();
        }
    }
}
