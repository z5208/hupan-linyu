package com.hupanlinyu.dao;

import com.hupanlinyu.model.Owner;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 业主档案数据访问（表 owner），继承 BaseDao。
 */
public class OwnerDao extends BaseDao {

    private Owner map(ResultSet rs) throws SQLException {
        Owner o = new Owner();
        o.id = rs.getInt("id");
        o.userId = rs.getInt("user_id");
        o.name = rs.getString("name");
        o.building = rs.getString("building");
        o.room = rs.getString("room");
        o.phone = rs.getString("phone");
        o.registeredAt = String.valueOf(rs.getTimestamp("registered_at"));
        return o;
    }

    public Owner findByUserId(int userId) throws SQLException {
        return queryOne("SELECT * FROM owner WHERE user_id = ? LIMIT 1", Arrays.asList(userId), this::map);
    }

    public Owner findById(int id) throws SQLException {
        return queryOne("SELECT * FROM owner WHERE id = ?", Arrays.asList(id), this::map);
    }

    /** 接线员代报时按姓名/房号/手机号检索业主（最多 limit 条） */
    public List<Owner> search(String keyword, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM owner WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (name LIKE ? OR room LIKE ? OR phone LIKE ?)");
            String kw = "%" + keyword + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY id LIMIT ?");
        params.add(limit);
        return queryList(sql.toString(), params, this::map);
    }

    public int insert(Owner o) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO owner(user_id, name, building, room, phone, community_id) VALUES(?,?,?,?,?,?)",
                Arrays.asList(o.userId, o.name, o.building, o.room,
                        o.phone == null ? "" : o.phone, Ctx.communityId()));
    }
}