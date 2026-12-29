package com.hupanlinyu.model;

/**
 * 突发情况优先级等级实体（表 urgent_level；扩展表，等级可配置）。
 * 列映射：level_key->levelKey, response_hours->responseHours。
 */
public class UrgentLevel {

    public Integer id;
    public String levelKey;
    public String label;
    public String color;
    public Double responseHours;
    public String description;
    public Integer enabled;
}