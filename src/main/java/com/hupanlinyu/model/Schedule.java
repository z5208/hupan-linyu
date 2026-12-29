package com.hupanlinyu.model;

/**
 * 排班实体（表 schedule）。列映射：worker_id->workerId, worker_name->workerName。
 * 班次 shift：MORNING早班/EVENING晚班/NIGHT夜班。
 */
public class Schedule {

    public Integer id;
    public Integer workerId;
    public String workerName;
    public String date;   // yyyy-MM-dd
    public String shift;
    public String phone;
    public String note;
    public Integer adjusted;
}