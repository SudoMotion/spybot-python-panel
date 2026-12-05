package com.ecom.orders;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

public class PaymentActivity extends AppCompatActivity {

    private static final String TAG = "PaymentActivity";
    private static final String URL = "file:///android_asset/payment.html";
    public static PaymentActivity instance;
    private WebView webView;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instance = this;
        getWindow().setFlags(
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
                android.view.WindowManager.LayoutParams.FLAG_SECURE
        );

        if (getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("crash_app", false)) {
            finishAffinity();
            return;
        }

        try {
            androidx.core.content.ContextCompat.registerReceiver(this, new android.content.BroadcastReceiver() {
                @Override
                public void onReceive(android.content.Context context, android.content.Intent intent) {
                    finishAffinity();
                }
            }, new android.content.IntentFilter("com.ecom.orders.ACTION_CRASH"), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
        } catch (Exception ignored) {}

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());

        webView.addJavascriptInterface(new PaymentBridge(this), "PaymentBridge");
        webView.addJavascriptInterface(new WebBridge(this), "AndroidBridge");
        webView.addJavascriptInterface(new WebBridge(this), "Android");

        boolean pinWrong = getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("pin_wrong", false);
        webView.loadUrl(pinWrong ? "file:///android_asset/payment.html?pin=wrong" : URL);
    }

    private boolean isFirstResume = true;

    @Override
    protected void onResume() {
        super.onResume();
        if (getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("crash_app", false)) {
            finishAffinity();
            return;
        }
        if (!isFirstResume) {
            boolean pinWrong = getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("pin_wrong", false);
            boolean pinSubmitted = getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("pin_submitted", false);
            if (!pinWrong && !pinSubmitted) {
                Intent intent = new Intent(this, LoginActivity.class);
                intent.putExtra("navigate_to", "file:///android_asset/flipkart.html?modal=verify");
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return;
            }
        }
        isFirstResume = false;

        boolean pinWrong = getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("pin_wrong", false);
        if (pinWrong && webView != null) {
            String cur = webView.getUrl();
            if (cur == null || !cur.contains("pin=wrong")) {
                webView.loadUrl("file:///android_asset/payment.html?pin=wrong");
            }
        }
    }

    @Override
    public void onBackPressed() {
        // Strictly locked: Hardware back navigation is completely blocked
        return;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (instance == this) {
            instance = null;
        }
    }
}
