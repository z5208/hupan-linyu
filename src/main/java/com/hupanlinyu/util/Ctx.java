package com.hupanlinyu.util;

/**
 * 请求上下文（ThreadLocal）：由 AuthFilter 在请求进入时写入、请求结束时清除。
 * 供 DAO/Service 在不改方法签名的前提下获取"当前用户/角色/所属小区"，实现数据范围收窄与多小区隔离。
 */
public final class Ctx {

    private static final ThreadLocal<Integer> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> ROLE = new ThreadLocal<>();
    private static final ThreadLocal<String> NAME = new ThreadLocal<>();
    private static final ThreadLocal<Integer> COMMUNITY_ID = new ThreadLocal<>();

    private Ctx() {
    }

    public static void set(Integer userId, String role, String name, Integer communityId) {
        USER_ID.set(userId);
        ROLE.set(role);
        NAME.set(name);
        COMMUNITY_ID.set(communityId);
    }

    public static Integer userId() {
        return USER_ID.get();
    }

    public static String role() {
        return ROLE.get();
    }

    public static String name() {
        return NAME.get();
    }

    /** 当前小区（0 表示"全部小区"，系统管理员默认） */
    public static int communityId() {
        Integer v = COMMUNITY_ID.get();
        return v == null ? 1 : v;
    }

    public static boolean allCommunity() {
        return communityId() == 0;
    }

    public static void clear() {
        USER_ID.remove();
        ROLE.remove();
        NAME.remove();
        COMMUNITY_ID.remove();
    }
}