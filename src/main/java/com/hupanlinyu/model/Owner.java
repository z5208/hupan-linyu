package com.hupanlinyu.model;

/**
 * 业主实体（表 owner）。列映射：user_id->userId, registered_at->registeredAt。
 */
public class Owner {

    public Integer id;
    public Integer userId;
    public String name;
    public String building;
    public String room;
    public String phone;
    public String registeredAt;
}