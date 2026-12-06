package org.telegram.chatair;

import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 按 OpenAI 兼容协议拉取某个服务商的模型列表（GET /models）。
 *
 * 地址拼接规则：先去掉末尾的 "/" 和 "chat/completions"，再依次尝试
 * {@code <base>/models} 和 {@code <base>/v1/models}，谁先返回 200 用谁。
 * 只做只读 GET，不写任何配置。
 */
public class AiModelFetcher {

    public static class Result {
        public final List<String> models;
        public final String error;

        Result(List<String> models, String error) {
            this.models = models;
            this.error = error;
        }
    }

    public static Result fetch(String server, String apiKey) {
        String base = normalizeBase(server);
        if (TextUtils.isEmpty(base)) {
            return new Result(Collections.emptyList(), "服务器地址为空");
        }
        if (TextUtils.isEmpty(apiKey)) {
            return new Result(Collections.emptyList(), "还没填 API 密钥");
        }
        String[] candidates = new String[]{base + "/models", base + "/v1/models"};
        String lastError = null;
        for (String url : candidates) {
            try {
                List<String> models = request(url, apiKey);
                if (models != null) {
                    return new Result(models, null);
                }
            } catch (Exception e) {
                lastError = friendly(e);
            }
        }
        return new Result(Collections.emptyList(), lastError == null ? "请求失败" : lastError);
    }

    private static String friendly(Exception e) {
        if (e instanceof SocketTimeoutException) return "连接超时，检查网络或服务器地址";
        if (e instanceof UnknownHostException) return "域名解析失败：" + e.getMessage();
        if (e instanceof ConnectException) return "连不上服务器：" + e.getMessage();
        return e.getClass().getSimpleName() + (e.getMessage() != null ? ": " + e.getMessage() : "");
    }

    private static String normalizeBase(String server) {
        if (TextUtils.isEmpty(server)) return "";
        String base = server.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith("chat/completions")) {
            base = base.substring(0, base.length() - "chat/completions".length());
            while (base.endsWith("/")) {
                base = base.substring(0, base.length() - 1);
            }
        }
        return base;
    }

    private static List<String> request(String url, String apiKey) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(12000);
        conn.setRequestProperty("Accept", "application/json");
        if (!TextUtils.isEmpty(apiKey)) {
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
        }
        int code = conn.getResponseCode();
        if (code != 200) {
            conn.disconnect();
            return null;
        }
        StringBuilder sb = new StringBuilder();
        try (InputStream is = conn.getInputStream();
             BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
        } finally {
            conn.disconnect();
        }
        JSONObject root = new JSONObject(sb.toString());
        JSONArray data = root.optJSONArray("data");
        if (data == null) data = root.optJSONArray("models");
        if (data == null) return null;
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < data.length(); i++) {
            Object item = data.get(i);
            String id = null;
            if (item instanceof JSONObject) {
                id = ((JSONObject) item).optString("id", null);
                if (TextUtils.isEmpty(id)) id = ((JSONObject) item).optString("name", null);
            } else if (item != null) {
                id = String.valueOf(item);
            }
            if (!TextUtils.isEmpty(id) && !ids.contains(id)) {
                ids.add(id);
            }
        }
        Collections.sort(ids);
        return ids;
    }
}