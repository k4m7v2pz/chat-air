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
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 按各家协议拉取模型列表（只读 GET，不写任何配置）。
 *
 * <ul>
 *   <li>{@link #PROTOCOL_OPENAI}：GET {@code <base>/models}（Bearer），失败再试 {@code <base>/v1/models}</li>
 *   <li>{@link #PROTOCOL_GEMINI}：GET {@code <base>/v1beta/models?key=}，返回的 name 去掉 "models/" 前缀</li>
 *   <li>{@link #PROTOCOL_ANTHROPIC}：GET {@code <base>/v1/models}（x-api-key + anthropic-version）</li>
 * </ul>
 */
public class AiModelFetcher {

    public static final int PROTOCOL_OPENAI = 0;
    public static final int PROTOCOL_GEMINI = 1;
    public static final int PROTOCOL_ANTHROPIC = 2;

    public static class Result {
        public final List<String> models;
        public final String error;

        Result(List<String> models, String error) {
            this.models = models;
            this.error = error;
        }
    }

    public static Result fetch(String server, String apiKey) {
        return fetch(server, apiKey, PROTOCOL_OPENAI);
    }

    public static Result fetch(String server, String apiKey, int protocol) {
        String base = normalizeBase(server);
        if (TextUtils.isEmpty(base)) {
            return new Result(Collections.emptyList(), "服务器地址为空");
        }
        if (TextUtils.isEmpty(apiKey)) {
            return new Result(Collections.emptyList(), "还没填 API 密钥");
        }
        String[] candidates = buildCandidates(base, apiKey, protocol);
        String lastError = null;
        for (String url : candidates) {
            try {
                List<String> models = request(url, apiKey, protocol);
                if (models != null) {
                    return new Result(models, null);
                }
            } catch (Exception e) {
                lastError = friendly(e);
            }
        }
        return new Result(Collections.emptyList(), lastError == null ? "请求失败" : lastError);
    }

    private static String[] buildCandidates(String base, String apiKey, int protocol) {
        String key = "";
        try {
            key = URLEncoder.encode(apiKey, "UTF-8");
        } catch (Exception ignored) {
        }
        switch (protocol) {
            case PROTOCOL_GEMINI: {
                String b = base;
                if (b.endsWith("/v1beta")) b = b.substring(0, b.length() - "/v1beta".length());
                return new String[]{b + "/v1beta/models?pageSize=200&key=" + key};
            }
            case PROTOCOL_ANTHROPIC: {
                String b = base;
                if (b.endsWith("/v1")) b = b.substring(0, b.length() - "/v1".length());
                return new String[]{b + "/v1/models?limit=1000"};
            }
            default:
                return new String[]{base + "/models", base + "/v1/models"};
        }
    }

    private static String friendly(Exception e) {
        if (e instanceof SocketTimeoutException) return "连接超时，检查网络或服务器地址";
        if (e instanceof UnknownHostException) return "域名解析失败：" + e.getMessage();
        if (e instanceof ConnectException) return "连不上服务器：" + e.getMessage();
        String msg = e.getMessage();
        if (msg != null && msg.startsWith("HTTP ")) return msg;
        return e.getClass().getSimpleName() + (msg != null ? ": " + msg : "");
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

    private static List<String> request(String url, String apiKey, int protocol) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(12000);
        conn.setRequestProperty("Accept", "application/json");
        if (protocol == PROTOCOL_ANTHROPIC) {
            conn.setRequestProperty("x-api-key", apiKey);
            conn.setRequestProperty("anthropic-version", "2023-06-01");
        } else if (protocol != PROTOCOL_GEMINI) {
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
        }
        int code = conn.getResponseCode();
        if (code != 200) {
            String detail = read(conn.getErrorStream());
            conn.disconnect();
            throw new Exception("HTTP " + code + (TextUtils.isEmpty(detail) ? "" : "：" + shorten(detail)));
        }
        String body;
        try {
            body = read(conn.getInputStream());
        } finally {
            conn.disconnect();
        }
        JSONObject root = new JSONObject(body);
        JSONArray data = root.optJSONArray("data");
        if (data == null) data = root.optJSONArray("models");
        if (data == null) return null;
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < data.length(); i++) {
            Object item = data.get(i);
            if (!(item instanceof JSONObject)) {
                if (item != null) addId(ids, String.valueOf(item));
                continue;
            }
            JSONObject obj = (JSONObject) item;
            if (protocol == PROTOCOL_GEMINI) {
                // Gemini 只列真正能生成内容的模型
                JSONArray methods = obj.optJSONArray("supportedGenerationMethods");
                if (methods != null) {
                    boolean ok = false;
                    for (int m = 0; m < methods.length(); m++) {
                        if ("generateContent".equals(methods.optString(m))) {
                            ok = true;
                            break;
                        }
                    }
                    if (!ok) continue;
                }
                String name = obj.optString("name", null);
                if (TextUtils.isEmpty(name)) name = obj.optString("id", null);
                if (name != null && name.startsWith("models/")) {
                    name = name.substring("models/".length());
                }
                addId(ids, name);
            } else {
                String id = obj.optString("id", null);
                if (TextUtils.isEmpty(id)) id = obj.optString("name", null);
                addId(ids, id);
            }
        }
        Collections.sort(ids);
        return ids;
    }

    private static void addId(List<String> ids, String id) {
        if (!TextUtils.isEmpty(id) && !ids.contains(id)) {
            ids.add(id);
        }
    }

    private static String read(InputStream is) {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (InputStream in = is; BufferedReader br = new BufferedReader(new InputStreamReader(in))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
        } catch (Exception ignored) {
        }
        return sb.toString();
    }

    private static String shorten(String s) {
        s = s.trim();
        return s.length() > 160 ? s.substring(0, 160) + "…" : s;
    }
}