package com.hupanlinyu.dao;

import com.hupanlinyu.util.DBUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据访问基类：统一"取连接 → 预编译 → 绑定参数 → 映射 → 归还连接"的模板，
 * 子类只关注 SQL 与 ResultSet 映射，消除各 DAO 中重复的连接管理样板代码。
 */
public abstract class BaseDao {

    /** 行映射器 */
    protected interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    /** 查询列表 */
    protected <T> List<T> queryList(String sql, List<Object> params, RowMapper<T> mapper) throws SQLException {
        Connection conn = DBUtil.getConnection();
        List<T> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapper.map(rs));
                }
            }
        } finally {
            release(conn);
        }
        return list;
    }

    /** 查询单条（无结果返回 null） */
    protected <T> T queryOne(String sql, List<Object> params, RowMapper<T> mapper) throws SQLException {
        List<T> list = queryList(sql, params, mapper);
        return list.isEmpty() ? null : list.get(0);
    }

    /** 执行增删改，返回影响行数 */
    protected int execute(String sql, List<Object> params) throws SQLException {
        Connection conn = DBUtil.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } finally {
            release(conn);
        }
    }

    /** 执行插入并返回自增主键 */
    protected int insertAndReturnKey(String sql, List<Object> params) throws SQLException {
        Connection conn = DBUtil.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        } finally {
            release(conn);
        }
    }

    /** 查询 count(*) */
    protected int queryCount(String sql, List<Object> params) throws SQLException {
        Connection conn = DBUtil.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } finally {
            release(conn);
        }
    }

    /** 参数绑定：1 起下标 */
    protected void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    /** 事务内不归还连接（由 Service 统一提交/回滚后归还） */
    private void release(Connection conn) {
        if (DBUtil.noTransaction()) {
            DBUtil.close(null, null, conn);
        }
    }
}