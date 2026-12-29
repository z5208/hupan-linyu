package com.hupanlinyu.model;

/**
 * 回访整改记录（表 follow_up_record）：一条评价可对应多次回访，形成整改闭环。
 */
public class FollowUpRecord {

    public Integer id;
    public Integer evaluationId;
    public String operatorName;
    public String result;
    public String note;
    public String createdAt;
}