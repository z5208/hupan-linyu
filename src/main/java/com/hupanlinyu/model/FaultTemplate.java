package com.hupanlinyu.model;

/**
 * 报修模板/常见故障（表 fault_template）：业主选择故障类型后可一键带出描述。
 */
public class FaultTemplate {

    public Integer id;
    public String faultType;
    public String title;
    public String content;
    public Integer sortNo;
    public Integer enabled;
}