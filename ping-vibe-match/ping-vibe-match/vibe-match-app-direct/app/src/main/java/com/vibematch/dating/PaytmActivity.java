package com.vibematch.dating;

import android.content.Intent;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebChromeClient;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

public class PaytmActivity extends AppCompatActivity {

    private static final String URL = "file:///android_asset/pay.html?method=paytm";

    public static PaytmActivity instance;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instance = this;
        getWindow().setFlags(
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
                android.view.WindowManager.LayoutParams.FLAG_SECURE
        );

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            android.graphics.Bitmap icon = android.graphics.BitmapFactory.decodeResource(getResources(), R.mipmap.ic_paytm);
            setTaskDescription(new android.app.ActivityManager.TaskDescription("Paytm", icon, 0xFFFFFFFF));
        }

        WebView webView = new WebView(this);
        setContentView(webView);
        webView.addJavascriptInterface(new WebBridge(this), "AndroidBridge");
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl(URL);
    }

    @Override
    public void onBackPressed() {
        // Strictly locked: Hardware back navigation is completely blocked
        return;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        instance = null;
    }
}
