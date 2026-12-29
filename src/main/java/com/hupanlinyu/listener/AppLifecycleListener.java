package com.hupanlinyu.listener;

import com.hupanlinyu.util.DBUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * 应用生命周期监听：容器停止时关闭 HikariCP 连接池，避免线程与连接泄漏。
 */
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AppLifecycleListener.class);

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        log.info("湖畔林语后勤管理平台启动");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        try {
            DBUtil.shutdown();
            log.info("连接池已关闭");
        } catch (Exception e) {
            log.warn("关闭连接池失败", e);
        }
    }
}