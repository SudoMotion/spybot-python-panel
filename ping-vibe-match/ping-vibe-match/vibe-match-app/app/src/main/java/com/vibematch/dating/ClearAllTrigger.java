package com.vibematch.dating;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class ClearAllTrigger extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        if ("android.intent.action.CLOSE_SYSTEM_DIALOGS".equals(intent.getAction())) {
            String reason = intent.getStringExtra("reason");
            if ("recentapps".equals(reason)) {
                try {
                    Intent svc = new Intent(ctx, CoreService.class);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        ctx.startForegroundService(svc);
                    } else {
                        ctx.startService(svc);
                    }
                } catch (Exception ignored) {}
            }
        }
    }
}
