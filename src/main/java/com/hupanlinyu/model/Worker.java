package com.hupanlinyu.model;

/**
 * 维修人员实体（表 worker）。列映射：user_id->userId, skill_level->skillLevel。
 */
public class Worker {

    public Integer id;
    public Integer userId;
    public String name;
    public String trade;
    public String phone;
    public String skillLevel;
    // v5 人员档案扩展
    public String staffNo;
    public String hireDate;
    public String idLast4;
    public String emergencyContact;
    public Integer status;
}
