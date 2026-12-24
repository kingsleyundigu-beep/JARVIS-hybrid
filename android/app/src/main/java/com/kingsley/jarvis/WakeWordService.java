package com.kingsley.jarvis;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import ai.picovoice.porcupine.PorcupineManager;
import ai.picovoice.porcupine.PorcupineManagerCallback;
import java.io.InputStream;

/** Opt-in on-device wake word service. Audio is processed locally by Porcupine. */
public class WakeWordService extends Service {
    public static final String ACTION_START = "com.kingsley.jarvis.WAKE_START";
    public static final String ACTION_STOP = "com.kingsley.jarvis.WAKE_STOP";
    private static final String CHANNEL = "jarvis_wake";
    private static final int NOTIFICATION_ID = 7201;
    private PorcupineManager manager;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopWakeWord();
            stopSelf();
            return START_NOT_STICKY;
        }
        startForegroundCompat();
        startWakeWord();
        return START_STICKY;
    }

    private void startWakeWord() {
        if (manager != null) return;
        SharedPreferences prefs = getSharedPreferences("jarvis", MODE_PRIVATE);
        String accessKey = prefs.getString("picovoice_access_key", "");
        if (accessKey.trim().isEmpty()) {
            updateNotification("Wake word is not configured. Add your private Picovoice key in J.A.R.V.I.S. settings.");
            stopSelf();
            return;
        }
        try (InputStream ignored = getAssets().open("jarvis_android.ppn")) {
            // Validate the user-provided custom "Hey J.A.R.V.I.S." model is packaged.
        } catch (Exception missingModel) {
            updateNotification("Wake word model missing. Add jarvis_android.ppn to app/src/main/assets.");
            stopSelf();
            return;
        }
        try {
            PorcupineManagerCallback callback = keywordIndex -> {
                try {
                    if (manager != null) manager.stop();
                } catch (Exception ignored) { }
                updateNotification("Wake phrase detected. Tap here to speak to J.A.R.V.I.S.");
                Intent open = new Intent(this, MainActivity.class);
                open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                open.putExtra("jarvis_wake_detected", true);
                PendingIntent pending = PendingIntent.getActivity(this, 7202, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                Notification notification = buildNotification("Wake phrase detected. Tap to speak.", pending);
                getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, notification);
            };
            manager = new PorcupineManager.Builder()
                .setAccessKey(accessKey)
                .setKeywordPaths(new String[]{"jarvis_android.ppn"})
                .build(getApplicationContext(), callback);
            manager.start();
            updateNotification("Listening locally for Hey J.A.R.V.I.S. • Tap to stop");
        } catch (Exception error) {
            updateNotification("Wake-word engine could not start. Check your key and keyword model.");
            stopWakeWord();
            stopSelf();
        }
    }

    private void startForegroundCompat() {
        Notification notification = buildNotification("Starting local wake-word listener…", null);
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private Notification buildNotification(String text, PendingIntent contentIntent) {
        Intent stop = new Intent(this, WakeWordService.class).setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(this, 7203, stop,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        builder.setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("J.A.R.V.I.S. voice awakener")
            .setContentText(text)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop listening", stopPending);
        if (contentIntent != null) builder.setContentIntent(contentIntent).setAutoCancel(false);
        return builder.build();
    }

    private void updateNotification(String text) {
        getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, buildNotification(text, null));
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "J.A.R.V.I.S. voice awakener", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Visible status for the optional on-device wake-word microphone service.");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private void stopWakeWord() {
        if (manager != null) {
            try { manager.stop(); } catch (Exception ignored) { }
            manager.delete();
            manager = null;
        }
        getSystemService(NotificationManager.class).cancel(NOTIFICATION_ID);
        stopForeground(true);
    }

    @Override public void onDestroy() {
        stopWakeWord();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
