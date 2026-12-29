package com.hupanlinyu.dao;

import com.hupanlinyu.model.Worker;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 维修人员档案数据访问（表 worker），继承 BaseDao。
 */
public class WorkerDao extends BaseDao {

    private Worker map(ResultSet rs) throws SQLException {
        Worker w = new Worker();
        w.id = rs.getInt("id");
        w.userId = rs.getInt("user_id");
        w.name = rs.getString("name");
        w.trade = rs.getString("trade");
        w.phone = rs.getString("phone");
        w.skillLevel = rs.getString("skill_level");
        return w;
    }

    public List<Worker> list() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM worker WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY id");
        return queryList(sql.toString(), params, this::map);
    }

    public Worker findById(int id) throws SQLException {
        return queryOne("SELECT * FROM worker WHERE id = ?", Arrays.asList(id), this::map);
    }

    public Worker findByUserId(int userId) throws SQLException {
        return queryOne("SELECT * FROM worker WHERE user_id = ? LIMIT 1", Arrays.asList(userId), this::map);
    }

    public int insert(Worker w) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO worker(user_id, name, trade, phone, skill_level, community_id) VALUES(?,?,?,?,?,?)",
                Arrays.asList(w.userId, w.name,
                        w.trade == null ? "综合维修" : w.trade,
                        w.phone == null ? "" : w.phone,
                        w.skillLevel == null ? "中级工" : w.skillLevel,
                        Ctx.communityId()));
    }
}