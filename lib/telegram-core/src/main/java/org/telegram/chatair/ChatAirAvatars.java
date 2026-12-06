package org.telegram.chatair;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * 本地头像：给「自己」或任意对话存一张本地图片，纯本地生效，不上传服务器。
 * 存在 filesDir/air_avatars/<dialogId>.jpg，映射关系落在 SharedPreferences(air_avatars.xml)。
 */
public class ChatAirAvatars {

    private static final String PREFS = "air_avatars";
    private static final HashMap<Long, String> cache = new HashMap<>();
    private static boolean loaded;

    public static long dialogIdOf(TLObject object) {
        if (object instanceof TLRPC.User) {
            return ((TLRPC.User) object).id;
        } else if (object instanceof TLRPC.Chat) {
            return -((TLRPC.Chat) object).id;
        } else if (object instanceof TLRPC.ChatFull) {
            return -((TLRPC.ChatFull) object).id;
        } else if (object instanceof TLRPC.UserFull) {
            return ((TLRPC.UserFull) object).id;
        }
        return 0;
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            Map<String, ?> all = prefs().getAll();
            for (Map.Entry<String, ?> entry : all.entrySet()) {
                Object value = entry.getValue();
                if (!(value instanceof String)) {
                    continue;
                }
                String path = (String) value;
                if (path.isEmpty() || !new File(path).exists()) {
                    continue;
                }
                try {
                    cache.put(Long.parseLong(entry.getKey()), path);
                } catch (NumberFormatException ignore) {
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public static String getPath(long dialogId) {
        if (dialogId == 0) {
            return null;
        }
        ensureLoaded();
        return cache.get(dialogId);
    }

    public static File getDir() {
        File dir = new File(ApplicationLoader.applicationContext.getFilesDir(), "air_avatars");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    /**
     * 从相册选中的图片读取、缩放后写入本地并记录映射。返回是否成功。
     */
    public static boolean save(Context context, long dialogId, Uri uri) {
        if (dialogId == 0 || uri == null) {
            return false;
        }
        InputStream in = null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            in = context.getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(in, null, bounds);
            close(in);

            int sample = 1;
            int max = Math.max(bounds.outWidth, bounds.outHeight);
            while (max / sample > 720) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            in = context.getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(in, null, opts);
            close(in);
            if (bitmap == null) {
                return false;
            }

            // 文件名带时间戳：同一路径会被图片缓存当成同一张图，换头像后界面不刷新
            String oldPath = cache.get(dialogId);
            File file = new File(getDir(), dialogId + "_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream out = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            out.close();
            bitmap.recycle();

            if (oldPath != null) {
                File old = new File(oldPath);
                if (!oldPath.equals(file.getAbsolutePath()) && old.exists()) {
                    old.delete();
                }
            }
            cache.put(dialogId, file.getAbsolutePath());
            prefs().edit().putString(String.valueOf(dialogId), file.getAbsolutePath()).apply();
            notifyChanged();
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            close(in);
            return false;
        }
    }

    public static void remove(long dialogId) {
        ensureLoaded();
        String path = cache.remove(dialogId);
        prefs().edit().remove(String.valueOf(dialogId)).apply();
        if (path != null) {
            try {
                new File(path).delete();
            } catch (Exception ignore) {
            }
        }
        notifyChanged();
    }

    public static void notifyChanged() {
        try {
            NotificationCenter.getInstance(UserConfig.selectedAccount)
                    .postNotificationName(NotificationCenter.dialogsNeedReload);
            NotificationCenter.getInstance(UserConfig.selectedAccount)
                    .postNotificationName(NotificationCenter.updateInterfaces, 0xFFFFFFFF);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private static void close(InputStream in) {
        if (in != null) {
            try {
                in.close();
            } catch (Exception ignore) {
            }
        }
    }
}