package com.hupanlinyu.dao;

import com.hupanlinyu.model.Notice;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 公告数据访问（表 notice），继承 BaseDao。
 * content 为富文本（已由 Service 做白名单过滤），按小区隔离。
 */
public class NoticeDao extends BaseDao {

    private Notice map(ResultSet rs) throws SQLException {
        Notice n = new Notice();
        n.id = rs.getInt("id");
        n.title = rs.getString("title");
        n.content = rs.getString("content");
        n.top = rs.getInt("top");
        n.time = String.valueOf(rs.getTimestamp("time"));
        return n;
    }

    public List<Notice> list(int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM notice WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY top DESC, time DESC");
        if (limit > 0) {
            sql.append(" LIMIT ?");
            params.add(limit);
        }
        return queryList(sql.toString(), params, this::map);
    }

    public Notice findById(int id) throws SQLException {
        return queryOne("SELECT * FROM notice WHERE id = ?", Arrays.asList(id), this::map);
    }

    public int insert(Notice n) throws SQLException {
        return insertAndReturnKey("INSERT INTO notice(title, content, top, community_id) VALUES(?,?,?,?)",
                Arrays.asList(n.title, n.content, n.top == null ? 0 : n.top, Ctx.communityId()));
    }

    public int update(Notice n) throws SQLException {
        return execute("UPDATE notice SET title = ?, content = ?, top = ? WHERE id = ?",
                Arrays.asList(n.title, n.content, n.top == null ? 0 : n.top, n.id));
    }

    public int delete(int id) throws SQLException {
        return execute("DELETE FROM notice WHERE id = ?", Arrays.asList(id));
    }
}