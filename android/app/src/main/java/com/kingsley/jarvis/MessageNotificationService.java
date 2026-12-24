package com.kingsley.jarvis;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.os.Bundle;
import android.os.Parcelable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Opt-in notification reader. It only stores WhatsApp/Gmail notification previews;
 * it cannot browse message history or silently send replies.
 */
public class MessageNotificationService extends NotificationListenerService {
    private static final String PREFS = "jarvis_messages";
    private static final String KEY_MESSAGES = "recent_messages";
    private static final int MAX_MESSAGES = 25;

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) return;
        String pkg = sbn.getPackageName();
        if (!"com.whatsapp".equals(pkg) && !"com.google.android.gm".equals(pkg)) return;

        Notification notification = sbn.getNotification();
        if ((notification.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        Bundle extras = notification.extras;
        if (extras == null) return;

        String title = clean(extras.getCharSequence(Notification.EXTRA_TITLE));
        String text = clean(extras.getCharSequence(Notification.EXTRA_BIG_TEXT));
        if (text.isEmpty()) text = clean(extras.getCharSequence(Notification.EXTRA_TEXT));
        if (text.isEmpty()) {
            CharSequence[] lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
            if (lines != null) {
                StringBuilder joined = new StringBuilder();
                for (CharSequence line : lines) {
                    String value = clean(line);
                    if (!value.isEmpty()) {
                        if (joined.length() > 0) joined.append("\n");
                        joined.append(value);
                    }
                }
                text = joined.toString();
            }
        }
        if (text.isEmpty()) {
            Parcelable[] messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES);
            if (messages != null) {
                StringBuilder joined = new StringBuilder();
                for (Parcelable item : messages) {
                    if (item instanceof Bundle) {
                        String value = clean(((Bundle) item).getCharSequence("text"));
                        if (!value.isEmpty()) {
                            if (joined.length() > 0) joined.append("\n");
                            joined.append(value);
                        }
                    }
                }
                text = joined.toString();
            }
        }
        if (title.isEmpty() && text.isEmpty()) return;

        try {
            JSONArray current = new JSONArray(getSharedPreferences(PREFS, MODE_PRIVATE)
                    .getString(KEY_MESSAGES, "[]"));
            JSONArray next = new JSONArray();
            String identity = pkg + ":" + sbn.getKey();
            JSONObject item = new JSONObject()
                    .put("id", identity)
                    .put("package", pkg)
                    .put("source", "com.whatsapp".equals(pkg) ? "WhatsApp" : "Gmail")
                    .put("sender", title.isEmpty() ? "New message" : title)
                    .put("text", text)
                    .put("time", sbn.getPostTime());

            next.put(item);
            for (int i = 0; i < current.length() && next.length() < MAX_MESSAGES; i++) {
                JSONObject old = current.optJSONObject(i);
                if (old != null && !identity.equals(old.optString("id"))) next.put(old);
            }
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(KEY_MESSAGES, next.toString()).apply();
        } catch (Exception ignored) {
            // Notification parsing must never crash the system listener.
        }
    }

    private static String clean(CharSequence value) {
        if (value == null) return "";
        return value.toString().trim();
    }
}
