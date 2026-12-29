package com.hupanlinyu.dao;

import com.hupanlinyu.model.Message;
import com.hupanlinyu.util.Ctx;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 站内消息数据访问（表 message）。继承 BaseDao 复用连接管理与参数绑定样板。
 */
public class MessageDao extends BaseDao {

    private Message map(java.sql.ResultSet rs) throws SQLException {
        Message m = new Message();
        m.id = rs.getInt("id");
        m.communityId = rs.getInt("community_id");
        m.recipientId = rs.getInt("recipient_id");
        m.recipientRole = rs.getString("recipient_role");
        m.type = rs.getString("type");
        m.title = rs.getString("title");
        m.content = rs.getString("content");
        m.bizType = rs.getString("biz_type");
        m.bizId = rs.getObject("biz_id") == null ? null : rs.getInt("biz_id");
        m.readFlag = rs.getInt("read_flag");
        m.createdAt = String.valueOf(rs.getTimestamp("created_at"));
        return m;
    }

    public int insert(Message m) throws SQLException {
        String sql = "INSERT INTO message(community_id, recipient_id, recipient_role, type, title, content, biz_type, biz_id, read_flag)"
                + " VALUES(?,?,?,?,?,?,?,?,?)";
        List<Object> params = Arrays.asList(
                m.communityId == null ? Ctx.communityId() : m.communityId,
                m.recipientId, m.recipientRole, m.type, m.title,
                m.content == null ? "" : m.content,
                m.bizType == null ? "" : m.bizType,
                m.bizId,
                m.readFlag == null ? 0 : m.readFlag);
        return insertAndReturnKey(sql, params);
    }

    public List<Message> listByRecipient(int recipientId, Boolean unreadOnly, int page, int pageSize) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM message WHERE recipient_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(recipientId);
        if (Boolean.TRUE.equals(unreadOnly)) {
            sql.append(" AND read_flag = 0");
        }
        sql.append(" ORDER BY created_at DESC, id DESC LIMIT ?, ?");
        params.add((page - 1) * pageSize);
        params.add(pageSize);
        return queryList(sql.toString(), params, this::map);
    }

    public int countByRecipient(int recipientId, Boolean unreadOnly) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM message WHERE recipient_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(recipientId);
        if (Boolean.TRUE.equals(unreadOnly)) {
            sql.append(" AND read_flag = 0");
        }
        return queryCount(sql.toString(), params);
    }

    public int markRead(int id, int recipientId) throws SQLException {
        return execute("UPDATE message SET read_flag = 1 WHERE id = ? AND recipient_id = ?",
                Arrays.asList(id, recipientId));
    }

    public int markAllRead(int recipientId) throws SQLException {
        return execute("UPDATE message SET read_flag = 1 WHERE recipient_id = ? AND read_flag = 0",
                Arrays.asList(recipientId));
    }
}