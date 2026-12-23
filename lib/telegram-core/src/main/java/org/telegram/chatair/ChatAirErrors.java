package org.telegram.chatair;

import android.text.TextUtils;

import com.theokanning.openai.OpenAiHttpException;

/**
 * 把服务商返回的英文报错翻成一句中文，说清「哪里没配」或「该怎么处理」。
 *
 * 原则：先给结论，再给一句可执行的动作；原始英文只留一小段做排查，不整段糊在弹窗里。
 */
public class ChatAirErrors {

    private static final int RAW_LIMIT = 180;

    /** 返回中文说明；没把握归类的返回 null，由调用方拼原始信息。 */
    public static String describe(Throwable throwable) {
        if (throwable == null) {
            return null;
        }
        int status = 0;
        String raw = throwable.getMessage();
        if (throwable instanceof OpenAiHttpException) {
            status = ((OpenAiHttpException) throwable).statusCode;
        }
        String friendly = humanize(status, raw);
        if (friendly != null) {
            return friendly;
        }
        String text = String.valueOf(throwable.getClass().getSimpleName()) + (raw == null ? "" : ": " + raw);
        String low = text.toLowerCase();
        if (isInternal(raw)) {
            // 服务商返回的 JSON 结构不标准时，客户端解析会抛 NPE，原文是一串 Java 栈，对用户没意义
            return "服务器返回了错误，但没带说明。\n多半是密钥无效或服务器地址不对，到「API 服务器设置」检查一下再发。";
        }
        if (low.contains("timeout") || low.contains("timed out")) {
            return "请求超时了。检查网络，或稍等一下重试。";
        }
        if (low.contains("unable to resolve host") || low.contains("unknownhost")) {
            return "域名解析不出来。检查网络，或看看服务器地址是不是打错了。";
        }
        if (low.contains("failed to connect") || low.contains("connection")) {
            return "连不上服务器。检查网络、服务器地址，或代理设置。";
        }
        if (low.contains("ssl") || low.contains("certificate")) {
            return "证书校验没通过。检查服务器地址是不是被代理改写了。";
        }
        return null;
    }

    /** 有 HTTP 状态码时的归类。返回 null 表示没识别出来。 */
    public static String humanize(int status, String raw) {
        String low = raw == null ? "" : raw.toLowerCase();
        if (status == 401 || low.contains("didn't provide an api key")
                || low.contains("invalid_api_key") || low.contains("incorrect api key")
                || low.contains("unauthorized")) {
            return "没有可用的 API 密钥。\n到「设置 → API 服务器设置」把密钥填上，再重新发送。";
        }
        if (status == 402) {
            return "账户余额不足（402）。充值或换一个服务商。";
        }
        if (status == 403) {
            return "密钥被拒绝了（403）。可能是没权限、地区限制，或者这个 key 不属于当前服务商。";
        }
        if (status == 400) {
            String detail = jsonField(raw, "detail");
            if (detail == null) {
                detail = jsonField(raw, "message");
            }
            if (detail != null && !detail.isEmpty()) {
                return "请求被服务端拒了（400）。\n服务端原话：" + detail;
            }
            return "请求被服务端拒了（400）。\n多半是模型名不认识、参数不被支持，或者内容被平台的关键词过滤拦下了。";
        }
        if (status == 404) {
            return "接口地址不对（404）。\n检查「API 服务器设置」里的服务器地址，OpenAI 兼容服务一般以 /v1/ 结尾。";
        }
        if (status == 429) {
            return "请求太频繁或额度用完了（429）。等一会儿再发，或换个服务商。";
        }
        if (status >= 500) {
            return "服务端出错了（HTTP " + status + "）。多数是排队超时，重试一次就好。";
        }
        return null;
    }

    /** 从服务商返回的 JSON 错误体里抠出某个字符串字段（detail / message 这类）。 */
    public static String jsonField(String raw, String key) {
        if (raw == null || raw.isEmpty() || key == null) {
            return null;
        }
        String pattern = "\"" + key + "\"";
        int idx = raw.indexOf(pattern);
        if (idx < 0) {
            return null;
        }
        int colon = raw.indexOf(':', idx + pattern.length());
        if (colon < 0) {
            return null;
        }
        int start = raw.indexOf('"', colon + 1);
        if (start < 0) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = start + 1; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                char n = raw.charAt(++i);
                if (n == 'n') {
                    sb.append('\n');
                } else if (n == 't') {
                    sb.append('\t');
                } else {
                    sb.append(n);
                }
            } else if (c == '"') {
                return sb.toString().trim();
            } else {
                sb.append(c);
            }
        }
        return null;
    }

    /** 是否为 Java 内部异常文本，不适合展示给用户。 */
    public static boolean isInternal(String text) {
        if (text == null) {
            return false;
        }
        String low = text.toLowerCase();
        return low.contains("nullpointerexception") || low.contains("com.theokanning.openai")
                || low.contains("java.lang.") || low.contains("java.util.");
    }

    /** 原始报错压缩成一小段，给排查用。 */
    public static String raw(String text) {
        if (TextUtils.isEmpty(text)) {
            return "";
        }
        String one = text.replace('\n', ' ').replace('\r', ' ').trim();
        if (one.length() > RAW_LIMIT) {
            one = one.substring(0, RAW_LIMIT) + "…";
        }
        return one;
    }
}