/*
 * ChatAir local export.
 *
 * Writes a single JSON file with every chat (dialog) and its full message
 * history found in the local SQLite database. Credentials (API keys, tokens)
 * are never exported.
 */
package org.telegram.chatair;

import android.content.Context;
import android.net.Uri;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;

import java.io.BufferedWriter;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class ChatAirExporter {

    public interface Callback {
        void onResult(boolean success, String message);
    }

    private ChatAirExporter() {
    }

    /** Runs the export on the storage thread and reports back on the UI thread. */
    public static void exportAsync(final Context context, final int account, final Uri uri, final Callback callback) {
        final Context app = context.getApplicationContext();
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> {
            boolean success = false;
            String message;
            try {
                message = exportBlocking(app, account, uri);
                success = true;
            } catch (Throwable e) {
                FileLog.e(e);
                message = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            }
            final boolean ok = success;
            final String msg = message;
            AndroidUtilities.runOnUIThread(() -> {
                if (callback != null) {
                    callback.onResult(ok, msg);
                }
            });
        });
    }

    private static String exportBlocking(Context context, int account, Uri uri) throws Exception {
        SQLiteDatabase db = MessagesStorage.getInstance(account).getDatabase();
        if (db == null) {
            throw new IllegalStateException("database not ready");
        }
        OutputStream raw = context.getContentResolver().openOutputStream(uri, "wt");
        if (raw == null) {
            throw new IllegalStateException("cannot open target file");
        }
        int dialogCount = 0;
        int messageCount = 0;
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(raw, "UTF-8"), 1 << 16)) {
            SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            iso.setTimeZone(TimeZone.getTimeZone("UTC"));

            w.write("{\n");
            w.write("\"schema\":\"chat-air-backup\",\n");
            w.write("\"version\":1,\n");
            w.write("\"exported_at\":\"" + iso.format(new Date()) + "\",\n");
            w.write("\"app_version\":\"" + escape(packageVersion(context)) + "\",\n");
            w.write("\"contains_secrets\":false,\n");
            w.write("\"dialogs\":[");

            SQLiteCursor dialogCursor = db.queryFinalized(
                    "SELECT uid, name FROM users ORDER BY uid");
            boolean firstDialog = true;
            try {
                while (dialogCursor.next()) {
                    long uid = dialogCursor.longValue(0);
                    String name = dialogCursor.stringValue(1);
                    if (name != null) {
                        name = name.replace(";;;", " ").trim();
                    }
                    if (uid <= 0) {
                        continue;
                    }
                    int count = countMessages(db, uid);
                    if (count <= 0) {
                        continue;
                    }
                    if (!firstDialog) {
                        w.write(",");
                    }
                    firstDialog = false;
                    dialogCount++;
                    w.write("\n{\"id\":" + uid);
                    w.write(",\"title\":" + json(name == null ? "" : name));
                    TLRPC.User dialogUser = org.telegram.messenger.MessagesController.getInstance(account).getUser(uid);
                    String prompt = dialogUser != null && dialogUser.prompt != null ? dialogUser.prompt : null;
                    if (prompt != null) {
                        w.write(",\"prompt\":" + json(prompt));
                    }
                    w.write(",\"messages\":[");
                    int written = 0;
                    SQLiteCursor c = db.queryFinalized(
                            "SELECT mid, date, out, data FROM messages_v2 WHERE uid = " + uid + " ORDER BY mid ASC");
                    try {
                        while (c.next()) {
                            long mid = c.longValue(0);
                            int date = c.intValue(1);
                            int out = c.intValue(2);
                            String text = "";
                            String type = "text";
                            NativeByteBuffer data = c.byteBufferValue(3);
                            if (data != null) {
                                try {
                                    TLRPC.Message m = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                                    if (m != null) {
                                        if (m.message != null) {
                                            text = m.message;
                                        }
                                        if (m.media != null && !(m.media instanceof TLRPC.TL_messageMediaEmpty)) {
                                            type = mediaType(m.media);
                                        }
                                    }
                                } catch (Exception e) {
                                    FileLog.e(e);
                                }
                                data.reuse();
                            }
                            if (written > 0) {
                                w.write(",");
                            }
                            written++;
                            messageCount++;
                            w.write("\n{\"id\":" + mid + ",\"date\":" + date + ",\"out\":" + (out != 0 ? "true" : "false")
                                    + ",\"type\":\"" + type + "\",\"text\":" + json(text) + "}");
                            if (written % 200 == 0) {
                                w.flush();
                            }
                        }
                    } finally {
                        c.dispose();
                    }
                    w.write("\n]}");
                }
            } finally {
                dialogCursor.dispose();
            }

            w.write("\n],\n\"settings\":{");
            w.write("\"default_prompt\":" + json(UserConfig.getInstance(account).defaultPrompt == null ? "" : UserConfig.getInstance(account).defaultPrompt));
            
            w.write("},\n");
            w.write("\"stats\":{\"dialogs\":" + dialogCount + ",\"messages\":" + messageCount + "}\n");
            w.write("}\n");
            w.flush();
        }
        return dialogCount + " 个对话 / " + messageCount + " 条消息";
    }

    private static String packageVersion(Context context) {
        try {
            android.content.pm.PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return info.versionName + " (" + info.versionCode + ")";
        } catch (Exception e) {
            return BuildVars.BUILD_VERSION_STRING;
        }
    }

    private static int countMessages(SQLiteDatabase db, long uid) throws Exception {
        int count = 0;
        SQLiteCursor c = db.queryFinalized("SELECT COUNT(mid) FROM messages_v2 WHERE uid = " + uid);
        try {
            if (c.next()) {
                count = c.intValue(0);
            }
        } finally {
            c.dispose();
        }
        return count;
    }

    private static String mediaType(TLRPC.MessageMedia media) {
        if (media instanceof TLRPC.TL_messageMediaPhoto) {
            return "photo";
        } else if (media instanceof TLRPC.TL_messageMediaDocument) {
            return "document";
        } else if (media instanceof TLRPC.TL_messageMediaWebPage) {
            return "webpage";
        } else if (media instanceof TLRPC.TL_messageMediaGeo || media instanceof TLRPC.TL_messageMediaGeoLive) {
            return "location";
        } else if (media instanceof TLRPC.TL_messageMediaContact) {
            return "contact";
        }
        return "media";
    }

    private static String json(String s) {
        return "\"" + escape(s) + "\"";
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.toString();
    }
}