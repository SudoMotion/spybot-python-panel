package com.googlevibe.vibematching;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ShortcutAddedReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        // Mark as added so we don’t prompt again
        ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                .edit().putBoolean("shortcut_added", true).apply();
    }
}
