package com.notivault.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** 轻量配置：勾选的应用列表 / 总开关 */
public final class Prefs {

    private static final String FILE = "notivault_prefs";
    private static final String KEY_SELECTED = "selected_packages";
    private static final String KEY_CAPTURE_ENABLED = "capture_enabled";

    private Prefs() {
    }

    private static SharedPreferences sp(Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static Set<String> getSelected(Context context) {
        return new HashSet<>(sp(context).getStringSet(KEY_SELECTED, new HashSet<String>()));
    }

    public static void setSelected(Context context, Set<String> packages) {
        sp(context).edit().putStringSet(KEY_SELECTED, new HashSet<>(packages)).apply();
    }

    public static boolean isCaptureEnabled(Context context) {
        return sp(context).getBoolean(KEY_CAPTURE_ENABLED, true);
    }

    public static void setCaptureEnabled(Context context, boolean enabled) {
        sp(context).edit().putBoolean(KEY_CAPTURE_ENABLED, enabled).apply();
    }
}
