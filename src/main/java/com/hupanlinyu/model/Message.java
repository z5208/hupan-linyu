package com.hupanlinyu.model;

/**
 * 站内消息（表 message）。列映射：recipient_id->recipientId, recipient_role->recipientRole,
 * read_flag->readFlag, created_at->createdAt, community_id->communityId, biz_type->bizType, biz_id->bizId。
 */
public class Message {

    public Integer id;
    public Integer communityId;
    public Integer recipientId;
    public String recipientRole;
    public String type;
    public String title;
    public String content;
    public String bizType;
    public Integer bizId;
    public Integer readFlag;
    public String createdAt;
}