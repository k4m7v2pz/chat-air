package org.telegram.chatair;

import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;

import java.util.ArrayList;
import java.util.List;

/**
 * 本地长期记忆 + 提示词协议式"工具调用"。
 * 不依赖 OpenAI function calling：把工具说明写进 system prompt，模型输出 ```tool {...}``` 块，
 * 客户端在生成结束后解析、执行，并把这段块从气泡正文里剥掉。
 */
public class ChatAirMemory {

    private static final String PREFS = "air_memory";
    private static final String KEY_ITEMS = "memories_v1";
    private static final String KEY_ENABLED = "enabled";

    public static class Item {
        public int id;
        public String text;
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, 0);
    }

    public static boolean isEnabled() {
        return prefs().getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static synchronized List<Item> list() {
        ArrayList<Item> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs().getString(KEY_ITEMS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item item = new Item();
                item.id = o.optInt("id", i + 1);
                item.text = o.optString("text", "");
                if (!TextUtils.isEmpty(item.text)) {
                    out.add(item);
                }
            }
        } catch (Exception ignore) {
        }
        return out;
    }

    private static synchronized void save(List<Item> items) {
        JSONArray arr = new JSONArray();
        try {
            for (Item item : items) {
                JSONObject o = new JSONObject();
                o.put("id", item.id);
                o.put("text", item.text);
                arr.put(o);
            }
        } catch (Exception ignore) {
        }
        prefs().edit().putString(KEY_ITEMS, arr.toString()).apply();
    }

    public static synchronized void add(String text) {
        if (TextUtils.isEmpty(text)) return;
        text = text.trim();
        List<Item> items = list();
        for (Item item : items) {
            if (item.text.equals(text)) return;
        }
        Item item = new Item();
        item.text = text;
        int maxId = 0;
        for (Item it : items) maxId = Math.max(maxId, it.id);
        item.id = maxId + 1;
        items.add(item);
        save(items);
    }

    public static synchronized boolean deleteById(int id) {
        List<Item> items = list();
        boolean removed = items.removeIf(item -> item.id == id);
        if (removed) save(items);
        return removed;
    }

    public static synchronized int deleteByKeyword(String keyword) {
        if (TextUtils.isEmpty(keyword)) return 0;
        List<Item> items = list();
        int before = items.size();
        items.removeIf(item -> item.text.contains(keyword));
        int removed = before - items.size();
        if (removed > 0) save(items);
        return removed;
    }

    public static synchronized void clear() {
        prefs().edit().remove(KEY_ITEMS).apply();
    }

    /** 拼到 system prompt 后面；关闭或无记忆时只给工具说明 */
    public static String augmentPrompt(String prompt) {
        if (!isEnabled()) {
            return prompt;
        }
        StringBuilder sb = new StringBuilder();
        if (!TextUtils.isEmpty(prompt)) {
            sb.append(prompt).append("\n\n");
        }
        sb.append("【记忆工具】\n")
                .append("你可以把需要长期记住的事情写进本地记忆。调用方式：单独输出一个 tool 代码块，内容必须是合法 JSON，不要加注释：\n")
                .append("```tool\n{\"name\":\"memory_save\",\"text\":\"要记住的一句话\"}\n```\n")
                .append("可用工具：\n")
                .append("- memory_save：把 text 存为长期记忆，一句话，不超过 200 字\n")
                .append("- memory_delete：模糊删除，key 为关键词，删除包含该关键词的记忆\n")
                .append("- memory_list：列出全部记忆，可不传参数\n")
                .append("规则：需要记忆时才输出工具块，一次只调用一个；调用后正常继续回答，不要在正文里解释这个代码块；不要主动保存用户的临时请求。\n");

        List<Item> items = list();
        if (!items.isEmpty()) {
            sb.append("当前记忆：\n");
            for (Item item : items) {
                sb.append("- [").append(item.id).append("] ").append(item.text).append("\n");
            }
        }
        return sb.toString();
    }

    /**
     * 显示用：把 tool 块从正文里剥掉（不执行）。历史消息重载时也走这里。
     */
    public static String stripToolBlockForDisplay(String content) {
        if (TextUtils.isEmpty(content) || !content.contains("```tool")) {
            return content;
        }
        int start = content.indexOf("```tool");
        int end = content.indexOf("```", start + 7);
        String before = content.substring(0, start);
        String after = end < 0 ? "" : content.substring(Math.min(content.length(), end + 3));
        String cleaned = (before + after).trim();
        if (cleaned.isEmpty()) {
            return "已记住。";
        }
        return cleaned;
    }

    /** 工具执行结果：剥掉工具块后的正文 + 给用户看的一行回执 */
    public static class ToolResult {
        public String content;
        public String notice;
        public boolean ok = true;
    }

    /**
     * 生成结束后调用：解析正文里的 tool 块并执行，返回剥掉工具块后的正文。
     */
    public static String executeToolBlockIfAny(String content) {
        return executeToolBlock(content).content;
    }

    /**
     * 生成结束后调用：解析正文里的 tool 块并执行，同时给出回执文案。
     */
    public static ToolResult executeToolBlock(String content) {
        ToolResult result = new ToolResult();
        result.content = content;
        if (!isEnabled() || TextUtils.isEmpty(content) || !content.contains("```tool")) {
            return result;
        }
        int start = content.indexOf("```tool");
        int jsonStart = content.indexOf('{', start);
        int end = content.indexOf("```", start + 7);
        if (jsonStart < 0) {
            return result;
        }
        if (end < 0) {
            end = content.length();
        }
        String json = content.substring(jsonStart, end).trim();
        // JSON 后面可能还有 ``` 残留
        int brace = json.lastIndexOf('}');
        if (brace > 0) {
            json = json.substring(0, brace + 1);
        }

        String before = content.substring(0, start);
        String after = end < content.length() ? content.substring(Math.min(content.length(), end + 3)) : "";

        try {
            JSONObject obj = new JSONObject(json);
            String name = obj.optString("name", "");
            if ("memory_save".equals(name)) {
                String text = obj.optString("text", "").trim();
                if (TextUtils.isEmpty(text)) {
                    result.ok = false;
                    result.notice = "记忆保存失败：text 为空";
                } else if (contains(text)) {
                    result.notice = "记忆已存在：" + text;
                } else {
                    add(text);
                    result.notice = "已存入记忆：" + clip(text);
                }
            } else if ("memory_delete".equals(name)) {
                String key = obj.optString("key", obj.optString("text", "")).trim();
                if (TextUtils.isEmpty(key)) {
                    result.ok = false;
                    result.notice = "删除记忆失败：没给关键词";
                } else {
                    int removed = deleteByKeyword(key);
                    if (removed > 0) {
                        result.notice = "已删除 " + removed + " 条记忆（关键词：" + clip(key) + "）";
                    } else {
                        result.ok = false;
                        result.notice = "没有匹配的记忆（关键词：" + clip(key) + "）";
                    }
                }
            } else if ("memory_list".equals(name)) {
                result.notice = "已读取 " + list().size() + " 条记忆";
            } else {
                result.ok = false;
                result.notice = "未知工具：" + (TextUtils.isEmpty(name) ? "（空）" : name);
            }
        } catch (Exception e) {
            result.ok = false;
            result.notice = "工具调用失败：JSON 解析不了";
            return result;
        }

        String cleaned = (before + after).trim();
        if (cleaned.isEmpty()) {
            cleaned = result.ok ? "已记住。" : "操作没成功。";
        }
        result.content = cleaned;
        return result;
    }

    private static boolean contains(String text) {
        for (Item item : list()) {
            if (item.text.equals(text)) return true;
        }
        return false;
    }

    private static String clip(String text) {
        return text.length() > 40 ? text.substring(0, 40) + "…" : text;
    }
}
