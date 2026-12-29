package com.hupanlinyu.model;

/**
 * 业主评价实体（表 evaluation）。列映射：order_id->orderId, order_no->orderNo,
 * owner_name->ownerName, follow_up->followUp, follow_up_note->followUpNote。
 */
public class Evaluation {

    public Integer id;
    public Integer orderId;
    public String orderNo;
    public String ownerName;
    public Integer score;
    public String content;
    public String time;
    public Integer followUp;
    public String followUpNote;
}