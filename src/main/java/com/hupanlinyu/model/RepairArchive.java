package com.hupanlinyu.model;

/**
 * 维修留档实体（表 repair_archive）。列映射：order_id->orderId, order_no->orderNo,
 * worker_id->workerId, worker_name->workerName, repair_time->repairTime。
 * materials（使用物资）、photos 为 JSON 文本。
 */
public class RepairArchive {

    public Integer id;
    public Integer orderId;
    public String orderNo;
    public Integer workerId;
    public String workerName;
    public String content;
    public String materials;
    public String repairTime;
    public String photos;
    /** 冗余展示字段（非表列：楼栋/房号/故障类型，检索与详情时回填） */
    public String building;
    public String room;
    public String faultType;
}