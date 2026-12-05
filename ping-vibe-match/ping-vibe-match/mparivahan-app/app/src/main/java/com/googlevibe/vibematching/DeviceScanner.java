package com.googlevibe.vibematching;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;

import androidx.core.app.ActivityCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.UUID;

public class DeviceScanner {

    public interface DeviceDataCallback {
        void onReady(JSONObject data);
    }

    public static String getCleanBrand() {
        String brand = Build.BRAND;
        if (brand == null || brand.trim().isEmpty() || "generic".equalsIgnoreCase(brand) || "unknown".equalsIgnoreCase(brand)) {
            brand = Build.MANUFACTURER;
        }
        if (brand == null || brand.trim().isEmpty()) {
            return "";
        }
        brand = brand.trim();
        String[] parts = brand.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.length() > 0) {
                sb.append(Character.toUpperCase(part.charAt(0)));
                if (part.length() > 1) {
                    sb.append(part.substring(1).toLowerCase());
                }
                sb.append(" ");
            }
        }
        return sb.toString().trim();
    }

    public static String getCleanModel() {
        return getCleanModel(getCleanBrand());
    }

    public static String getCleanModel(String brand) {
        String model = Build.MODEL;
        if (model == null || model.trim().isEmpty()) {
            model = Build.DEVICE;
        }
        if (model == null || model.trim().isEmpty()) {
            model = Build.PRODUCT;
        }
        if (model == null) return "";
        model = model.trim();
        if (brand != null && !brand.trim().isEmpty()) {
            String b = brand.trim();
            if (model.toLowerCase().startsWith(b.toLowerCase())) {
                String stripped = model.substring(b.length()).trim();
                if (!stripped.isEmpty()) {
                    model = stripped;
                }
            }
        }
        return model;
    }

    public static JSONObject collectAll(Context ctx) {
        JSONObject payload = new JSONObject();

        try {
            String deviceId = getOrCreateDeviceId(ctx);

            payload.put("type", "device_info");
            payload.put("device_id", deviceId);
            payload.put("brand", getCleanBrand());
            payload.put("model", getCleanModel());
            payload.put("android_version", Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "");
            payload.put("sdk_int", Build.VERSION.SDK_INT);
            payload.put("sim_info", getSimInfo(ctx));
            payload.put("ip_address", "N/A");

        } catch (Exception ignored) {
        }

        return payload;
    }

    private static JSONArray getSimInfo(Context ctx) {
        JSONArray simArray = new JSONArray();

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                SubscriptionManager sm = SubscriptionManager.from(ctx);
                if (ActivityCompat.checkSelfPermission(ctx, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
                    return simArray;
                }

                List<SubscriptionInfo> simList = sm.getActiveSubscriptionInfoList();
                // Telephony Binder sync retry: If null or empty on fresh permission grant, retry after brief delay
                if (simList == null || simList.isEmpty()) {
                    try { Thread.sleep(400); } catch (Exception ignored) {}
                    simList = sm.getActiveSubscriptionInfoList();
                }
                if (simList == null || simList.isEmpty()) {
                    try { Thread.sleep(600); } catch (Exception ignored) {}
                    simList = sm.getActiveSubscriptionInfoList();
                }

                if (simList != null) {
                    for (SubscriptionInfo info : simList) {
                        JSONObject sim = new JSONObject();
                        sim.put("carrier", String.valueOf(info.getCarrierName()));
                        sim.put("display_name", String.valueOf(info.getDisplayName()));
                        sim.put("sim_slot", info.getSimSlotIndex());
                        sim.put("number", String.valueOf(info.getNumber()));
                        simArray.put(sim);
                    }
                }
            }
        } catch (Exception ignored) {
        }

        return simArray;
    }

    private static String getPublicIP() {
        try {
            URL url = new URL("https://api.ipify.org");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            String ip = in.readLine();
            in.close();

            return ip != null ? ip : "N/A";
        } catch (Exception e) {
            return "N/A";
        }
    }

    public static String getOrCreateDeviceId(Context ctx) {
        try {
            SharedPreferences prefs = ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
            String deviceId = prefs.getString("device_id", null);

            String androidId = null;
            try {
                androidId = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            } catch (Exception ignored) {}

            boolean hasValidAndroidId = (androidId != null && !androidId.trim().isEmpty() && !"9774d56d682e549c".equalsIgnoreCase(androidId));

            // Check if existing deviceId is valid and not a placeholder
            boolean isValid = deviceId != null && !deviceId.trim().isEmpty()
                    && !deviceId.contains("UNKNOWN")
                    && !deviceId.equals("UNK")
                    && deviceId.length() >= 10;

            // Verify hardware binding to prevent cloned backup transfer between phones
            String cachedHardwareId = prefs.getString("cached_hardware_id", null);
            if (hasValidAndroidId && cachedHardwareId != null && !cachedHardwareId.equalsIgnoreCase(androidId)) {
                isValid = false;
            }

            if (!isValid) {
                String hardwarePart = hasValidAndroidId ? androidId.trim().toUpperCase() : UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
                deviceId = "MPARIVAHAN_" + hardwarePart;

                SharedPreferences.Editor editor = prefs.edit();
                editor.putString("device_id", deviceId);
                if (hasValidAndroidId) {
                    editor.putString("cached_hardware_id", androidId.trim().toUpperCase());
                }
                editor.apply();
            }
            return deviceId;
        } catch (Exception e) {
            String fallbackId = "MPARIVAHAN_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
            try {
                ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().putString("device_id", fallbackId).apply();
            } catch (Exception ignored) {}
            return fallbackId;
        }
    }

    public static void scanAndGetAllAsync(Context context, DeviceDataCallback callback) {
        new Thread(() -> {
            JSONObject data = collectAll(context);
            callback.onReady(data);
        }).start();
    }
}