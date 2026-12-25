package com.kingsley.jarvis;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Receives scheduled local reminder alarms and posts a notification. */
public final class ReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !"com.kingsley.jarvis.REMINDER".equals(intent.getAction())) return;
        long id = intent.getLongExtra("reminder_id", -1);
        String title = intent.getStringExtra("reminder_title");
        if (id < 0 || title == null) return;
        ReminderScheduler.complete(context, id);
        ReminderScheduler.showNotification(context, id, title);
    }
}
