package com.kingsley.jarvis;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Private, on-device structured memory. No network access and no external provider. */
final class JarvisMemory extends SQLiteOpenHelper {
    private static final String DB_NAME = "jarvis_memory.db";
    private static final int DB_VERSION = 2;

    JarvisMemory(Context context) { super(context, DB_NAME, null, DB_VERSION); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE facts (memory_key TEXT PRIMARY KEY, memory_value TEXT NOT NULL, updated_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE activity (id INTEGER PRIMARY KEY AUTOINCREMENT, utterance TEXT NOT NULL, intent TEXT NOT NULL, created_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE context (context_key TEXT PRIMARY KEY, context_value TEXT NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Earlier builds stored raw user utterances. Remove them during upgrade.
            db.execSQL("UPDATE activity SET utterance = ''");
        }
    }

    void remember(String key, String value) {
        String cleanKey = normalize(key);
        if (cleanKey.isEmpty() || value == null || value.trim().isEmpty()) return;
        ContentValues row = new ContentValues();
        row.put("memory_key", cleanKey);
        row.put("memory_value", value.trim());
        row.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("facts", null, row, SQLiteDatabase.CONFLICT_REPLACE);
    }

    String recall(String query) {
        String needle = normalize(query);
        if (needle.isEmpty()) return null;
        String[] terms = needle.replaceAll("\\b(my|the|a|an|is|are|what|whats|tell|me|about)\\b", " ").trim().split("\\s+");
        StringBuilder where = new StringBuilder();
        List<String> args = new ArrayList<>();
        for (String term : terms) {
            if (term.length() < 2) continue;
            if (where.length() > 0) where.append(" AND ");
            where.append("(memory_key LIKE ? OR memory_value LIKE ?)");
            args.add("%" + term + "%");
            args.add("%" + term + "%");
        }
        if (where.length() == 0) return null;
        try (Cursor cursor = getReadableDatabase().query("facts",
                new String[]{"memory_key", "memory_value"}, where.toString(),
                args.toArray(new String[0]), null, null, "updated_at DESC", "1")) {
            if (cursor.moveToFirst()) return cursor.getString(0) + " = " + cursor.getString(1);
        }
        return null;
    }

    List<String> listFacts(int limit) {
        List<String> facts = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("facts",
                new String[]{"memory_key", "memory_value"}, null, null, null, null,
                "updated_at DESC", Integer.toString(Math.max(1, Math.min(limit, 100))))) {
            while (cursor.moveToNext()) facts.add(cursor.getString(0) + " = " + cursor.getString(1));
        }
        return facts;
    }

    boolean forget(String key) {
        String cleanKey = normalize(key);
        return getWritableDatabase().delete("facts", "memory_key = ?", new String[]{cleanKey}) > 0;
    }

    /** Record only the skill category and timestamp; never persist raw conversation text. */
    void record(String utterance, String intent) {
        ContentValues row = new ContentValues();
        row.put("utterance", "");
        row.put("intent", intent == null ? "unknown" : intent);
        row.put("created_at", System.currentTimeMillis());
        getWritableDatabase().insert("activity", null, row);
    }

    void setContext(String key, String value) {
        ContentValues row = new ContentValues();
        row.put("context_key", key);
        row.put("context_value", value);
        getWritableDatabase().insertWithOnConflict("context", null, row, SQLiteDatabase.CONFLICT_REPLACE);
    }

    String getContext(String key) {
        try (Cursor cursor = getReadableDatabase().query("context",
                new String[]{"context_value"}, "context_key = ?", new String[]{key},
                null, null, null, "1")) {
            return cursor.moveToFirst() ? cursor.getString(0) : null;
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.UK).replaceAll("\\s+", " ");
    }
}
