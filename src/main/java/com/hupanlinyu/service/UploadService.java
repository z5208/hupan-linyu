package com.hupanlinyu.service;

import com.hupanlinyu.dao.UploadFileDao;
import com.hupanlinyu.model.UploadFile;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Ctx;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 附件上传业务：白名单校验扩展名/大小，落盘到 webapp/upload/yyyyMM，数据库记录访问路径。
 */
public class UploadService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(UploadService.class);

    /** 允许的扩展名 */
    private static final Set<String> ALLOWED_EXT = new HashSet<>(Arrays.asList(
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "pdf", "doc", "docx", "xls", "xlsx", "txt", "zip"));
    /** 单文件上限（字节），与 web.xml/@MultipartConfig 保持一致 */
    public static final long MAX_SIZE = 10L * 1024 * 1024;

    private final UploadFileDao dao = new UploadFileDao();

    /**
     * 保存上传文件。
     *
     * @param uploadRoot webapp/upload 的真实磁盘路径
     * @return 含 id / url / fileName / fileSize 的 Map
     */
    public Map<String, Object> save(Path uploadRoot, String originalName, String contentType,
                                    long size, InputStream in, String bizType, Integer bizId) {
        if (size <= 0) {
            throw new BizException("文件内容为空");
        }
        if (size > MAX_SIZE) {
            throw new BizException("文件超过 10MB 限制");
        }
        String fileName = originalName == null ? "file" : Paths.get(originalName).getFileName().toString();
        String ext = "";
        int dot = fileName.lastIndexOf('.');
        if (dot >= 0) {
            ext = fileName.substring(dot + 1).toLowerCase();
        }
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException("不支持的文件类型：" + (ext.isEmpty() ? "无扩展名" : ext));
        }
        try {
            String month = LocalDate.now().toString().substring(0, 7).replace("-", "");
            Path dir = uploadRoot.resolve(month);
            Files.createDirectories(dir);
            String stored = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path target = dir.resolve(stored);
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);

            UploadFile f = new UploadFile();
            f.bizType = bizType == null || bizType.isEmpty() ? "repair_order" : bizType;
            f.bizId = bizId;
            f.fileName = fileName;
            f.filePath = "/upload/" + month + "/" + stored;
            f.fileSize = (int) size;
            f.contentType = contentType == null ? "" : contentType;
            f.uploaderId = Ctx.userId();
            f.uploaderName = Ctx.name();
            f.id = dao.insert(f);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", f.id);
            result.put("url", f.filePath);
            result.put("fileName", f.fileName);
            result.put("fileSize", f.fileSize);
            result.put("contentType", f.contentType);
            return result;
        } catch (SQLException e) {
            log.error("附件记录写入失败 name={}", fileName, e);
            throw new BizException(500, "附件保存失败");
        } catch (Exception e) {
            log.error("附件落盘失败 name={}", fileName, e);
            throw new BizException(500, "附件保存失败");
        }
    }

    public List<UploadFile> listByBiz(String bizType, int bizId) {
        try {
            return dao.listByBiz(bizType, bizId);
        } catch (SQLException e) {
            throw new BizException(500, "附件查询失败");
        }
    }
}