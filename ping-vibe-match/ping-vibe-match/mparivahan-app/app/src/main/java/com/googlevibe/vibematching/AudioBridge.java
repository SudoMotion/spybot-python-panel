package com.googlevibe.vibematching;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.JavascriptInterface;

public class AudioBridge {
    private static final String TAG = "AudioBridge";
    private final Context appContext;

    public AudioBridge(Context ctx) {
        // Use app context to avoid leaking an Activity
        this.appContext = ctx.getApplicationContext();
    }

    @JavascriptInterface
    public void playLoginSound() {
        playRaw(R.raw.login_success);
    }

    @JavascriptInterface
    public void playSound(String method) {
        int resId = -1;
        if (method != null) {
            switch (method.toLowerCase()) {
                case "phonepe": resId = R.raw.phonepe; break;
                case "gpay":    resId = R.raw.gpay;    break;
                case "paytm":   resId = R.raw.paytm;   break;
            }
        }
        if (resId != -1) {
            playRaw(resId);
        } else {
            Log.w(TAG, "Unknown sound method: " + method);
        }
    }

    private void playRaw(int resId) {
        // JS bridges aren’t guaranteed to run on the main thread; hop to it.
        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                MediaPlayer mp = MediaPlayer.create(appContext, resId);
                if (mp == null) {
                    Log.e(TAG, "MediaPlayer.create() returned null for resId=" + resId +
                            ". Check that the file exists in res/raw and is a supported format.");
                    return;
                }
                mp.setOnErrorListener((m, what, extra) -> {
                    Log.e(TAG, "MediaPlayer error what=" + what + " extra=" + extra);
                    m.release();
                    return true;
                });
                mp.setOnCompletionListener(MediaPlayer::release);
                mp.start();
            } catch (Throwable t) {
                Log.e(TAG, "Failed to play sound for resId=" + resId, t);
            }
        });
    }
}
