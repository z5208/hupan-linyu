package com.hupanlinyu.util;

import java.util.regex.Pattern;

/**
 * 简易 HTML 白名单过滤：用于公告富文本的存储与展示。
 * 策略：先剔除危险标签与事件属性，再移除 javascript: 协议，保留常用排版标签。
 * 说明：课程设计级别的轻量防护；生产环境建议使用 OWASP Java HTML Sanitizer。
 */
public final class HtmlSanitizer {

    private static final Pattern DANGEROUS_TAGS = Pattern.compile(
            "(?is)<\\s*(script|style|iframe|object|embed|link|meta|form|input|button)\\b[^>]*>.*?<\\s*/\\s*\\1\\s*>");
    private static final Pattern SELF_CLOSING_DANGEROUS = Pattern.compile(
            "(?is)<\\s*(script|style|iframe|object|embed|link|meta|input)\\b[^>]*/?>");
    private static final Pattern EVENT_ATTRS = Pattern.compile(
            "(?i)\\s+on\\w+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)");
    private static final Pattern JS_PROTOCOL = Pattern.compile("(?i)javascript\\s*:");
    private static final Pattern DATA_HTML = Pattern.compile("(?i)data\\s*:\\s*text/html");

    private HtmlSanitizer() {
    }

    /** 过滤 HTML，保留安全标签 */
    public static String sanitize(String html) {
        if (html == null || html.isEmpty()) {
            return "";
        }
        String out = DANGEROUS_TAGS.matcher(html).replaceAll("");
        out = SELF_CLOSING_DANGEROUS.matcher(out).replaceAll("");
        out = EVENT_ATTRS.matcher(out).replaceAll("");
        out = JS_PROTOCOL.matcher(out).replaceAll("");
        out = DATA_HTML.matcher(out).replaceAll("");
        return out.trim();
    }

    /** 去除全部标签，得到纯文本（用于列表摘要、通知内容） */
    public static String toPlainText(String html) {
        if (html == null) {
            return "";
        }
        String text = html.replaceAll("(?is)<[^>]+>", " ");
        return text.replaceAll("\\s+", " ").trim();
    }
}