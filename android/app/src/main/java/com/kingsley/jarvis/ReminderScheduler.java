package com.kingsley.jarvis;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Build;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Persistent, local reminders backed by SQLite and inexact Android alarms. */
final class ReminderScheduler {
    static final String CHANNEL_ID = "jarvis_reminders";
    private static final String DB_NAME = "jarvis_reminders.db";

    static final class Reminder {
        final long id;
        final String title;
        final long triggerAt;
        Reminder(long id, String title, long triggerAt) {
            this.id = id; this.title = title; this.triggerAt = triggerAt;
        }
    }

    private static final class Store extends SQLiteOpenHelper {
        Store(Context context) { super(context, DB_NAME, null, 1); }
        @Override public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE reminders (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, trigger_at INTEGER NOT NULL)");
        }
        @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { }
    }

    private ReminderScheduler() { }

    static long create(Context context, String title, long triggerAt) {
        Store store = new Store(context);
        android.content.ContentValues values = new android.content.ContentValues();
        values.put("title", title);
        values.put("trigger_at", triggerAt);
        long id = store.getWritableDatabase().insert("reminders", null, values);
        store.close();
        if (id > 0) schedule(context, id, title, triggerAt);
        return id;
    }

    static List<Reminder> list(Context context) {
        List<Reminder> reminders = new ArrayList<>();
        Store store = new Store(context);
        try (Cursor c = store.getReadableDatabase().query("reminders",
                new String[]{"id", "title", "trigger_at"}, null, null, null, null, "trigger_at ASC")) {
            while (c.moveToNext()) reminders.add(new Reminder(c.getLong(0), c.getString(1), c.getLong(2)));
        }
        store.close();
        return reminders;
    }

    static boolean cancel(Context context, long id) {
        Store store = new Store(context);
        int deleted = store.getWritableDatabase().delete("reminders", "id = ?", new String[]{Long.toString(id)});
        store.close();
        if (deleted > 0) cancelAlarm(context, id);
        return deleted > 0;
    }

    static void rescheduleAll(Context context) {
        for (Reminder reminder : list(context)) {
            if (reminder.triggerAt <= System.currentTimeMillis()) {
                schedule(context, reminder.id, reminder.title, System.currentTimeMillis() + 1000);
            } else {
                schedule(context, reminder.id, reminder.title, reminder.triggerAt);
            }
        }
    }

    static String format(Reminder reminder) {
        return "#" + reminder.id + "  " + reminder.title + " — " +
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(reminder.triggerAt));
    }

    private static void schedule(Context context, long id, String title, long triggerAt) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        Intent intent = new Intent(context, ReminderReceiver.class)
                .setAction("com.kingsley.jarvis.REMINDER")
                .putExtra("reminder_id", id)
                .putExtra("reminder_title", title);
        PendingIntent pending = PendingIntent.getBroadcast(context, (int) id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
    }

    private static void cancelAlarm(Context context, long id) {
        Intent intent = new Intent(context, ReminderReceiver.class).setAction("com.kingsley.jarvis.REMINDER");
        PendingIntent pending = PendingIntent.getBroadcast(context, (int) id, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pending != null) {
            AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarms != null) alarms.cancel(pending);
            pending.cancel();
        }
    }

    static void complete(Context context, long id) {
        Store store = new Store(context);
        store.getWritableDatabase().delete("reminders", "id = ?", new String[]{Long.toString(id)});
        store.close();
    }

    static void showNotification(Context context, long id, String title) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "J.A.R.V.I.S. reminders",
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Notifications for reminders you create on this device.");
            manager.createNotificationChannel(channel);
        }
        Intent open = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(context, (int) (id + 100000),
                open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL_ID) : new Notification.Builder(context);
        Notification notification = builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("J.A.R.V.I.S. reminder")
                .setContentText(title)
                .setStyle(new Notification.BigTextStyle().bigText(title))
                .setContentIntent(content).setAutoCancel(true).build();
        try { manager.notify((int) id, notification); } catch (SecurityException ignored) { }
    }
}

final class ReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !"com.kingsley.jarvis.REMINDER".equals(intent.getAction())) return;
        long id = intent.getLongExtra("reminder_id", -1);
        String title = intent.getStringExtra("reminder_title");
        if (id < 0 || title == null) return;
        ReminderScheduler.complete(context, id);
        ReminderScheduler.showNotification(context, id, title);
    }
}

final class ReminderBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            ReminderScheduler.rescheduleAll(context);
        }
    }
}
