package com.hupanlinyu.model;

/**
 * 上传附件（表 upload_file）。列映射：community_id->communityId, biz_type->bizType, biz_id->bizId,
 * file_name->fileName, file_path->filePath, file_size->fileSize, content_type->contentType,
 * uploader_id->uploaderId, uploader_name->uploaderName, created_at->createdAt。
 */
public class UploadFile {

    public Integer id;
    public Integer communityId;
    public String bizType;
    public Integer bizId;
    public String fileName;
    public String filePath;
    public Integer fileSize;
    public String contentType;
    public Integer uploaderId;
    public String uploaderName;
    public String createdAt;
}