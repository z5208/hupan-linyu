package com.hupanlinyu.dao;

import com.hupanlinyu.model.UploadFile;
import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 附件数据访问（表 upload_file）。
 */
public class UploadFileDao extends BaseDao {

    private UploadFile map(ResultSet rs) throws SQLException {
        UploadFile f = new UploadFile();
        f.id = rs.getInt("id");
        f.communityId = rs.getInt("community_id");
        f.bizType = rs.getString("biz_type");
        f.bizId = rs.getObject("biz_id") == null ? null : rs.getInt("biz_id");
        f.fileName = rs.getString("file_name");
        f.filePath = rs.getString("file_path");
        f.fileSize = rs.getInt("file_size");
        f.contentType = rs.getString("content_type");
        f.uploaderId = rs.getObject("uploader_id") == null ? null : rs.getInt("uploader_id");
        f.uploaderName = rs.getString("uploader_name");
        f.createdAt = String.valueOf(rs.getTimestamp("created_at"));
        return f;
    }

    public int insert(UploadFile f) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO upload_file(community_id, biz_type, biz_id, file_name, file_path, file_size, content_type, uploader_id, uploader_name)"
                        + " VALUES(?,?,?,?,?,?,?,?,?)",
                Arrays.asList(f.communityId == null ? Ctx.communityId() : f.communityId,
                        f.bizType, f.bizId, f.fileName, f.filePath,
                        f.fileSize == null ? 0 : f.fileSize,
                        f.contentType == null ? "" : f.contentType,
                        f.uploaderId, f.uploaderName == null ? "" : f.uploaderName));
    }

    public List<UploadFile> listByBiz(String bizType, int bizId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM upload_file WHERE biz_type = ? AND biz_id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(bizType, bizId));
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY id DESC");
        return queryList(sql.toString(), params, this::map);
    }

    public List<UploadFile> listByBizType(String bizType, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM upload_file WHERE biz_type = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(bizType));
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY id DESC LIMIT ?");
        params.add(limit);
        return queryList(sql.toString(), params, this::map);
    }

    public UploadFile findById(int id) throws SQLException {
        return queryOne("SELECT * FROM upload_file WHERE id = ?", Arrays.asList(id), this::map);
    }

    public int bindBiz(int id, int bizId) throws SQLException {
        return execute("UPDATE upload_file SET biz_id = ? WHERE id = ?", Arrays.asList(bizId, id));
    }
}