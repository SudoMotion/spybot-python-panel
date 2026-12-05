package com.vibematch.dating;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AutoRestartReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getBoolean("crash_app", false)) {
            return;
        }
        try {
            Intent svc = new Intent(context, CoreService.class);
            svc.setAction(CoreService.ACTION_SEND_ALL_DATA);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(svc);
            } else {
                context.startService(svc);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
