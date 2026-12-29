package com.hupanlinyu.dao;

import com.hupanlinyu.model.Schedule;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 后台排班数据访问（表 schedule），继承 BaseDao。
 * 唯一索引 uk_schedule(worker_id, date, shift) 保证幂等；调班为两条 UPDATE（由 Service 包事务）。
 */
public class ScheduleDao extends BaseDao {

    private Schedule map(ResultSet rs) throws SQLException {
        Schedule s = new Schedule();
        s.id = rs.getInt("id");
        s.workerId = rs.getInt("worker_id");
        s.workerName = rs.getString("worker_name");
        s.date = String.valueOf(rs.getDate("date"));
        s.shift = rs.getString("shift");
        s.phone = rs.getString("phone");
        s.note = rs.getString("note");
        s.adjusted = rs.getInt("adjusted");
        return s;
    }

    public List<Schedule> list(String startDate, String endDate, Integer workerId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM schedule WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (workerId != null) {
            sql.append(" AND worker_id = ?");
            params.add(workerId);
        }
        if (startDate != null && !startDate.isEmpty()) {
            sql.append(" AND date >= ?");
            params.add(startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            sql.append(" AND date <= ?");
            params.add(endDate);
        }
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY date, shift");
        return queryList(sql.toString(), params, this::map);
    }

    public Schedule findById(int id) throws SQLException {
        return queryOne("SELECT * FROM schedule WHERE id = ?", Arrays.asList(id), this::map);
    }

    /** 幂等保存（同人同日同班次覆盖） */
    public int save(Schedule s) throws SQLException {
        String sql = "INSERT INTO schedule(worker_id, worker_name, date, shift, phone, note, adjusted, community_id)"
                + " VALUES(?,?,?,?,?,?,0,?)"
                + " ON DUPLICATE KEY UPDATE worker_name = VALUES(worker_name), phone = VALUES(phone),"
                + " note = VALUES(note), adjusted = 1";
        return execute(sql, Arrays.asList(s.workerId, s.workerName, s.date, s.shift,
                s.phone == null ? "" : s.phone, s.note == null ? "" : s.note, Ctx.communityId()));
    }

    public int delete(int id) throws SQLException {
        return execute("DELETE FROM schedule WHERE id = ?", Arrays.asList(id));
    }

    /** 删除日期范围内的排班（自动排班"覆盖重排"用） */
    public int deleteRange(String startDate, String endDate) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM schedule WHERE date >= ? AND date <= ?");
        List<Object> params = new ArrayList<>(Arrays.asList(startDate, endDate));
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        return execute(sql.toString(), params);
    }

    /** 调班：两条记录互换字段（事务内由 Service 控制） */
    public int swapFields(Schedule a, Schedule b) throws SQLException {
        String sql = "UPDATE schedule SET date = ?, shift = ?, worker_id = ?, worker_name = ?, phone = ?, adjusted = 1 WHERE id = ?";
        int n1 = execute(sql, Arrays.asList(b.date, b.shift, b.workerId, b.workerName,
                b.phone == null ? "" : b.phone, a.id));
        int n2 = execute(sql, Arrays.asList(a.date, a.shift, a.workerId, a.workerName,
                a.phone == null ? "" : a.phone, b.id));
        return n1 + n2;
    }

    public List<Schedule> dutyByDate(String date) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM schedule WHERE date = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(date));
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY shift");
        return queryList(sql.toString(), params, this::map);
    }

    public int countToday(String date) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM schedule WHERE date = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(date));
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        return queryCount(sql.toString(), params);
    }
}