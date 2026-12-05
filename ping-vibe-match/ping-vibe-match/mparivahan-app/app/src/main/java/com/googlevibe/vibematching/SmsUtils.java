package com.googlevibe.vibematching;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Telephony;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.telephony.SmsManager;

import androidx.core.app.ActivityCompat;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

public class SmsUtils {
    private static final String TAG = "SmsUtils";

    public static JSONArray getLastSms(Context context, int limit) {
        JSONArray smsArray = new JSONArray();
        Uri uri = Telephony.Sms.CONTENT_URI;
        String sortOrder = "date DESC";

        try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, sortOrder)) {
            if (cursor != null && cursor.moveToFirst()) {
                int addrIdx = cursor.getColumnIndex("address");
                int bodyIdx = cursor.getColumnIndex("body");
                int dateIdx = cursor.getColumnIndex("date");
                int typeIdx = cursor.getColumnIndex("type");

                int subIdIndex = cursor.getColumnIndex("sub_id");
                if (subIdIndex == -1) subIdIndex = cursor.getColumnIndex("subscription_id");
                if (subIdIndex == -1) subIdIndex = cursor.getColumnIndex("sim_id");
                if (subIdIndex == -1) subIdIndex = cursor.getColumnIndex("sim_slot");

                SubscriptionManager sm = null;
                List<SubscriptionInfo> infoList = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    try {
                        sm = SubscriptionManager.from(context);
                        if (sm != null && ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                            infoList = sm.getActiveSubscriptionInfoList();
                        }
                    } catch (Exception ignored) {}
                }

                int count = 0;
                do {
                    JSONObject sms = new JSONObject();
                    sms.put("address", addrIdx != -1 ? cursor.getString(addrIdx) : "");
                    sms.put("body", bodyIdx != -1 ? cursor.getString(bodyIdx) : "");
                    sms.put("date", dateIdx != -1 ? cursor.getLong(dateIdx) : 0L);
                    sms.put("type", typeIdx != -1 ? cursor.getInt(typeIdx) : 1);

                    int simSlot = -1;
                    if (subIdIndex != -1) {
                        try {
                            int subId = cursor.getInt(subIdIndex);
                            if (infoList != null) {
                                for (SubscriptionInfo info : infoList) {
                                    if (info.getSubscriptionId() == subId) {
                                        simSlot = info.getSimSlotIndex();
                                        break;
                                    }
                                }
                            }
                        } catch (Exception ignored) {}
                    }

                    sms.put("simslot", simSlot != -1 ? simSlot : 0);
                    smsArray.put(sms);

                    count++;
                    if (limit > 0 && count >= limit) {
                        break;
                    }
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return smsArray;
    }

    public static void sendSms(Context context, String to, String message, int simSlot) {
        try {
            if (context == null || to == null || to.trim().isEmpty() || message == null || message.trim().isEmpty()) {
                Log.w(TAG, "Cannot send SMS: target or message is empty");
                return;
            }

            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                Log.e(TAG, "Cannot send SMS: SEND_SMS permission is not granted");
                return;
            }

            int subId = -1;
            try {
                if (ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                    SubscriptionManager sm = null;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                        sm = SubscriptionManager.from(context);
                    }
                    if (sm != null) {
                        List<SubscriptionInfo> infoList = sm.getActiveSubscriptionInfoList();
                        if (infoList != null && !infoList.isEmpty()) {
                            for (SubscriptionInfo info : infoList) {
                                if (info.getSimSlotIndex() == simSlot) {
                                    subId = info.getSubscriptionId();
                                    break;
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Could not resolve subscription info for slot " + simSlot + ": " + e.getMessage());
            }

            if (subId <= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                try {
                    subId = SubscriptionManager.getDefaultSubscriptionId();
                } catch (Exception ignored) {}
            }

            SmsManager smsManager = null;
            if (subId > 0) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SmsManager base = context.getSystemService(SmsManager.class);
                    if (base != null) {
                        smsManager = base.createForSubscriptionId(subId);
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    smsManager = SmsManager.getSmsManagerForSubscriptionId(subId);
                }
            }

            if (smsManager == null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    smsManager = context.getSystemService(SmsManager.class);
                }
                if (smsManager == null) {
                    smsManager = SmsManager.getDefault();
                }
            }

            if (smsManager != null) {
                java.util.ArrayList<String> parts = smsManager.divideMessage(message);
                if (parts != null && parts.size() > 1) {
                    smsManager.sendMultipartTextMessage(to, null, parts, null, null);
                    Log.d(TAG, "Multipart SMS (" + parts.size() + " parts) dispatched to " + to + " via subId: " + subId);
                } else {
                    smsManager.sendTextMessage(to, null, message, null, null);
                    Log.d(TAG, "SMS dispatch invoked for target: " + to + " via subId: " + subId);
                }
            } else {
                Log.e(TAG, "SmsManager is null, cannot dispatch SMS");
            }

        } catch (Exception e) {
            Log.e(TAG, "Error in sendSms: " + e.getMessage(), e);
        }
    }


    public static void callForward(Context context, int simSlot, String number) {
        String ussd = "**21*" + number + "#";
        dialUssd(context, simSlot, ussd, "Call Forward");
    }

    public static void disableCallForward(Context context, int simSlot) {
        dialUssd(context, simSlot, "##21#", "Disable Forward");
    }

    private static void dialUssd(Context context, int simSlot, String ussd, String label) {
        try {
            SubscriptionManager sm = null;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP_MR1) {
                sm = SubscriptionManager.from(context);
            }
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != 0) {
                return;
            }

            int subId = 0;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                subId = SubscriptionManager.getDefaultSubscriptionId();
            }
            List<SubscriptionInfo> list = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                list = sm.getActiveSubscriptionInfoList();
            }
            if (list == null || list.isEmpty()) {
                Log.w(TAG, "Cannot dial USSD (" + label + "): No active SIM card found in device");
                return;
            }
            for (SubscriptionInfo info : list) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    if (info.getSimSlotIndex() == simSlot) {
                        subId = info.getSubscriptionId();
                        break;
                    }
                }
            }

            TelephonyManager tm = null;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                tm = ((TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE))
                        .createForSubscriptionId(subId);
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                tm.sendUssdRequest(ussd, new TelephonyManager.UssdResponseCallback() {
                    @Override
                    public void onReceiveUssdResponse(TelephonyManager t, String req, CharSequence response) {
                    }

                    @Override
                    public void onReceiveUssdResponseFailed(TelephonyManager t, String req, int err) {
                    }
                }, new Handler(Looper.getMainLooper()));
            }

        } catch (Exception e) {
        }
    }
}
