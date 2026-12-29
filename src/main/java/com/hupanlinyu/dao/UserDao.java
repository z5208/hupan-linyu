package com.hupanlinyu.dao;

import com.hupanlinyu.model.User;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 账号数据访问（表 sys_user），继承 BaseDao。
 * v2 变更：密码支持 PBKDF2 摘要、登录失败计数与锁定、所属小区。
 */
public class UserDao extends BaseDao {

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.id = rs.getInt("id");
        u.username = rs.getString("username");
        u.password = rs.getString("password");
        u.name = rs.getString("name");
        u.phone = rs.getString("phone");
        u.role = rs.getString("role");
        u.enabled = rs.getInt("enabled") == 1;
        u.createdAt = String.valueOf(rs.getTimestamp("created_at"));
        try {
            u.communityId = rs.getInt("community_id");
            u.failCount = rs.getInt("fail_count");
            u.lockUntil = rs.getTimestamp("lock_until") == null ? null : String.valueOf(rs.getTimestamp("lock_until"));
        } catch (SQLException ignored) {
            // 兼容旧结构
        }
        return u;
    }

    public User findByUsername(String username) throws SQLException {
        return queryOne("SELECT * FROM sys_user WHERE username = ?", Arrays.asList(username), this::map);
    }

    public User findById(int id) throws SQLException {
        return queryOne("SELECT * FROM sys_user WHERE id = ?", Arrays.asList(id), this::map);
    }

    public List<User> list(String role, String keyword, boolean scoped) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id, username, password, name, phone, role, enabled, created_at, community_id, fail_count, lock_until FROM sys_user WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (role != null && !role.isEmpty()) {
            sql.append(" AND role = ?");
            params.add(role);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (username LIKE ? OR name LIKE ? OR phone LIKE ?)");
            String kw = "%" + keyword + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        if (scoped && !Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY created_at DESC");
        return queryList(sql.toString(), params, this::map);
    }

    public int insert(User user) throws SQLException {
        String sql = "INSERT INTO sys_user(username, password, name, phone, role, enabled, community_id)"
                + " VALUES(?,?,?,?,?,?,?)";
        return insertAndReturnKey(sql, Arrays.asList(user.username, user.password,
                user.name, user.phone == null ? "" : user.phone, user.role,
                user.enabled ? 1 : 0,
                user.communityId == null ? Ctx.communityId() : user.communityId));
    }

    public int updateProfile(int id, String name, String phone, String role, boolean enabled) throws SQLException {
        return execute("UPDATE sys_user SET name = ?, phone = ?, role = ?, enabled = ? WHERE id = ?",
                Arrays.asList(name, phone == null ? "" : phone, role, enabled ? 1 : 0, id));
    }

    public int updatePassword(int id, String hashedPassword) throws SQLException {
        return execute("UPDATE sys_user SET password = ? WHERE id = ?", Arrays.asList(hashedPassword, id));
    }

    /** 登录失败：计数 +1 */
    public int incFailCount(int id) throws SQLException {
        return execute("UPDATE sys_user SET fail_count = fail_count + 1 WHERE id = ?", Arrays.asList(id));
    }

    /** 锁定账号到指定时间，并清零计数 */
    public int lock(int id, int minutes) throws SQLException {
        return execute("UPDATE sys_user SET lock_until = DATE_ADD(NOW(), INTERVAL ? MINUTE), fail_count = 0 WHERE id = ?",
                Arrays.asList(minutes, id));
    }

    /** 登录成功：清空失败计数与锁定 */
    public int resetFail(int id) throws SQLException {
        return execute("UPDATE sys_user SET fail_count = 0, lock_until = NULL WHERE id = ?", Arrays.asList(id));
    }

    /** 校验账号密码（供系统内其他场景复用，如修改密码） */
    public boolean verifyPassword(int id, String hashedPassword) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM sys_user WHERE id = ? AND password = ?",
                Arrays.asList(id, hashedPassword)) > 0;
    }
}