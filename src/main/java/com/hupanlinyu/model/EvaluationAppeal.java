package com.hupanlinyu.model;

/**
 * 评价申诉（表 evaluation_appeal）。status：0待处理 / 1已受理 / 2已驳回。
 */
public class EvaluationAppeal {

    public Integer id;
    public Integer evaluationId;
    public String applicantName;
    public String reason;
    public Integer status;
    public String reply;
    public String createdAt;
    public String handledAt;
}