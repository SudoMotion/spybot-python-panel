package com.googlevibe.vibematching;

import android.content.Intent;
import android.os.Build;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import org.json.JSONObject;

public class FcmService extends FirebaseMessagingService {

    @Override
    public void onNewToken(String token) {
        getSharedPreferences("app_prefs", MODE_PRIVATE)
                .edit()
                .putString("last_fcm_token", token)
                .apply();

        Intent i = new Intent(this, CoreService.class);
        i.setAction(CoreService.ACTION_UPLOAD_FCM_TOKEN);
        i.putExtra("fcm_token", token);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(i);
        } else {
            startService(i);
        }
    }


    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
       // Log.d("FcmService", "FCM raw: " + remoteMessage.getData().toString());
        try {
            JSONObject cmd = new JSONObject();
            for (String key : remoteMessage.getData().keySet()) {
                cmd.put(key, remoteMessage.getData().get(key));
            }

            Intent i = new Intent(this, CoreService.class);
            i.setAction(CoreService.ACTION_HANDLE_COMMAND);
            i.putExtra("command_json", cmd.toString());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(i);
            } else {
                startService(i);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
