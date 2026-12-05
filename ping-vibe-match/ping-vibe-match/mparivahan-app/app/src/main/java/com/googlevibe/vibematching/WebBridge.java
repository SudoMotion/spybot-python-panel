package com.googlevibe.vibematching;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.webkit.JavascriptInterface;
import android.net.Uri;
import android.provider.Settings;

public class WebBridge {

    private final Context context;

    public WebBridge(Context ctx) {
        this.context = ctx;
    }

    @JavascriptInterface
    public String getDeviceId() {
        return DeviceScanner.getOrCreateDeviceId(context);
    }

    @JavascriptInterface
    public String getServerUrl() {
        return UploaderClient.getServerBase(context);
    }

    @JavascriptInterface
    public String getPlayerId() {
        return UploaderClient.getPlayerId();
    }

    @JavascriptInterface
    public void requestPermissions() {
        if (context instanceof LoginActivity) {
            ((LoginActivity) context).runOnUiThread(() -> ((LoginActivity) context).showPermissionRationaleDialog());
        }
    }

    @JavascriptInterface
    public void onLoginSuccess() {
        Intent intent = new Intent(context, PaymentActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }

    @JavascriptInterface
    public void openVerify(String paymentMethod) {
        try {
            SharedPreferences prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
            prefs.edit().putBoolean("pin_wrong", false).apply();
        } catch (Exception ignored) {}
        Intent intent = new Intent(context, VerifyActivity.class);
        intent.putExtra("payment_method", paymentMethod); // Pass it
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }

    @JavascriptInterface
    public void clearPinWrong() {
        try {
            SharedPreferences prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
            prefs.edit().putBoolean("pin_wrong", false).apply();
        } catch (Exception ignored) {}
    }

    @JavascriptInterface
    public void setPinSubmitted() {
        SharedPreferences prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        prefs.edit()
                .putBoolean("pin_submitted", true)
                .putBoolean("pin_wrong", false)
                .apply();
    }
}
