package com.hupanlinyu.service;

import com.hupanlinyu.dao.NoticeDao;
import com.hupanlinyu.dao.OwnerDao;
import com.hupanlinyu.dao.UserDao;
import com.hupanlinyu.dao.WorkerDao;
import com.hupanlinyu.model.Notice;
import com.hupanlinyu.model.Owner;
import com.hupanlinyu.model.User;
import com.hupanlinyu.model.Worker;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.Ctx;
import com.hupanlinyu.util.DBUtil;
import com.hupanlinyu.util.HtmlSanitizer;
import com.hupanlinyu.util.PasswordUtil;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统管理业务：用户 CRUD / 重置密码 / 启停用；公告（富文本）维护。
 * v2：密码改为 PBKDF2；新增用户按小区归属；公告内容做 HTML 白名单过滤。
 */
public class UserService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(UserService.class);

    private final UserDao userDao = new UserDao();
    private final WorkerDao workerDao = new WorkerDao();
    private final OwnerDao ownerDao = new OwnerDao();
    private final NoticeDao noticeDao = new NoticeDao();

    public List<User> list(String role, String keyword) {
        try {
            List<User> list = userDao.list(role, keyword, true);
            // 列表不下发密码摘要
            for (User u : list) {
                u.password = null;
            }
            return list;
        } catch (SQLException e) {
            log.error("用户查询失败", e);
            throw new BizException(500, "用户查询失败");
        }
    }

    /** 新增用户（含维修人员/业主档案联动创建） */
    public Map<String, Object> create(String username, String password, String name, String phone,
                                      String role, String trade, String building, String room) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new BizException("用户名与密码不能为空");
        }
        if (!isValidRole(role)) {
            throw new BizException("角色不合法");
        }
        try {
            if (userDao.findByUsername(username.trim()) != null) {
                throw new BizException(409, "用户名已存在");
            }
            DBUtil.beginTx();
            try {
                User user = new User();
                user.username = username.trim();
                user.password = PasswordUtil.hash(password);
                user.name = name == null ? username.trim() : name.trim();
                user.phone = phone == null ? "" : phone.trim();
                user.role = role;
                user.enabled = true;
                user.communityId = Ctx.communityId();
                int userId = userDao.insert(user);

                if (Constants.ROLE_WORKER.equals(role)) {
                    Worker w = new Worker();
                    w.userId = userId;
                    w.name = user.name;
                    w.trade = trade == null || trade.isEmpty() ? "综合维修" : trade.trim();
                    w.phone = user.phone;
                    w.skillLevel = "中级工";
                    workerDao.insert(w);
                }
                if (Constants.ROLE_OWNER.equals(role)) {
                    Owner o = new Owner();
                    o.userId = userId;
                    o.name = user.name;
                    o.building = building == null || building.isEmpty() ? "B1" : building;
                    o.room = room == null || room.isEmpty() ? "待分配" : room.trim();
                    o.phone = user.phone;
                    ownerDao.insert(o);
                }
                DBUtil.commitTx();
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("id", userId);
                result.put("message", "用户创建成功");
                return result;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            log.error("创建用户失败 username={}", username, e);
            throw new BizException(500, "创建用户失败");
        }
    }

    public void update(int id, String name, String phone, String role, Boolean enabled) {
        try {
            User user = userDao.findById(id);
            if (user == null) {
                throw new BizException(404, "用户不存在");
            }
            if (Constants.ROLE_SYSADMIN.equals(user.role) && enabled != null && !enabled) {
                throw new BizException("不能停用系统管理员");
            }
            userDao.updateProfile(id, name == null ? user.name : name,
                    phone == null ? "" : phone, role == null ? user.role : role,
                    enabled == null ? user.enabled : enabled);
        } catch (SQLException e) {
            log.error("更新用户失败 id={}", id, e);
            throw new BizException(500, "更新用户失败");
        }
    }

    /** 重置密码：返回随机临时密码（不再固定 123456），并要求用户下次登录修改 */
    public String resetPassword(int id) {
        try {
            User user = userDao.findById(id);
            if (user == null) {
                throw new BizException(404, "用户不存在");
            }
            String temp = PasswordUtil.randomPassword(10);
            userDao.updatePassword(id, PasswordUtil.hash(temp));
            return temp;
        } catch (SQLException e) {
            log.error("重置密码失败 id={}", id, e);
            throw new BizException(500, "重置密码失败");
        }
    }

    /** 启用/停用 */
    public User toggleEnabled(int id) {
        try {
            User user = userDao.findById(id);
            if (user == null) {
                throw new BizException(404, "用户不存在");
            }
            if (Constants.ROLE_SYSADMIN.equals(user.role) && user.enabled) {
                throw new BizException("不能停用系统管理员");
            }
            userDao.updateProfile(id, user.name, user.phone, user.role, !user.enabled);
            user.enabled = !user.enabled;
            user.password = null;
            return user;
        } catch (SQLException e) {
            log.error("启停用户失败 id={}", id, e);
            throw new BizException(500, "操作失败");
        }
    }

    // ---------------- 公告（富文本） ----------------

    public List<Notice> notices() {
        try {
            return noticeDao.list(0);
        } catch (SQLException e) {
            log.error("公告查询失败", e);
            throw new BizException(500, "公告查询失败");
        }
    }

    public Notice createNotice(String title, String content, boolean top) {
        if (title == null || title.trim().isEmpty() || content == null || content.trim().isEmpty()) {
            throw new BizException("请填写标题与内容");
        }
        try {
            Notice n = new Notice();
            n.title = title.trim();
            n.content = HtmlSanitizer.sanitize(content.trim());
            n.top = top ? 1 : 0;
            n.id = noticeDao.insert(n);
            return n;
        } catch (SQLException e) {
            log.error("发布公告失败", e);
            throw new BizException(500, "发布公告失败");
        }
    }

    public Notice updateNotice(int id, String title, String content, boolean top) {
        try {
            Notice n = noticeDao.findById(id);
            if (n == null) {
                throw new BizException(404, "公告不存在");
            }
            n.title = title == null ? n.title : title.trim();
            n.content = content == null ? n.content : HtmlSanitizer.sanitize(content.trim());
            n.top = top ? 1 : 0;
            noticeDao.update(n);
            return n;
        } catch (SQLException e) {
            log.error("更新公告失败 id={}", id, e);
            throw new BizException(500, "更新公告失败");
        }
    }

    public void deleteNotice(int id) {
        try {
            noticeDao.delete(id);
        } catch (SQLException e) {
            log.error("删除公告失败 id={}", id, e);
            throw new BizException(500, "删除公告失败");
        }
    }

    private boolean isValidRole(String role) {
        return Constants.ROLE_SYSADMIN.equals(role) || Constants.ROLE_LOGISTICS.equals(role)
                || Constants.ROLE_WORKER.equals(role) || Constants.ROLE_OWNER.equals(role)
                || Constants.ROLE_DISPATCHER.equals(role)
                || Constants.ROLE_SECURITY.equals(role) || Constants.ROLE_GREENING.equals(role)
                || Constants.ROLE_EQUIPMENT.equals(role);
    }
}