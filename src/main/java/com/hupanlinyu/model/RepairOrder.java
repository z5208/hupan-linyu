package com.hupanlinyu.model;

/**
 * 报修工单实体（表 repair_order；概要 §8 核心表）。
 * 列映射：order_no->orderNo, owner_id->ownerId, owner_name->ownerName, fault_type->faultType,
 * assigned_worker_id->assignedWorkerId, assigned_worker_name->assignedWorkerName,
 * accepted_at->acceptedAt, dispatched_at->dispatchedAt, started_at->startedAt,
 * finished_at->finishedAt, archive_id->archiveId, created_at->createdAt,
 * cancel_at->cancelAt, cancel_reason->cancelReason, cancel_by->cancelBy,
 * community_id->communityId。
 * 约定：status 0待处理/1处理中/2已完成/3已取消；priority 0普通/1紧急/2特急。
 * photos、log 为 JSON 文本（由 Service 层解析组装）。
 */
public class RepairOrder {

    public Integer id;
    public String orderNo;
    public Integer ownerId;
    public String ownerName;
    public String building;
    public String room;
    public String faultType;
    public String description;
    public String photos;
    public Integer priority;
    public Integer status;
    public Integer draft;
    public Integer assignedWorkerId;
    public String assignedWorkerName;
    public String acceptedAt;
    public String dispatchedAt;
    public String startedAt;
    public String finishedAt;
    public Integer archiveId;
    public String log;
    public String createdAt;
    public Integer communityId;

    // 验收/返修（v5）
    public Integer ownerAccepted;
    public String acceptedTime;
    public String acceptNote;
    public Integer parentOrderId;

    // 取消信息（v2）
    public String cancelAt;
    public String cancelReason;
    public String cancelBy;
}