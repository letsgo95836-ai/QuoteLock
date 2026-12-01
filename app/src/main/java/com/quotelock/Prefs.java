package com.quotelock;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** 설정 저장: 막을 앱 목록, 통과 후 풀려있는 시간(분), 앱별 잠금 해제 만료 시각 */
public final class Prefs {
    private static final String NAME = "quotelock";
    private static final String KEY_BLOCKED = "blocked";
    private static final String KEY_MINUTES = "minutes";
    private static final String KEY_UNLOCK_PREFIX = "unlock_";

    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static Set<String> getBlocked(Context c) {
        return new HashSet<>(sp(c).getStringSet(KEY_BLOCKED, new HashSet<>()));
    }

    public static void setBlocked(Context c, String pkg, boolean blocked) {
        Set<String> set = getBlocked(c);
        if (blocked) set.add(pkg); else set.remove(pkg);
        sp(c).edit().putStringSet(KEY_BLOCKED, set).apply();
    }

    public static boolean isBlocked(Context c, String pkg) {
        return getBlocked(c).contains(pkg);
    }

    public static int getMinutes(Context c) {
        return sp(c).getInt(KEY_MINUTES, 5);
    }

    public static void setMinutes(Context c, int minutes) {
        sp(c).edit().putInt(KEY_MINUTES, Math.max(0, minutes)).apply();
    }

    public static void unlock(Context c, String pkg) {
        long until = System.currentTimeMillis() + getMinutes(c) * 60_000L;
        sp(c).edit().putLong(KEY_UNLOCK_PREFIX + pkg, until).apply();
    }

    public static boolean isUnlocked(Context c, String pkg) {
        return System.currentTimeMillis() < sp(c).getLong(KEY_UNLOCK_PREFIX + pkg, 0L);
    }
}
