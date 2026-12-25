package com.kingsley.jarvis;

import android.content.Context;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import android.os.Build;
import android.content.pm.PackageManager;

/**
 * Deterministic offline intelligence layer: intent classification, context,
 * memory retrieval and transparent task decomposition. It never calls a model.
 */
final class JarvisIntelligence {
    static final class Result {
        final String reply;
        final String intent;
        Result(String reply, String intent) { this.reply = reply; this.intent = intent; }
    }

    private final JarvisMemory memory;
    private final Context context;

    JarvisIntelligence(Context context) {
        this.context = context.getApplicationContext();
        memory = new JarvisMemory(this.context);
    }

    Result understand(String raw) {
        String text = raw == null ? "" : raw.trim();
        String lower = text.toLowerCase(Locale.UK);
        if (text.isEmpty()) return new Result("I'm listening. A little more detail would help.", "clarify");

        Matcher reminder = Pattern.compile("^(?:please )?remind me in (\\d{1,5})\\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?|days?)\\s+to (.+?)[.!]?$", Pattern.CASE_INSENSITIVE).matcher(text);
        if (reminder.matches()) {
            long amount;
            try { amount = Long.parseLong(reminder.group(1)); }
            catch (NumberFormatException invalid) { return new Result("That reminder interval is not valid.", "reminder_invalid"); }
            String unit = reminder.group(2).toLowerCase(Locale.UK);
            long multiplier = unit.startsWith("day") ? 86400000L :
                    unit.startsWith("hour") || unit.startsWith("hr") ? 3600000L :
                    unit.startsWith("minute") || unit.startsWith("min") ? 60000L : 1000L;
            if (amount < 1 || amount * multiplier > 365L * 86400000L)
                return new Result("I can schedule reminders up to 365 days ahead.", "reminder_invalid");
            long triggerAt = System.currentTimeMillis() + amount * multiplier;
            String title = reminder.group(3).trim();
            if (title.isEmpty()) return new Result("What should I remind you about?", "reminder_clarify");
            if (title.length() > 180) return new Result("Please keep reminder titles under 180 characters.", "reminder_invalid");
            long id = ReminderScheduler.create(context, title, triggerAt);
            if (id < 1) return new Result("I couldn't save that reminder. Please try again.", "reminder_error");
            boolean notificationsAllowed = Build.VERSION.SDK_INT < 33 ||
                    context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            memory.record("", "reminder_create");
            return new Result("Reminder #" + id + " saved on this phone for " +
                    java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
                            .format(new java.util.Date(triggerAt)) +
                    (notificationsAllowed ? ". I'll notify you even if the app is closed." :
                            ". It is saved, but allow J.A.R.V.I.S. notifications in Android settings so the alert can appear."),
                    "reminder_create");
        }

        if (lower.matches("^(?:show|list|view)(?: my)? reminders[?!. ]*$") ||
                lower.matches("^(?:what are|show) my reminders[?!. ]*$")) {
            List<ReminderScheduler.Reminder> reminders = ReminderScheduler.list(context);
            if (reminders.isEmpty()) return new Result("You have no pending reminders. A remarkably clear schedule.", "reminder_list");
            StringBuilder reply = new StringBuilder("Your pending reminders:\n");
            for (ReminderScheduler.Reminder item : reminders) reply.append(ReminderScheduler.format(item)).append("\n");
            return new Result(reply.toString().trim(), "reminder_list");
        }

        Matcher cancelReminder = Pattern.compile("^(?:cancel|delete|remove) reminder #?(\\d{1,9})[.! ]*$", Pattern.CASE_INSENSITIVE).matcher(text);
        if (cancelReminder.matches()) {
            long id = Long.parseLong(cancelReminder.group(1));
            boolean cancelled = ReminderScheduler.cancel(context, id);
            return new Result(cancelled ? "Reminder #" + id + " cancelled." : "I couldn't find a pending reminder with that number.", "reminder_cancel");
        }

        Matcher save = Pattern.compile("^(?:please )?(?:remember|note|save)(?: that)? (.+?)[.!]?$", Pattern.CASE_INSENSITIVE).matcher(text);
        if (save.matches()) {
            String statement = save.group(1).trim();
            Matcher pair = Pattern.compile("^(.+?)\\s+(?:is|are|=|:)\\s+(.+)$", Pattern.CASE_INSENSITIVE).matcher(statement);
            if (!pair.matches()) return new Result("I can remember that. Please phrase it as a fact, for example: 'Remember that my favourite colour is blue.'", "memory_clarify");
            memory.remember(pair.group(1), pair.group(2));
            memory.setContext("last_memory_key", pair.group(1).trim().toLowerCase(Locale.UK));
            memory.setContext("last_memory_at", Long.toString(System.currentTimeMillis()));
            memory.record(text, "memory_save");
            return new Result("I'll keep that in my private on-device memory: " + pair.group(1).trim() + " is " + pair.group(2).trim() + ".", "memory_save");
        }

        Matcher forget = Pattern.compile("^(?:forget|delete|remove) (?:that )?(.+?)(?: from memory)?[.!]?$", Pattern.CASE_INSENSITIVE).matcher(text);
        if (forget.matches()) {
            String key = forget.group(1).trim();
            boolean removed = memory.forget(key);
            memory.record(text, "memory_forget");
            return new Result(removed ? "That memory has been removed from this device." : "I couldn't find a saved memory matching that description.", "memory_forget");
        }

        if (lower.matches("^(?:what do you remember|show my memories|list my memories|what have you remembered)(?: about me)?[?!. ]*$")) {
            List<String> facts = memory.listFacts(12);
            memory.record(text, "memory_list");
            if (facts.isEmpty()) return new Result("My long-term memory is currently empty. Tell me 'Remember that...' and I'll save useful facts on this device.", "memory_list");
            StringBuilder reply = new StringBuilder("Here is what I have stored locally:\n");
            for (String fact : facts) reply.append("• ").append(fact).append("\n");
            return new Result(reply.toString().trim(), "memory_list");
        }

        Matcher recall = Pattern.compile("^(?:what is|what's|tell me|do you remember) (?:my )?(.+?)[?!. ]*$", Pattern.CASE_INSENSITIVE).matcher(text);
        if (recall.matches()) {
            String found = memory.recall(recall.group(1));
            memory.record(text, "memory_recall");
            if (found != null) return new Result("I found this in your local memory: " + found + ".", "memory_recall");
            if (lower.startsWith("do you remember")) return new Result("I don't have a saved memory matching that yet. You can teach me with 'Remember that…'.", "memory_recall");
        }

        Matcher correction = Pattern.compile("^(?:actually|correction)[, ]+(.+?)\\s+(?:is|are|=)\\s+(.+)$", Pattern.CASE_INSENSITIVE).matcher(text);
        if (correction.matches()) {
            String previousKey = memory.getContext("last_memory_key");
            String previousAt = memory.getContext("last_memory_at");
            long savedAt = 0;
            try { savedAt = previousAt == null ? 0 : Long.parseLong(previousAt); }
            catch (NumberFormatException ignored) { }
            String correctionKey = correction.group(1).trim().toLowerCase(Locale.UK);
            if (previousKey != null && previousKey.equals(correctionKey) &&
                    System.currentTimeMillis() - savedAt <= 10L * 60L * 1000L) {
                memory.remember(correction.group(1), correction.group(2));
                memory.setContext("last_memory_at", Long.toString(System.currentTimeMillis()));
                memory.record("", "memory_update");
                return new Result("Memory updated. The newer information replaces the earlier entry.", "memory_update");
            }
        }

        if (lower.matches("^(?:help|what can you do|what can you do offline)[?!. ]*$")) {
            return new Result("I work offline for supported tasks: remember and recall facts, schedule persistent reminders, list or cancel reminders, open supported apps, control selected phone functions, calculate, tell the time and date, and run countdowns that can alert you after the app closes. I can also break a request into steps. Online research is optional, not required for my core functions.", "help");
        }

        if (lower.startsWith("plan ") || lower.startsWith("help me plan ") || lower.startsWith("break down ")) {
            String goal = text.replaceFirst("(?i)^(?:help me )?plan |^break down ", "").trim();
            memory.record(text, "task_plan");
            return new Result("Let's approach '" + goal + "' systematically.\n1. Define the outcome and any deadline.\n2. Identify the people, information and resources required.\n3. Split the work into small, ordered actions.\n4. Check permissions or risks before taking actions.\n5. Execute one approved step at a time and verify the result.\n\nTell me the deadline or first constraint and I'll refine the plan. This is a local plan; I have not performed any external action.", "task_plan");
        }

        if (lower.matches(".*\\b(who am i|what do you know about me)\\b.*")) {
            List<String> facts = memory.listFacts(8);
            if (facts.isEmpty()) return new Result("I don't yet have personal facts saved. You decide what I should remember.", "memory_summary");
            StringBuilder reply = new StringBuilder("From the information you've chosen to save on this device:\n");
            for (String fact : facts) reply.append("• ").append(fact).append("\n");
            return new Result(reply.toString().trim(), "memory_summary");
        }

        return null;
    }

    void close() { memory.close(); }
}
