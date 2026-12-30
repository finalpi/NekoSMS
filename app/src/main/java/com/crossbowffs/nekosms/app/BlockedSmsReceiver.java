package com.crossbowffs.nekosms.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.crossbowffs.nekosms.consts.BroadcastConsts;
import com.crossbowffs.nekosms.utils.AsyncUtils;
import com.crossbowffs.nekosms.utils.MessageCleanupHelper;

public class BlockedSmsReceiver extends BroadcastReceiver {
    private void onReceiveSms(Context context, Intent intent) {
        Uri messageUri = intent.getParcelableExtra(BroadcastConsts.EXTRA_MESSAGE);
        if (messageUri == null) {
            return;
        }

        Context appContext = context.getApplicationContext();
        NotificationHelper.displayNotification(appContext, messageUri);

        // Keep receiver alive while background auto-cleanup executes.
        final PendingResult pendingResult = goAsync();
        AsyncUtils.run(
            () -> {
                try {
                    MessageCleanupHelper.performAutoCleanup(appContext);
                } finally {
                    pendingResult.finish();
                }
                return null;
            },
            (result) -> {
                // Cleanup completed
            }
        );
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        if (BroadcastConsts.ACTION_RECEIVE_SMS.equals(intent.getAction())) {
            onReceiveSms(context, intent);
        }
    }
}
