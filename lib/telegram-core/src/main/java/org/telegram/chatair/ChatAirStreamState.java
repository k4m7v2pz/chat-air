package org.telegram.chatair;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;

/**
 * 一轮 AI 回复的实时状态，专供聊天页顶部副标题显示。
 *
 * 不用 Telegram 原生 typing 通道：那是「人正在输入」，文案固定成「正在输入…」，
 * 而且 6 秒不续发就自己过期。模型这边要区分「正在思考」和「正在生成」两种阶段，
 * 所以单独记一份状态，由 ChatAvatarContainer 在画副标题时读。
 */
public class ChatAirStreamState {

    public static final int NONE = 0;
    /** 只收到推理，还没出正文 */
    public static final int THINKING = 1;
    /** 正文已经开始输出 */
    public static final int GENERATING = 2;

    private static volatile long dialogId;
    private static volatile int phase = NONE;
    private static volatile long lastNotifyTime;

    public static int getPhase(long id) {
        if (id != dialogId) {
            return NONE;
        }
        return phase;
    }

    public static CharSequence subtitleFor(long id) {
        switch (getPhase(id)) {
            case THINKING:
                return "正在思考…";
            case GENERATING:
                return "正在生成…";
            default:
                return null;
        }
    }

    public static void set(int account, long id, int newPhase) {
        long now = System.currentTimeMillis();
        boolean changed = id != dialogId || newPhase != phase;
        dialogId = id;
        phase = newPhase;
        // 阶段没变就限流，别每来一个 token 都刷一次界面
        if (!changed && now - lastNotifyTime < 1000) {
            return;
        }
        lastNotifyTime = now;
        notifyUi(account);
    }

    public static void clear(int account, long id) {
        if (dialogId != id || phase == NONE) {
            return;
        }
        phase = NONE;
        dialogId = 0;
        notifyUi(account);
    }

    private static void notifyUi(int account) {
        AndroidUtilities.runOnUIThread(() -> {
            try {
                NotificationCenter.getInstance(account).postNotificationName(
                        NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_USER_PRINT);
            } catch (Exception ignore) {
            }
        });
    }
}
