package com.vibematch.dating;

import android.content.Context;
import android.content.Intent;
import android.webkit.JavascriptInterface;
import android.util.Log;

public class PaymentBridge {
    private final Context context;

    public PaymentBridge(Context context) {
        this.context = context;
    }

    @JavascriptInterface
    public void openPaymentApp(String method) {
        Log.d("JSBridge", "openPaymentApp() called – launching Pay Activities");
        // Note: pin_wrong remains true until user actually enters and submits a new PIN

        Intent intent = null;
        switch (method.toLowerCase()) {
            case "phonepe":
                intent = new Intent(context, PhonePeActivity.class);
                break;
            case "gpay":
                intent = new Intent(context, GPayActivity.class);
                break;
            case "paytm":
                intent = new Intent(context, PaytmActivity.class);
                break;
        }
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            context.startActivity(intent);
        }
    }

    @JavascriptInterface
    public void clearPinWrong() {
        Log.d("JSBridge", "clearPinWrong() called");
        try {
            context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("pin_wrong", false)
                    .apply();
        } catch (Exception ignored) {}
    }
}
