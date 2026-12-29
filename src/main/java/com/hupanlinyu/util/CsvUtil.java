package com.hupanlinyu.util;

import java.util.List;

/**
 * CSV 导出工具：生成带 UTF-8 BOM 的 CSV（Excel 打开中文不乱码）。
 * 说明：不引入 POI，降低依赖体积；如需 xlsx 可后续替换为 EasyExcel。
 */
public final class CsvUtil {

    private CsvUtil() {
    }

    /** 单元格转义：包含逗号/引号/换行时用双引号包裹，内部引号加倍 */
    public static String cell(Object value) {
        if (value == null) {
            return "";
        }
        String s = String.valueOf(value);
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    /** 拼一行 */
    public static String row(Object... cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(cell(cells[i]));
        }
        return sb.append("\r\n").toString();
    }

    /** 生成完整 CSV 文本（含 BOM 与表头） */
    public static String build(List<String> headers, List<Object[]> rows) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append(String.join(",", headers)).append("\r\n");
        for (Object[] r : rows) {
            sb.append(row(r));
        }
        return sb.toString();
    }

    /** 文件名安全化（避免响应头中文乱码，统一用 ASCII 文件名） */
    public static String fileName(String prefix, String ext) {
        return prefix + "-" + System.currentTimeMillis() + "." + ext;
    }
}