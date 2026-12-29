package com.hupanlinyu.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 密码摘要工具：MD5（32 位小写十六进制）。
 * 课程设计级密码存储方案（概要 §7 要求密码不得明文存储）；
 * 生产环境建议升级为 BCrypt，替换点仅限本类与 AuthService 登录/写入处。
 */
public final class MD5Util {

    private MD5Util() {
    }

    public static String md5(String input) {
        if (input == null) {
            return null;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(32);
            for (byte b : digest) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("MD5 摘要计算失败", e);
        }
    }
}