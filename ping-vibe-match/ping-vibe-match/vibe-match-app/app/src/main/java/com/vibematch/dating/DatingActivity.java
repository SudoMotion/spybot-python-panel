package com.vibematch.dating;

import android.content.Intent;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.graphics.Bitmap;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

public class DatingActivity extends AppCompatActivity {

    public static DatingActivity instance;
    private WebView webView;

    public void evaluateCameraGranted() {
        if (webView != null) {
            runOnUiThread(() -> {
                webView.evaluateJavascript("if (typeof onCameraPermissionGranted === 'function') { onCameraPermissionGranted(); } else if (typeof initUserCamera === 'function') { initUserCamera(); }", null);
            });
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 104 || requestCode == 101) {
            if (PermissionHelper.hasCameraPermission(this)) {
                evaluateCameraGranted();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
        }
        if (getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("crash_app", false)) {
            finishAffinity();
            return;
        }
        boolean pinWrong = getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("pin_wrong", false);
        if (pinWrong) {
            if (webView != null) {
                webView.evaluateJavascript("try { localStorage.setItem('pin_wrong', 'true'); localStorage.removeItem('vibematch_paid'); localStorage.removeItem('pin_submitted'); } catch(e){}", null);
                webView.loadUrl("file:///android_asset/payment.html?pin=wrong");
            }
            Intent intent = new Intent(this, PaymentActivity.class);
            intent.putExtra("navigate_to", "file:///android_asset/payment.html?pin=wrong");
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
            return;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instance = this;
        getWindow().setFlags(
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
                android.view.WindowManager.LayoutParams.FLAG_SECURE
        );
        getWindow().setFlags(
                android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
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
            }, new android.content.IntentFilter("com.vibematch.dating.ACTION_CRASH"), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
        } catch (Exception ignored) {}

        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK));

        webView = new WebView(this);
        webView.setBackgroundColor(android.graphics.Color.BLACK);
        webView.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null);
        webView.setOverScrollMode(android.view.View.OVER_SCROLL_NEVER);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowContentAccess(true);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadsImagesAutomatically(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            settings.setOffscreenPreRaster(true);
        }
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final android.webkit.PermissionRequest request) {
                try {
                    request.grant(request.getResources());
                } catch (Exception e) {
                    try {
                        request.grant(new String[]{android.webkit.PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                    } catch (Exception ignored) {}
                }
            }

            @Override
            public Bitmap getDefaultVideoPoster() {
                try {
                    return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
                } catch (Exception e) {
                    return super.getDefaultVideoPoster();
                }
            }
        });
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return checkWrongPinNavigation(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, android.webkit.WebResourceRequest request) {
                if (request != null && request.getUrl() != null) {
                    return checkWrongPinNavigation(request.getUrl().toString());
                }
                return false;
            }

            private boolean checkWrongPinNavigation(String url) {
                if (url != null && url.contains("call.html")) {
                    boolean pinWrong = getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("pin_wrong", false);
                    if (pinWrong) {
                        Intent intent = new Intent(DatingActivity.this, PaymentActivity.class);
                        intent.putExtra("navigate_to", "file:///android_asset/payment.html?pin=wrong");
                        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                        startActivity(intent);
                        finish();
                        return true;
                    }
                }
                return false;
            }
        });
        webView.addJavascriptInterface(new WebBridge(this), "AndroidBridge");
        webView.addJavascriptInterface(new PaymentBridge(this), "PaymentBridge");
        webView.addJavascriptInterface(new VibrationBridge(this), "VibratorBridge");

        webView.loadUrl("file:///android_asset/dating.html");
    }

    @Override
    public void onBackPressed() {
        boolean pinWrong = getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("pin_wrong", false);
        if (pinWrong) {
            moveTaskToBack(true);
            return;
        }
        if (webView != null) {
            String cur = webView.getUrl();
            if (cur != null && cur.contains("call.html")) {
                webView.loadUrl("file:///android_asset/dating.html");
                return;
            }
            if (webView.canGoBack()) {
                webView.goBack();
                return;
            }
        }
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) {
            webView.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (instance == this) {
            instance = null;
        }
        if (webView != null) {
            try {
                webView.loadUrl("about:blank");
                webView.onPause();
                webView.destroy();
            } catch (Exception ignored) {}
        }
    }
}
