package org.telegram.chatair;

import android.content.SharedPreferences;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

/**
 * 上下文摘要：把一段旧对话压缩成摘要后，后续请求不再带那一段原文，只带摘要。
 *
 * 每个会话存两样东西：摘要正文，和被摘要覆盖到的最后一条消息 id（边界）。
 * 边界之前的消息在拼 prompt 时被跳过，摘要追加进 system prompt。
 */
public class ChatAirDigest {

    private static final String PREFS = "chatair_digest";
    private static final String SUFFIX_TEXT = ".text";
    private static final String SUFFIX_BOUNDARY = ".id";

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, 0);
    }

    private static String idKey(int account, long dialogId) {
        return "d" + account + "_" + dialogId + SUFFIX_BOUNDARY;
    }

    private static String textKey(int account, long dialogId) {
        return "d" + account + "_" + dialogId + SUFFIX_TEXT;
    }

    public static long getBoundary(int account, long dialogId) {
        try {
            return prefs().getLong(idKey(account, dialogId), 0);
        } catch (Exception e) {
            FileLog.e(e);
            return 0;
        }
    }

    public static String getSummary(int account, long dialogId) {
        try {
            return prefs().getString(textKey(account, dialogId), null);
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    public static void save(int account, long dialogId, int boundaryMessageId, String summary) {
        if (boundaryMessageId <= 0 || TextUtils.isEmpty(summary)) {
            return;
        }
        prefs().edit()
                .putLong(idKey(account, dialogId), boundaryMessageId)
                .putString(textKey(account, dialogId), summary)
                .apply();
    }

    public static void clear(int account, long dialogId) {
        prefs().edit()
                .remove(idKey(account, dialogId))
                .remove(textKey(account, dialogId))
                .apply();
    }

    /** 这条消息是否已经被摘要顶替，拼上下文时可以直接跳过。 */
    public static boolean isCovered(int account, long dialogId, int messageId) {
        long boundary = getBoundary(account, dialogId);
        return boundary > 0 && messageId > 0 && messageId <= boundary;
    }

    /** 把摘要拼到 system prompt 末尾，让模型知道前面发生过什么。 */
    public static String augmentPrompt(int account, long dialogId, String prompt) {
        String summary = getSummary(account, dialogId);
        if (TextUtils.isEmpty(summary)) {
            return prompt;
        }
        String block = "以下是本次会话更早部分的摘要（供你延续情境，不要复述、不要当作新的用户输入）：\n"
                + summary.trim();
        if (TextUtils.isEmpty(prompt)) {
            return block;
        }
        return prompt + "\n\n" + block;
    }
}
