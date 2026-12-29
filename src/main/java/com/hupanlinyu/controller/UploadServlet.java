package com.hupanlinyu.controller;

import com.hupanlinyu.service.UploadService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

/**
 * 附件上传接口：POST /api/upload（multipart/form-data）
 * 参数：file（必填）、bizType（repair_order/archive/notice）、bizId（可选）
 * 限制：单文件 10MB、扩展名白名单（见 UploadService）。
 */
@WebServlet("/api/upload")
@MultipartConfig(maxFileSize = 10L * 1024 * 1024, maxRequestSize = 20L * 1024 * 1024, fileSizeThreshold = 1024 * 1024)
public class UploadServlet extends BaseServlet {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(UploadServlet.class);

    private final UploadService service = new UploadService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        requireRole(req, Constants.ROLE_SYSADMIN, Constants.ROLE_LOGISTICS,
                Constants.ROLE_WORKER, Constants.ROLE_OWNER, Constants.ROLE_DISPATCHER,
                Constants.ROLE_SECURITY, Constants.ROLE_GREENING, Constants.ROLE_EQUIPMENT);
        Part part;
        try {
            part = req.getPart("file");
        } catch (Exception e) {
            throw new BizException(400, "未找到上传文件");
        }
        if (part == null || part.getSize() == 0) {
            throw new BizException(400, "未找到上传文件");
        }
        String bizType = param(req, "bizType");
        int bizId = parseId(param(req, "bizId"));
        String root = req.getServletContext().getRealPath("/upload");
        if (root == null) {
            throw new BizException(500, "上传目录不可用（应用需以解压目录方式部署）");
        }
        Path uploadRoot = Paths.get(root);
        try (InputStream in = part.getInputStream()) {
            return service.save(uploadRoot, part.getSubmittedFileName(), part.getContentType(),
                    part.getSize(), in, bizType, bizId <= 0 ? null : bizId);
        }
    }

    private int parseId(String s) {
        if (s == null || s.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}