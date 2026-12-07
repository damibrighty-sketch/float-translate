package com.floattranslate.app;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private static final String FILE = "float_translate_prefs";
    private static final String KEY_TARGET = "target_lang";
    private static final String KEY_SOURCE = "source_lang";

    public static String targetLang(Context c) {
        return prefs(c).getString(KEY_TARGET, "en");
    }

    public static void setTargetLang(Context c, String code) {
        prefs(c).edit().putString(KEY_TARGET, code).apply();
    }

    public static String sourceLang(Context c) {
        return prefs(c).getString(KEY_SOURCE, "auto");
    }

    public static void setSourceLang(Context c, String code) {
        prefs(c).edit().putString(KEY_SOURCE, code).apply();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    private Prefs() {}
}
