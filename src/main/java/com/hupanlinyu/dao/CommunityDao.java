package com.hupanlinyu.dao;

import com.hupanlinyu.model.Community;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

/**
 * 小区数据访问（表 community）。
 */
public class CommunityDao extends BaseDao {

    private Community map(ResultSet rs) throws SQLException {
        Community c = new Community();
        c.id = rs.getInt("id");
        c.code = rs.getString("code");
        c.name = rs.getString("name");
        c.address = rs.getString("address");
        c.enabled = rs.getInt("enabled");
        return c;
    }

    public List<Community> listEnabled() throws SQLException {
        return queryList("SELECT * FROM community WHERE enabled = 1 ORDER BY id", null, this::map);
    }

    public Community findById(int id) throws SQLException {
        return queryOne("SELECT * FROM community WHERE id = ?", Arrays.asList(id), this::map);
    }
}