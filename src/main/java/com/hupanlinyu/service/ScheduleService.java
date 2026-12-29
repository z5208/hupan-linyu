package com.hupanlinyu.service;

import com.hupanlinyu.dao.ScheduleDao;
import com.hupanlinyu.dao.WorkerDao;
import com.hupanlinyu.model.Schedule;
import com.hupanlinyu.model.Worker;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.DBUtil;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 后台排班业务：周视图明细、新增（幂等）、调班（事务互换）、临时加派、删除、个人排班、当班查询。
 */
public class ScheduleService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ScheduleService.class);

    private final ScheduleDao dao = new ScheduleDao();
    private final WorkerDao workerDao = new WorkerDao();

    public List<Schedule> list(String startDate, String endDate, Integer workerId) {
        try {
            return dao.list(startDate, endDate, workerId);
        } catch (SQLException e) {
            throw new BizException(500, "排班查询失败");
        }
    }

    public List<Schedule> dutyByDate(String date) {
        try {
            return dao.dutyByDate(date);
        } catch (SQLException e) {
            throw new BizException(500, "当班查询失败");
        }
    }

    /** 保存/新增排班（同人同日同班次幂等覆盖） */
    public String save(String date, String shift, Integer workerId, String note) {
        if (date == null || date.isEmpty() || shift == null || shift.isEmpty() || workerId == null) {
            throw new BizException("请选择日期、班次与维修人员");
        }
        try {
            Worker worker = workerDao.findById(workerId);
            if (worker == null) {
                throw new BizException("维修人员不存在");
            }
            Schedule s = new Schedule();
            s.workerId = worker.id;
            s.workerName = worker.name;
            s.date = date;
            s.shift = shift;
            s.phone = worker.phone;
            s.note = note == null ? "" : note;
            dao.save(s);
            return "排班已保存";
        } catch (SQLException e) {
            throw new BizException(500, "保存排班失败");
        }
    }

    /** 调班：事务内互换两条排班的 日期/班次/人员 */
    public String swap(int aId, int bId) {
        if (aId == bId) {
            throw new BizException("请选择两条不同的排班进行调换");
        }
        try {
            DBUtil.beginTx();
            try {
                Schedule a = dao.findById(aId);
                Schedule b = dao.findById(bId);
                if (a == null || b == null) {
                    throw new BizException(404, "排班记录不存在");
                }
                dao.swapFields(a, b);
                DBUtil.commitTx();
                return "调班成功";
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            throw new BizException(500, "调班失败");
        }
    }

    /** 临时加派（突发情况优先调度当班人员场景） */
    public String addTemp(String date, String shift, Integer workerId) {
        try {
            Worker worker = workerDao.findById(workerId);
            if (worker == null) {
                throw new BizException("维修人员不存在");
            }
            Schedule s = new Schedule();
            s.workerId = worker.id;
            s.workerName = worker.name;
            s.date = date;
            s.shift = shift;
            s.phone = worker.phone;
            s.note = "临时加派";
            dao.save(s);
            return "临时加派成功";
        } catch (SQLException e) {
            throw new BizException(500, "临时加派失败");
        }
    }

    public void delete(int id) {
        try {
            dao.delete(id);
        } catch (SQLException e) {
            throw new BizException(500, "删除排班失败");
        }
    }

    /**
     * 自动排班 + 合理分配（v4）。
     * 规则：
     * 1) 每天每个班次至少 1 人（人手不足时记录"未覆盖"而不是硬排）；
     * 2) 同一人同一天只排 1 个班次；
     * 3) 夜班人员次日休息，不再排任何班次（避免夜班接早班）；
     * 4) 公平分配：优先安排总班次最少的人，其次同一班次次数最少的人；
     * 5) keepExisting=true 只补空缺（保留已有排班）；false 则先清空范围内再重排。
     *
     * @return {created, skipped, uncovered, days, shifts, workers, preview}
     */
    public Map<String, Object> autoArrange(String startDate, String endDate, List<String> shifts,
                                           boolean keepExisting, String operator) {
        if (startDate == null || startDate.isEmpty() || endDate == null || endDate.isEmpty()) {
            throw new BizException("请选择排班日期范围");
        }
        LocalDate start;
        LocalDate end;
        try {
            start = LocalDate.parse(startDate);
            end = LocalDate.parse(endDate);
        } catch (Exception e) {
            throw new BizException("日期格式不正确，应为 yyyy-MM-dd");
        }
        if (end.isBefore(start)) {
            throw new BizException("结束日期不能早于开始日期");
        }
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        if (days > 31) {
            throw new BizException("单次自动排班最多 31 天");
        }
        List<String> shiftList = normalizeShifts(shifts);
        if (shiftList.isEmpty()) {
            throw new BizException("请至少选择一个班次");
        }
        try {
            List<Worker> workers = workerDao.list();
            if (workers.isEmpty()) {
                throw new BizException(409, "暂无维修人员，无法自动排班");
            }
            DBUtil.beginTx();
            try {
                if (!keepExisting) {
                    dao.deleteRange(startDate, endDate);
                }
                List<Schedule> existing = dao.list(startDate, endDate, null);
                Map<String, Schedule> slot = new HashMap<>();
                for (Schedule s : existing) {
                    slot.put(s.date + "#" + s.shift, s);
                }
                // 已有排班计入公平性统计
                Map<Integer, Integer> totalCount = new HashMap<>();
                Map<String, Integer> shiftCount = new HashMap<>();
                Map<String, Integer> nightByDate = new HashMap<>();
                for (Schedule s : existing) {
                    totalCount.merge(s.workerId, 1, Integer::sum);
                    shiftCount.merge(s.workerId + "#" + s.shift, 1, Integer::sum);
                    if ("NIGHT".equals(s.shift)) {
                        nightByDate.put(s.date, s.workerId);
                    }
                }

                int created = 0;
                int skipped = 0;
                int uncovered = 0;
                List<Map<String, Object>> preview = new ArrayList<>();

                for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                    String date = d.toString();
                    Set<Integer> busy = new HashSet<>();
                    for (Schedule s : existing) {
                        if (date.equals(s.date)) {
                            busy.add(s.workerId);
                        }
                    }
                    Integer prevNight = nightByDate.get(d.minusDays(1).toString());

                    for (String shift : shiftList) {
                        Schedule exist = slot.get(date + "#" + shift);
                        if (exist != null) {
                            skipped++;
                            busy.add(exist.workerId);
                            preview.add(previewRow(date, shift, exist.workerName, "skip", "已有排班，保留"));
                            continue;
                        }
                        List<Worker> candidates = new ArrayList<>();
                        for (Worker w : workers) {
                            if (busy.contains(w.id)) {
                                continue; // 当天已排班
                            }
                            if (prevNight != null && prevNight.equals(w.id)) {
                                continue; // 夜班次日休息
                            }
                            candidates.add(w);
                        }
                        if (candidates.isEmpty()) {
                            uncovered++;
                            preview.add(previewRow(date, shift, "", "uncovered", "人手不足或需休息，未覆盖"));
                            continue;
                        }
                        candidates.sort(Comparator
                                .comparingInt((Worker w) -> totalCount.getOrDefault(w.id, 0))
                                .thenComparingInt(w -> shiftCount.getOrDefault(w.id + "#" + shift, 0))
                                .thenComparingInt(w -> w.id));
                        Worker pick = candidates.get(0);
                        Schedule s = new Schedule();
                        s.workerId = pick.id;
                        s.workerName = pick.name;
                        s.date = date;
                        s.shift = shift;
                        s.phone = pick.phone;
                        s.note = "自动排班";
                        dao.save(s);
                        created++;
                        busy.add(pick.id);
                        totalCount.merge(pick.id, 1, Integer::sum);
                        shiftCount.merge(pick.id + "#" + shift, 1, Integer::sum);
                        if ("NIGHT".equals(shift)) {
                            nightByDate.put(date, pick.id);
                        }
                        preview.add(previewRow(date, shift, pick.name, "new", "自动分配"));
                    }
                }
                DBUtil.commitTx();

                // 公平性统计（每人总班次）
                List<Map<String, Object>> workerStats = new ArrayList<>();
                for (Worker w : workers) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("workerId", w.id);
                    row.put("name", w.name);
                    row.put("trade", w.trade);
                    row.put("count", totalCount.getOrDefault(w.id, 0));
                    workerStats.add(row);
                }
                workerStats.sort(Comparator.comparingInt((Map<String, Object> r) -> (Integer) r.get("count")));

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("created", created);
                result.put("skipped", skipped);
                result.put("uncovered", uncovered);
                result.put("days", days);
                result.put("shifts", shiftList);
                result.put("keepExisting", keepExisting);
                result.put("workers", workerStats);
                result.put("preview", preview);
                log.info("自动排班完成：{} ~ {}，新增 {}，跳过 {}，未覆盖 {}，操作人 {}",
                        startDate, endDate, created, skipped, uncovered, operator);
                return result;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            log.error("自动排班失败 {} ~ {}", startDate, endDate, e);
            throw new BizException(500, "自动排班失败");
        }
    }

    /** 班次规范化：仅保留合法班次，并按 早→晚→夜 排序 */
    private List<String> normalizeShifts(List<String> shifts) {
        List<String> order = Arrays.asList("MORNING", "EVENING", "NIGHT");
        List<String> result = new ArrayList<>();
        if (shifts == null || shifts.isEmpty()) {
            return new ArrayList<>(order);
        }
        for (String s : order) {
            if (shifts.contains(s)) {
                result.add(s);
            }
        }
        return result;
    }

    private Map<String, Object> previewRow(String date, String shift, String workerName, String status, String reason) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("date", date);
        row.put("shift", shift);
        row.put("shiftLabel", shiftLabel(shift));
        row.put("workerName", workerName);
        row.put("status", status);
        row.put("reason", reason);
        return row;
    }

    private String shiftLabel(String shift) {
        if ("MORNING".equals(shift)) {
            return "早班";
        }
        if ("EVENING".equals(shift)) {
            return "晚班";
        }
        if ("NIGHT".equals(shift)) {
            return "夜班";
        }
        return shift;
    }
    /** 维修人员个人排班（按工号关联） */
    public List<Schedule> mySchedule(Integer workerId) {
        return list(null, null, workerId);
    }
}