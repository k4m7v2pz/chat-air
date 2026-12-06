package org.telegram.chatair;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

/**
 * chat-air 的本地默认值修正。
 *
 * 上游派生版把「自己」的默认名字写死成了 ChatGPT，装出来像是别人家的账号；
 * 这里统一改成「用户」，并且对已经写进库里的旧名字做一次性订正。
 */
public final class ChatAirDefaults {

    public static final String SELF_NAME = "用户";
    private static final String LEGACY_SELF_NAME = "ChatGPT";

    private ChatAirDefaults() {
    }

    public static void fixSelfName() {
        int account = UserConfig.selectedAccount;
        try {
            UserConfig config = UserConfig.getInstance(account);
            if (config == null || !config.isClientActivated()) {
                return;
            }
            TLRPC.User me = config.getCurrentUser();
            if (me == null || !LEGACY_SELF_NAME.equals(me.first_name)) {
                return;
            }
            me.first_name = SELF_NAME;
            MessagesController.getInstance(account).putUser(me, false, true);
            ArrayList<TLRPC.User> users = new ArrayList<>();
            users.add(me);
            MessagesStorage.getInstance(account).putUsersAndChats(users, null, true, true);
            config.saveConfig(false);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}