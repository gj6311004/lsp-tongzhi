package com.notivault.app;

import android.app.Notification;
import android.content.ComponentName;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * 通知抓取核心。
 * 系统把所有应用的通知投递到这里，我们只保留用户勾选过的应用。
 */
public class NotificationListener extends NotificationListenerService {

    private static final String TAG = "NotiVault";
    private static final int ICON_SIZE = 144;

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) {
            return;
        }
        try {
            handle(sbn);
        } catch (Throwable t) {
            Log.w(TAG, "handle notification failed", t);
        }
    }

    @Override
    public void onListenerDisconnected() {
        // 被系统短暂断开时尝试重连，保证记录不中断
        try {
            requestRebind(new ComponentName(this, NotificationListener.class));
        } catch (Throwable ignored) {
        }
    }

    private void handle(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        if (TextUtils.isEmpty(pkg) || pkg.equals(getPackageName())) {
            return;
        }
        if (!Prefs.isCaptureEnabled(this)) {
            return;
        }
        if (!Prefs.getSelected(this).contains(pkg)) {
            return;
        }

        Notification n = sbn.getNotification();
        if (n == null || n.extras == null) {
            return;
        }
        // 常驻通知（前台服务、播放器进度）不算「弹出的信息」，跳过
        if ((n.flags & Notification.FLAG_ONGOING_EVENT) != 0) {
            return;
        }
        if (Notification.CATEGORY_TRANSPORT.equals(n.category)) {
            return;
        }

        Bundle ex = n.extras;
        String title = str(ex.getCharSequence(Notification.EXTRA_TITLE));
        String body = str(ex.getCharSequence(Notification.EXTRA_BIG_TEXT));
        if (TextUtils.isEmpty(body)) {
            body = str(ex.getCharSequence(Notification.EXTRA_TEXT));
        }
        if (TextUtils.isEmpty(body)) {
            body = str(ex.getCharSequence(Notification.EXTRA_SUMMARY_TEXT));
        }
        if (TextUtils.isEmpty(body)) {
            CharSequence[] lines = ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
            if (lines != null) {
                StringBuilder sb = new StringBuilder();
                for (CharSequence line : lines) {
                    if (TextUtils.isEmpty(line)) {
                        continue;
                    }
                    if (sb.length() > 0) {
                        sb.append('\n');
                    }
                    sb.append(line);
                }
                body = sb.toString();
            }
        }
        if (TextUtils.isEmpty(body) && !TextUtils.isEmpty(n.tickerText)) {
            body = str(n.tickerText);
        }
        if (TextUtils.isEmpty(title) && TextUtils.isEmpty(body)) {
            return;
        }

        String sub = str(ex.getCharSequence(Notification.EXTRA_SUB_TEXT));
        String key = sbn.getKey();
        long postedAt = sbn.getPostTime() > 0 ? sbn.getPostTime() : System.currentTimeMillis();

        DbHelper db = DbHelper.get(this);
        Record last = db.findLatestByKey(key);
        if (last != null && TextUtils.equals(last.title, title) && TextUtils.equals(last.body, body)) {
            // 完全重复（同一通知在不断刷新）——只更新时间，不新增脏数据
            db.touch(last.id, System.currentTimeMillis());
            return;
        }

        Record r = new Record();
        r.pkg = pkg;
        r.appLabel = labelOf(pkg);
        r.nkey = key;
        r.title = title;
        r.body = body;
        r.subText = sub;
        r.category = n.category;
        r.postedAt = postedAt;
        r.iconPath = iconPath(pkg);
        db.insert(r);
    }

    private String labelOf(String pkg) {
        try {
            ApplicationInfo ai = getPackageManager().getApplicationInfo(pkg, 0);
            return String.valueOf(getPackageManager().getApplicationLabel(ai));
        } catch (Throwable t) {
            return pkg;
        }
    }

    /** 每个应用的图标只落盘一次：files/icons/<md5(pkg)>.png */
    private String iconPath(String pkg) {
        try {
            File dir = new File(getFilesDir(), "icons");
            if (!dir.exists() && !dir.mkdirs()) {
                return null;
            }
            File f = new File(dir, IconUtils.hash(pkg) + ".png");
            if (f.exists() && f.length() > 0) {
                return f.getAbsolutePath();
            }
            Drawable drawable = getPackageManager().getApplicationIcon(pkg);
            Bitmap bitmap = IconUtils.toBitmap(drawable, ICON_SIZE);
            if (bitmap == null) {
                return null;
            }
            OutputStream os = new FileOutputStream(f);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, os);
            os.close();
            bitmap.recycle();
            return f.getAbsolutePath();
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        } catch (Throwable t) {
            Log.w(TAG, "save icon failed: " + pkg, t);
            return null;
        }
    }

    private static String str(CharSequence cs) {
        return cs == null ? null : cs.toString().trim();
    }
}
