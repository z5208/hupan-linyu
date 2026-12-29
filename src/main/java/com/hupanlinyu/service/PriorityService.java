package com.hupanlinyu.service;

import com.hupanlinyu.dao.PriorityDao;
import com.hupanlinyu.model.RepairOrder;
import com.hupanlinyu.model.UrgentLevel;
import com.hupanlinyu.util.BizException;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 突发情况优先级业务：等级配置与超时预警。
 * 超时判定使用 urgent_level 中配置的 response_hours，与看板及时率口径保持一致。
 */
public class PriorityService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PriorityService.class);

    private static final String[] BUILTIN = {"URGENT", "EMERGENCY", "NORMAL"};

    private final PriorityDao dao = new PriorityDao();

    public List<UrgentLevel> levels() {
        try {
            return dao.listLevels();
        } catch (SQLException e) {
            log.error("等级查询失败", e);
            throw new BizException(500, "等级查询失败");
        }
    }

    public UrgentLevel update(String key, String label, String color, double responseHours,
                              String description, boolean enabled) {
        try {
            UrgentLevel level = dao.findByKey(key);
            if (level == null) {
                throw new BizException(404, "等级不存在");
            }
            level.label = label;
            level.color = color;
            level.responseHours = responseHours;
            level.description = description;
            level.enabled = enabled ? 1 : 0;
            dao.update(level);
            return level;
        } catch (SQLException e) {
            log.error("更新等级失败 key={}", key, e);
            throw new BizException(500, "更新等级失败");
        }
    }

    public UrgentLevel create(String label, String color, double responseHours, String description) {
        if (label == null || label.isEmpty()) {
            throw new BizException("等级名称不能为空");
        }
        try {
            UrgentLevel level = new UrgentLevel();
            level.levelKey = "LV_" + System.currentTimeMillis();
            level.label = label;
            level.color = color == null || color.isEmpty() ? "#f56c6c" : color;
            level.responseHours = responseHours;
            level.description = description == null ? "" : description;
            level.enabled = 1;
            dao.insert(level);
            return level;
        } catch (SQLException e) {
            log.error("新增等级失败", e);
            throw new BizException(500, "新增等级失败");
        }
    }

    public void delete(String key) {
        for (String builtin : BUILTIN) {
            if (builtin.equals(key)) {
                throw new BizException("内置等级不允许删除");
            }
        }
        try {
            dao.delete(key);
        } catch (SQLException e) {
            log.error("删除等级失败 key={}", key, e);
            throw new BizException(500, "删除等级失败");
        }
    }

    /** 超时预警：待处理紧急/特急工单，按等级配置的响应时限判定 */
    public List<Map<String, Object>> overdueAlerts() {
        try {
            List<RepairOrder> orders = dao.pendingUrgent();
            List<Map<String, Object>> list = new ArrayList<>();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for (RepairOrder o : orders) {
                UrgentLevel level = dao.levelByPriority(o.priority == null ? 0 : o.priority);
                double hours = level != null ? level.responseHours : 4;
                double elapsed = 0;
                try {
                    LocalDateTime created = LocalDateTime.parse(o.createdAt, fmt);
                    elapsed = Duration.between(created, LocalDateTime.now()).toMinutes() / 60.0;
                } catch (Exception ignored) {
                    // 时间解析失败按 0 处理
                }
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", o.id);
                row.put("orderNo", o.orderNo);
                row.put("faultType", o.faultType);
                row.put("room", o.room);
                row.put("priority", o.priority);
                row.put("elapsedHours", Math.round(elapsed * 10) / 10.0);
                row.put("responseHours", hours);
                row.put("overdue", elapsed > hours);
                list.add(row);
            }
            return list;
        } catch (SQLException e) {
            log.error("预警查询失败", e);
            throw new BizException(500, "预警查询失败");
        }
    }

    /** 调度规则说明（静态文案） */
    public List<Object> rules() {
        List<Object> list = new ArrayList<>();
        list.add(rule("紧急工单置顶", "列表按「优先级 + 创建时间」复合排序，紧急/特急工单分区置顶并标红展示。"));
        list.add(rule("优先派单", "派单弹窗按工种匹配与在手工单数推荐维修人员，并可看到今日当班。"));
        list.add(rule("超时升级", "超过 urgent_level 配置的响应时限仍未处理的紧急工单，会在预警页标记为已超时。"));
        list.add(rule("应急联动", "水管爆裂、电梯困人、漏电等突发情况，按当日排班优先通知当班维修人员。"));
        return list;
    }

    private Map<String, String> rule(String title, String desc) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("title", title);
        map.put("desc", desc);
        return map;
    }
}