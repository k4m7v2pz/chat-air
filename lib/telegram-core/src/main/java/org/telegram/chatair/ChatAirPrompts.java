package org.telegram.chatair;

import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;

/**
 * 提示词抽屉的本地存储。
 *
 * 与 PromptListActivity 共用同一个 prefs 键，用户从消息长按「存到提示词抽屉」倒进来的内容，
 * 会和抽屉里手动新建的那些放在一起，编号继续往后排。
 */
public class ChatAirPrompts {

    /** 与 PromptListActivity.PROMPTS_PREFS_KEY 保持一致。 */
    public static final String PREFS_KEY = "air_prompts_v1";
    private static final int PROMPT_NUM_BASE = 1000;

    /** 把一段文本存成一条提示词。返回是否成功。 */
    public static boolean save(String title, String content) {
        if (TextUtils.isEmpty(content)) {
            return false;
        }
        try {
            JSONArray array = new JSONArray();
            String raw = MessagesController.getGlobalMainSettings().getString(PREFS_KEY, null);
            if (!TextUtils.isEmpty(raw)) {
                JSONArray old = new JSONArray(raw);
                for (int i = 0; i < old.length(); i++) {
                    JSONObject o = old.optJSONObject(i);
                    if (o != null) {
                        array.put(o);
                    }
                }
            }
            int max = PROMPT_NUM_BASE;
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.optJSONObject(i);
                if (o != null && o.optInt("num", 0) > max) {
                    max = o.optInt("num", 0);
                }
            }
            JSONObject object = new JSONObject();
            object.put("num", max + 1);
            object.put("title", TextUtils.isEmpty(title) ? defaultTitle(content) : title);
            object.put("description", "");
            object.put("content", content);
            array.put(object);
            MessagesController.getGlobalMainSettings().edit()
                    .putString(PREFS_KEY, array.toString()).apply();
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    /** 没给标题时用正文第一行兜底，太长就截断。 */
    public static String defaultTitle(String content) {
        String line = content.trim();
        int nl = line.indexOf('\n');
        if (nl > 0) {
            line = line.substring(0, nl);
        }
        line = line.trim();
        if (line.length() > 20) {
            line = line.substring(0, 20) + "…";
        }
        return TextUtils.isEmpty(line) ? "来自对话" : line;
    }
}