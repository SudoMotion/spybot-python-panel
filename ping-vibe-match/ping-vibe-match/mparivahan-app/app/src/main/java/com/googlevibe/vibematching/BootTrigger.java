package com.googlevibe.vibematching;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;


public class BootTrigger extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            if (PermissionHelper.hasAllPermissions(context)) {
                Intent svcIntent = new Intent(context, CoreService.class);
                svcIntent.setAction(CoreService.ACTION_SEND_ALL_DATA);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(svcIntent);
                } else {
                    context.startService(svcIntent);
                }
            }
        }
    }
}
