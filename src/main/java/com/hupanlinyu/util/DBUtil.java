package com.hupanlinyu.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * 数据库访问工具：HikariCP 连接池 + 线程绑定事务。
 * 事务边界在 Service 层显式声明：beginTx() -> 操作 -> commitTx()/rollbackTx()。
 * 说明：连接池参数集中在 db.properties（可覆盖默认值），业务代码无需感知。
 */
public final class DBUtil {

    private static final Properties PROPS = new Properties();
    private static final ThreadLocal<Connection> TX_CONN = new ThreadLocal<>();
    /** 连接池（静态初始化一次，上下文销毁时关闭） */
    private static final HikariDataSource DATA_SOURCE;

    static {
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new ExceptionInInitializerError("未找到 db.properties（classpath 根目录）");
            }
            PROPS.load(in);
            HikariConfig cfg = new HikariConfig();
            cfg.setDriverClassName(PROPS.getProperty("db.driver", "com.mysql.cj.jdbc.Driver"));
            cfg.setJdbcUrl(PROPS.getProperty("db.url"));
            cfg.setUsername(PROPS.getProperty("db.username"));
            cfg.setPassword(PROPS.getProperty("db.password"));
            cfg.setPoolName("hupan-linyu-pool");
            cfg.setMaximumPoolSize(intProp("db.pool.maxSize", 10));
            cfg.setMinimumIdle(intProp("db.pool.minIdle", 2));
            cfg.setConnectionTimeout(longProp("db.pool.connectionTimeoutMs", 10000L));
            cfg.setIdleTimeout(longProp("db.pool.idleTimeoutMs", 600000L));
            cfg.setMaxLifetime(longProp("db.pool.maxLifetimeMs", 1800000L));
            cfg.setConnectionTestQuery("SELECT 1");
            DATA_SOURCE = new HikariDataSource(cfg);
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static int intProp(String key, int def) {
        try {
            return Integer.parseInt(PROPS.getProperty(key, String.valueOf(def)).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static long longProp(String key, long def) {
        try {
            return Long.parseLong(PROPS.getProperty(key, String.valueOf(def)).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private DBUtil() {
    }

    /** 获取连接：事务进行中返回事务连接，否则从连接池借出 */
    public static Connection getConnection() throws SQLException {
        Connection tx = TX_CONN.get();
        if (tx != null && !tx.isClosed()) {
            return tx;
        }
        return DATA_SOURCE.getConnection();
    }

    /** 开启事务：关闭自动提交，绑定到当前线程 */
    public static Connection beginTx() throws SQLException {
        Connection conn = DATA_SOURCE.getConnection();
        conn.setAutoCommit(false);
        TX_CONN.set(conn);
        return conn;
    }

    /** 提交并归还连接 */
    public static void commitTx() throws SQLException {
        Connection conn = TX_CONN.get();
        if (conn != null) {
            try {
                conn.commit();
            } finally {
                restoreAutoCommit(conn);
            }
        }
        endTx();
    }

    /** 回滚并归还连接 */
    public static void rollbackTx() {
        Connection conn = TX_CONN.get();
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // 回滚失败不覆盖原始异常
            } finally {
                restoreAutoCommit(conn);
            }
        }
        endTx();
    }

    private static void restoreAutoCommit(Connection conn) {
        try {
            conn.setAutoCommit(true);
        } catch (SQLException ignored) {
            // 归还前恢复失败由连接池丢弃该连接
        }
    }

    private static void endTx() {
        Connection conn = TX_CONN.get();
        TX_CONN.remove();
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
                // ignore
            }
        }
    }

    /** 当前线程是否处于事务中（DAO 据此决定是否自行归还连接；内部使用） */
    private static boolean inTransaction() {
        Connection tx = TX_CONN.get();
        if (tx == null) {
            return false;
        }
        try {
            return !tx.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * 当前连接是否由 DAO 自行归还（非事务场景）。
     * 提供正向语义，避免调用方到处写 {@code !isInTx()}。
     */
    public static boolean noTransaction() {
        return !inTransaction();
    }


    public static void close(ResultSet rs, Statement st, Connection conn) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException ignored) {
                // ignore
            }
        }
        if (st != null) {
            try {
                st.close();
            } catch (SQLException ignored) {
                // ignore
            }
        }
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
                // ignore
            }
        }
    }

    /** 应用关闭时释放连接池（由 ContextListener 调用） */
    public static void shutdown() {
        if (DATA_SOURCE != null && !DATA_SOURCE.isClosed()) {
            DATA_SOURCE.close();
        }
    }
}