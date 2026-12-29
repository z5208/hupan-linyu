package com.hupanlinyu.model;

/**
 * 系统账号实体（表 sys_user）。
 * v2 新增：communityId（所属小区，0=全部）、failCount、lockUntil（登录安全）。
 */
public class User {

    public Integer id;
    public String username;
    public String password;
    public String name;
    public String phone;
    public String role;
    public boolean enabled;
    public String createdAt;
    public Integer communityId;
    public Integer failCount;
    public String lockUntil;

    public User() {
    }

    public User(Integer id, String username, String name, String role) {
        this.id = id;
        this.username = username;
        this.name = name;
        this.role = role;
    }
}