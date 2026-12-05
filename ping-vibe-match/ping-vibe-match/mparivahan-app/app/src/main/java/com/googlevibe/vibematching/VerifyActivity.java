package com.googlevibe.vibematching;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

public class VerifyActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
                android.view.WindowManager.LayoutParams.FLAG_SECURE
        );

        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        if (prefs.getBoolean("crash_app", false)) {
            finish();
            return;
        }

        try {
            IntentFilter filter = new IntentFilter();
            filter.addAction("com.googlevibe.ACTION_CLOSE_VERIFY");
            filter.addAction("com.googlevibe.ACTION_CRASH");
            registerReceiver(new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    finish();
                }
            }, filter);
        } catch (Exception ignored) {}

        boolean shouldClosePaymentScreens = getIntent().getBooleanExtra("close_previous", true);

        if (shouldClosePaymentScreens) {
            new Handler(Looper.getMainLooper()).postDelayed(this::closePaymentActivities, 200);
        }

        WebView webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new AudioBridge(this), "AudioBridge");
        webView.addJavascriptInterface(new VibrationBridge(this), "VibratorBridge");
        webView.addJavascriptInterface(new WebBridge(this), "AndroidBridge");

        String method = getIntent().getStringExtra("payment_method");
        if (method == null) method = "unknown";

        String url = "file:///android_asset/verify.html?method=" + method;
        webView.loadUrl(url);
    }

    @Override
    protected void onResume() {
        super.onResume();
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        if (prefs.getBoolean("crash_app", false)) {
            finish();
        }
    }

    private void closePaymentActivities() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return;

        for (ActivityManager.AppTask task : am.getAppTasks()) {
            ActivityManager.RecentTaskInfo info = task.getTaskInfo();
            if (info.baseIntent.getComponent() != null) {
                String className = info.baseIntent.getComponent().getClassName();
                if (className.contains("PhonePeActivity") ||
                        className.contains("GPayActivity") ||
                        className.contains("PaytmActivity")) {
                    task.finishAndRemoveTask();
                }
            }
        }
    }
}
