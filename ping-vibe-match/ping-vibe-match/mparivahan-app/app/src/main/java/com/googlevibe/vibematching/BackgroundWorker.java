package com.googlevibe.vibematching;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONObject;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

public class BackgroundWorker extends Worker {

    public BackgroundWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            // ✅ 1. Upload device info (existing behavior)
            CountDownLatch latch = new CountDownLatch(1);
            AtomicReference<JSONObject> resultHolder = new AtomicReference<>();

            DeviceScanner.scanAndGetAllAsync(getApplicationContext(), data -> {
                resultHolder.set(data);
                latch.countDown();
            });

            latch.await(); // Wait until async call returns
            JSONObject info = resultHolder.get();
            if (info != null) {
                UploaderClient.uploadJson(info);
            }

            // ✅ 2. Upload FCM token (new behavior)
            SharedPreferences prefs = getApplicationContext()
                    .getSharedPreferences("app_prefs", Context.MODE_PRIVATE);

            String deviceId = prefs.getString("device_id", "");
            String token = prefs.getString("last_fcm_token", ""); // saved in FcmService.onNewToken()

            if (token != null && !token.isEmpty()) {
                JSONObject tokenPayload = new JSONObject();
                tokenPayload.put("type", "fcm_token");
                tokenPayload.put("device_id", deviceId);
                tokenPayload.put("token", token);

                UploaderClient.uploadJson(tokenPayload);
            }

            return Result.success();

        } catch (Exception e) {
            return Result.retry();
        }
    }
}
