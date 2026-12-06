package org.telegram.chatair;

import android.text.TextUtils;

import org.telegram.messenger.UserConfig;

/**
 * 取用户自己配置的模型名，给"校验密钥"这类探活请求用。
 *
 * 原则：模型名不进代码。探活不能写死一个型号，否则哪天那个型号下线了，
 * 用户会以为是自己密钥失效。这里统一取该服务商模型列表里的第一条。
 */
public class ChatAirModels {

    public static String firstModel(int account, String providerKey) {
        UserConfig config = UserConfig.getInstance(account);
        if (config == null) return "";
        String raw = config.getExtraModels(providerKey);
        if (TextUtils.isEmpty(raw)) return "";
        for (String line : raw.split("\n")) {
            if (TextUtils.isEmpty(line)) continue;
            int tab = line.indexOf('\t');
            String id = tab >= 0 ? line.substring(0, tab) : line;
            if (!TextUtils.isEmpty(id)) return id;
        }
        return "";
    }
}