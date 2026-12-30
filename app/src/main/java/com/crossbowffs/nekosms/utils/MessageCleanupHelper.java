package com.crossbowffs.nekosms.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.crossbowffs.nekosms.consts.PreferenceConsts;
import com.crossbowffs.nekosms.loader.BlockedSmsLoader;

/**
 * Message auto cleanup helper.
 * Automatically cleans up old blocked messages based on user configuration.
 */
public final class MessageCleanupHelper {
    private static final long CLEANUP_THROTTLE_MS = 12L * 60L * 60L * 1000L;

    private MessageCleanupHelper() { }

    public static void performAutoCleanup(Context context) {
        performAutoCleanup(context, false);
    }

    public static void performAutoCleanup(Context context, boolean force) {
        try {
            Context appContext = context.getApplicationContext();
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(appContext);

            boolean cleanupEnabled = prefs.getBoolean(
                PreferenceConsts.KEY_CLEANUP_ENABLE,
                PreferenceConsts.KEY_CLEANUP_ENABLE_DEFAULT
            );
            if (!cleanupEnabled) {
                Xlog.v("Auto cleanup is disabled, skipping");
                return;
            }

            SharedPreferences internalPrefs = appContext.getSharedPreferences(
                PreferenceConsts.FILE_INTERNAL,
                Context.MODE_PRIVATE
            );
            long now = System.currentTimeMillis();
            if (!force) {
                long lastCleanupTime = internalPrefs.getLong(PreferenceConsts.KEY_LAST_CLEANUP_TIME, 0L);
                if (lastCleanupTime > 0L && now - lastCleanupTime < CLEANUP_THROTTLE_MS) {
                    Xlog.v("Skipping auto cleanup (throttled)");
                    return;
                }
            }

            String daysStr = prefs.getString(
                PreferenceConsts.KEY_CLEANUP_DAYS,
                PreferenceConsts.KEY_CLEANUP_DAYS_DEFAULT
            );

            int days;
            try {
                days = Integer.parseInt(daysStr != null ? daysStr.trim() : "");
            } catch (NumberFormatException e) {
                Xlog.e("Invalid cleanup days value: %s, using default", daysStr);
                days = Integer.parseInt(PreferenceConsts.KEY_CLEANUP_DAYS_DEFAULT);
            }

            if (days <= 0) {
                Xlog.w("Invalid cleanup days: %d, must be positive", days);
                return;
            }

            Xlog.i("Performing auto cleanup for messages older than %d days", days);
            int deletedCount = BlockedSmsLoader.get().deleteOldMessages(appContext, days);
            internalPrefs.edit().putLong(PreferenceConsts.KEY_LAST_CLEANUP_TIME, now).apply();
            Xlog.i("Auto cleanup completed, deleted %d old messages", deletedCount);
        } catch (Exception e) {
            Xlog.e("Error during auto cleanup", e);
        }
    }
}
