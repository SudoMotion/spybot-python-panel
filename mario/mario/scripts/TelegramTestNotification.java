package com.floatingmenu;

import android.app.Activity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Controller for user-authorized test-event notifications initiated within MARIO CORE.
 * Ensures:
 * 1. Strict deduplication of test events (preventing duplicate alerts).
 * 2. Formatted, clearly labeled test message payload.
 * 3. Synchronous verification against Telegram API response.
 * 4. Zero interception of SMS from unrelated applications.
 */
public class TelegramTestNotification {

    // Deduplication cache: eventId -> timestamp (millis)
    private static final ConcurrentHashMap<String, Long> sRecentEvents = new ConcurrentHashMap<String, Long>();
    private static final long DEDUP_WINDOW_MS = 60000; // 60 seconds

    /**
     * Checks whether an event ID is a duplicate within the deduplication window.
     */
    public static boolean isDuplicate(String eventId) {
        if (eventId == null || eventId.trim().isEmpty()) return false;
        long now = System.currentTimeMillis();
        Long prev = sRecentEvents.get(eventId);
        if (prev != null && (now - prev) < DEDUP_WINDOW_MS) {
            return true;
        }
        sRecentEvents.put(eventId, now);
        // Purge expired entries
        if (sRecentEvents.size() > 50) {
            for (String key : sRecentEvents.keySet()) {
                Long t = sRecentEvents.get(key);
                if (t != null && (now - t) > DEDUP_WINDOW_MS) {
                    sRecentEvents.remove(key);
                }
            }
        }
        return false;
    }

    public static void clearHistory() {
        sRecentEvents.clear();
    }

    /**
     * Dispatches a user-authorized test event notification and verifies delivery.
     */
    public static void sendAuthorizedTestEvent(final Activity activity, final String rawEventId, final String rawTitle, final String rawDetail, final TelegramConnection.ActionCallback callback) {
        final String eventId = (rawEventId == null || rawEventId.trim().isEmpty())
                ? "TEST-" + System.currentTimeMillis()
                : rawEventId.trim();
        final String title = (rawTitle == null || rawTitle.trim().isEmpty())
                ? "User-Authorized Test Notification"
                : rawTitle.trim();
        final String detail = (rawDetail == null || rawDetail.trim().isEmpty())
                ? "Diagnostic verification initiated in MARIO CORE"
                : rawDetail.trim();

        if (isDuplicate(eventId)) {
            dispatchResult(activity, callback, false, "Duplicate test event suppressed: " + eventId);
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                String[] cfg = TelegramConfig.loadConfigSync();
                String token = cfg != null && cfg.length > 0 ? cfg[0] : null;
                String chatId = cfg != null && cfg.length > 1 ? cfg[1] : null;

                if (token == null || token.isEmpty() || chatId == null || chatId.isEmpty()) {
                    dispatchResult(activity, callback, false, "Telegram credentials not configured. Please connect first.");
                    return;
                }

                String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
                String htmlText = "🧪 <b>[MARIO CORE TEST EVENT]</b>\n\n"
                        + "<b>Event ID:</b> <code>" + TelegramConfig.escapeHtml(eventId) + "</code>\n"
                        + "<b>Title:</b> " + TelegramConfig.escapeHtml(title) + "\n"
                        + "<b>Details:</b> <code>" + TelegramConfig.escapeHtml(detail) + "</code>\n"
                        + "<b>Timestamp:</b> <code>" + timestamp + "</code>\n"
                        + "<b>Status:</b> User-Authorized Diagnostic Notification";

                // 1. Direct HTTPS attempt
                TelegramConnection.DeliveryResult directResult = TelegramConnection.sendDirect(token, chatId, htmlText, 8000);
                if (directResult.success) {
                    dispatchResult(activity, callback, true, "Test Event Delivered (Msg ID: " + directResult.messageId + ")");
                    return;
                }

                // If auth error, do not retry
                if (directResult.httpCode == 401 || directResult.httpCode == 400 || directResult.httpCode == 403) {
                    dispatchResult(activity, callback, false, "Telegram Delivery Failed: " + directResult.message);
                    return;
                }

                // 2. Loopback socket fallback (port 48290)
                TelegramConnection.DeliveryResult sockResult = TelegramConnection.sendViaDaemonSocket(
                        "TEST_EVENT",
                        eventId,
                        title + " | " + detail,
                        8000
                );

                if (sockResult.success) {
                    dispatchResult(activity, callback, true, "Test Event Delivered (Msg ID: " + sockResult.messageId + ")");
                } else {
                    String failMsg = sockResult.message != null && !sockResult.message.isEmpty()
                            ? sockResult.message
                            : directResult.message;
                    dispatchResult(activity, callback, false, "Telegram Delivery Failed: " + failMsg);
                }
            }
        }).start();
    }

    private static void dispatchResult(final Activity activity, final TelegramConnection.ActionCallback callback, final boolean success, final String message) {
        if (activity != null) {
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (callback != null) callback.onResult(success, message);
                }
            });
        } else if (callback != null) {
            callback.onResult(success, message);
        }
    }
}
