package com.hupanlinyu.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * JSON 工具：Gson 封装 + 请求体读取 + 统一响应写出（UTF-8）。
 */
public final class JsonUtil {

    private static final Gson GSON = new GsonBuilder().serializeNulls().disableHtmlEscaping().create();

    private JsonUtil() {
    }

    public static Gson gson() {
        return GSON;
    }

    /** 读取请求 JSON body 为 JsonObject（传参统一走 JSON body） */
    public static JsonObject readBody(HttpServletRequest request) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(request.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            if (sb.length() == 0) {
                return new JsonObject();
            }
            JsonElement el = JsonParser.parseString(sb.toString());
            return el.isJsonObject() ? el.getAsJsonObject() : new JsonObject();
        }
    }

    /** 输出 JSON（显式声明 application/json;charset=UTF-8） */
    public static void write(HttpServletResponse response, Object data) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        out.print(GSON.toJson(data));
        out.flush();
    }
}