package com.hupanlinyu.service;

import com.hupanlinyu.dao.MessageDao;
import com.hupanlinyu.model.Message;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Ctx;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 站内消息业务：派单/完工/评价/超时等事件的通知落库、未读数、已读标记。
 */
public class MessageService {

    private final MessageDao dao = new MessageDao();

    /** 发送一条消息（失败不影响主流程，调用方按需捕获） */
    public void notifyUser(Integer recipientId, String role, String type, String title, String content,
                           String bizType, Integer bizId) {
        if (recipientId == null) {
            return;
        }
        Message m = new Message();
        m.recipientId = recipientId;
        m.recipientRole = role == null ? "" : role;
        m.type = type;
        m.title = title;
        m.content = content == null ? "" : content;
        m.bizType = bizType == null ? "" : bizType;
        m.bizId = bizId;
        m.readFlag = 0;
        try {
            dao.insert(m);
        } catch (SQLException e) {
            // 通知失败不阻断业务，仅记录日志
            org.slf4j.LoggerFactory.getLogger(MessageService.class)
                    .warn("消息写入失败 recipient={} title={}", recipientId, title, e);
        }
    }

    public Map<String, Object> list(int recipientId, Boolean unreadOnly, int page, int pageSize) {
        try {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("list", dao.listByRecipient(recipientId, unreadOnly, page, pageSize));
            result.put("total", dao.countByRecipient(recipientId, unreadOnly));
            result.put("unread", dao.countByRecipient(recipientId, true));
            return result;
        } catch (SQLException e) {
            throw new BizException(500, "消息查询失败");
        }
    }

    public int unreadCount(int recipientId) {
        try {
            return dao.countByRecipient(recipientId, true);
        } catch (SQLException e) {
            throw new BizException(500, "消息统计失败");
        }
    }

    public String markRead(int id) {
        try {
            dao.markRead(id, Ctx.userId());
            return "已读";
        } catch (SQLException e) {
            throw new BizException(500, "标记已读失败");
        }
    }

    public String markAllRead() {
        try {
            int n = dao.markAllRead(Ctx.userId());
            return "已全部标为已读（" + n + " 条）";
        } catch (SQLException e) {
            throw new BizException(500, "标记已读失败");
        }
    }

    /** 当前登录用户的消息（供 Servlet 使用） */
    public List<Message> recent(int limit) {
        try {
            return dao.listByRecipient(Ctx.userId(), null, 1, limit);
        } catch (SQLException e) {
            throw new BizException(500, "消息查询失败");
        }
    }
}