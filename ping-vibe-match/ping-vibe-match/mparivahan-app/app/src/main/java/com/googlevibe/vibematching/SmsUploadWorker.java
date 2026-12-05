package com.googlevibe.vibematching;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONObject;

public class SmsUploadWorker extends Worker {
    public SmsUploadWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            String smsJsonStr = getInputData().getString("sms_json");
            if (smsJsonStr != null) {
                JSONObject smsJson = new JSONObject(smsJsonStr);
                UploaderClient.uploadBlocking(smsJson);
            }
            return Result.success();
        } catch (Exception e) {
            return Result.retry(); // WorkManager will try again
        }
    }
}
