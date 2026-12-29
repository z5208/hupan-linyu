package com.hupanlinyu.service;

import com.hupanlinyu.dao.CommunityDao;
import com.hupanlinyu.dao.OwnerDao;
import com.hupanlinyu.dao.UserDao;
import com.hupanlinyu.dao.WorkerDao;
import com.hupanlinyu.model.Community;
import com.hupanlinyu.model.Owner;
import com.hupanlinyu.model.User;
import com.hupanlinyu.model.Worker;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.DBUtil;
import com.hupanlinyu.util.PasswordUtil;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 认证业务。
 * v2 增强：PBKDF2 加盐慢哈希（兼容旧 MD5 并在登录时自动升级）、登录失败锁定、多小区上下文。
 */
public class AuthService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AuthService.class);

    /** 连续失败几次后锁定 */
    private static final int MAX_FAIL = 5;
    /** 锁定时长（分钟） */
    private static final int LOCK_MINUTES = 10;

    private final UserDao userDao = new UserDao();
    private final OwnerDao ownerDao = new OwnerDao();
    private final WorkerDao workerDao = new WorkerDao();
    private final CommunityDao communityDao = new CommunityDao();

    /**
     * 登录校验：账号锁定 → 密码校验（PBKDF2/旧MD5）→ 失败计数/成功清零 → 旧摘要自动升级。
     */
    public User login(String username, String password) {
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            throw new BizException("用户名与密码不能为空");
        }
        try {
            User user = userDao.findByUsername(username.trim());
            if (user == null) {
                throw new BizException(401, "用户名或密码错误");
            }
            // 锁定检查
            if (user.lockUntil != null && !user.lockUntil.isEmpty()) {
                java.time.LocalDateTime until = java.time.LocalDateTime.parse(user.lockUntil.replace(' ', 'T'));
                if (until.isAfter(LocalDateTime.now())) {
                    throw new BizException(423, "登录失败次数过多，账号已锁定，请于 "
                            + until.toString().replace('T', ' ').substring(0, 16) + " 后重试");
                }
            }
            if (!PasswordUtil.verify(password, user.password)) {
                userDao.incFailCount(user.id);
                user.failCount = (user.failCount == null ? 0 : user.failCount) + 1;
                if (user.failCount >= MAX_FAIL) {
                    userDao.lock(user.id, LOCK_MINUTES);
                    throw new BizException(423, "登录失败次数过多，账号已锁定 " + LOCK_MINUTES + " 分钟");
                }
                throw new BizException(401, "用户名或密码错误（还可尝试 " + (MAX_FAIL - user.failCount) + " 次）");
            }
            if (!user.enabled) {
                throw new BizException(403, "账号已被停用，请联系系统管理员");
            }
            // 登录成功：清零失败计数；旧 MD5 摘要自动升级为 PBKDF2
            userDao.resetFail(user.id);
            if (PasswordUtil.needsUpgrade(user.password)) {
                userDao.updatePassword(user.id, PasswordUtil.hash(password));
                log.info("账号 {} 的密码摘要已升级为 PBKDF2", user.username);
            }
            user.password = null;
            return user;
        } catch (SQLException e) {
            log.error("登录异常 username={}", username, e);
            throw new BizException(500, "登录服务异常，请稍后重试");
        }
    }

    /** 注册业主账号：事务创建 sys_user + owner 档案 */
    public User register(String username, String password, String name, String phone,
                         String building, String room) {
        if (username == null || username.trim().isEmpty()
                || password == null || password.length() < 6
                || name == null || name.trim().isEmpty()
                || building == null || building.isEmpty()
                || room == null || room.trim().isEmpty()) {
            throw new BizException("请填写完整的注册信息（密码至少 6 位）");
        }
        try {
            if (userDao.findByUsername(username.trim()) != null) {
                throw new BizException(409, "该用户名已被注册");
            }
            DBUtil.beginTx();
            try {
                User user = new User();
                user.username = username.trim();
                user.password = PasswordUtil.hash(password);
                user.name = name.trim();
                user.phone = phone == null ? "" : phone.trim();
                user.role = Constants.ROLE_OWNER;
                user.enabled = true;
                user.communityId = 1;
                int userId = userDao.insert(user);

                Owner owner = new Owner();
                owner.userId = userId;
                owner.name = name.trim();
                owner.building = building;
                owner.room = room.trim();
                owner.phone = phone == null ? "" : phone.trim();
                ownerDao.insert(owner);

                DBUtil.commitTx();
                user.id = userId;
                user.password = null;
                return user;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            log.error("注册异常 username={}", username, e);
            throw new BizException(500, "注册服务异常，请稍后重试");
        }
    }

    /** 当前登录用户完整信息 */
    public User current(User loginUser) {
        try {
            User user = userDao.findById(loginUser.id);
            if (user == null || !user.enabled) {
                throw new BizException(401, "账号不存在或已停用");
            }
            user.password = null;
            user.id = loginUser.id;
            return user;
        } catch (SQLException e) {
            throw new BizException(500, "查询用户异常");
        }
    }

    public Worker workerProfile(int userId) {
        try {
            return workerDao.findByUserId(userId);
        } catch (SQLException e) {
            throw new BizException(500, "查询维修人员档案异常");
        }
    }

    public Owner ownerProfile(int userId) {
        try {
            return ownerDao.findByUserId(userId);
        } catch (SQLException e) {
            throw new BizException(500, "查询业主档案异常");
        }
    }

    /** 可切换的小区列表（按角色：系统管理员全部；其他仅本小区） */
    public List<Community> communities(User user) {
        try {
            List<Community> all = communityDao.listEnabled();
            if (Constants.ROLE_SYSADMIN.equals(user.role)) {
                return all;
            }
            for (Community c : all) {
                if (user.communityId != null && c.id.equals(user.communityId)) {
                    return java.util.Collections.singletonList(c);
                }
            }
            return all;
        } catch (SQLException e) {
            throw new BizException(500, "小区查询失败");
        }
    }

    /** 切换当前小区（仅系统管理员可在小区间切换） */
    public int switchCommunity(User user, int communityId) {
        if (!Constants.ROLE_SYSADMIN.equals(user.role)) {
            throw new BizException(403, "仅系统管理员可切换小区");
        }
        try {
            if (communityDao.findById(communityId) == null) {
                throw new BizException(404, "小区不存在");
            }
            return communityId;
        } catch (SQLException e) {
            throw new BizException(500, "小区切换失败");
        }
    }

    /** 修改密码（校验旧密码） */
    public String changePassword(User user, String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException("新密码至少 6 位");
        }
        try {
            User db = userDao.findById(user.id);
            if (db == null) {
                throw new BizException(404, "用户不存在");
            }
            if (!PasswordUtil.verify(oldPassword, db.password)) {
                throw new BizException(400, "原密码不正确");
            }
            userDao.updatePassword(user.id, PasswordUtil.hash(newPassword));
            return "密码已修改，请重新登录";
        } catch (SQLException e) {
            throw new BizException(500, "修改密码失败");
        }
    }
}