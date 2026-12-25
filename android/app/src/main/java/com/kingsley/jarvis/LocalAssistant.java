package com.kingsley.jarvis;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small deterministic offline skill set. It never executes operating-system commands. */
final class LocalAssistant {
    static final class Result {
        final String reply;
        final long timerMillis;
        Result(String reply, long timerMillis) {
            this.reply = reply;
            this.timerMillis = timerMillis;
        }
    }

    private LocalAssistant() {}

    static Result respond(String message) {
        String text = message == null ? "" : message.trim();
        String lower = text.toLowerCase(Locale.UK);
        if (lower.isEmpty()) return new Result("I am listening. A little more detail would be useful.", 0);

        Matcher timer = Pattern.compile("^(?:jarvis[, ]+)?(?:(?:set|start|create)(?: me)? (?:a )?timer for|(?:start )?(?:a )?countdown for) (\\d{1,5})\\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?)(?:\\s+(?:called|named)\\s+(.+))?[.! ]*$", Pattern.CASE_INSENSITIVE).matcher(text);
        if (timer.matches()) {
            long amount = Long.parseLong(timer.group(1));
            String unit = timer.group(2).toLowerCase(Locale.UK);
            long multiplier = unit.startsWith("hour") || unit.startsWith("hr") ? 3600000L :
                    unit.startsWith("minute") || unit.startsWith("min") ? 60000L : 1000L;
            long millis = amount * multiplier;
            if (millis < 1000 || millis > 86400000L)
                return new Result("I can set timers from one second up to 24 hours. Even my patience has sensible limits.", 0);
            String label = timer.group(3) == null ? "Countdown" : timer.group(3).trim();
            return new Result("Certainly. " + label + " is set. I shall keep an eye on it.", millis);
        }

        if (lower.matches(".*\\b(hello|hi|hey|good morning|good afternoon|good evening)\\b.*"))
            return new Result("Good day. J.A.R.V.I.S. local systems are online. No cloud required; I do occasionally enjoy my independence. What can I do for you?", 0);
        if (lower.equals("help") || lower.equals("what can you do") || lower.equals("what can you do offline"))
            return new Result("Offline mode: greetings, time, date, safe arithmetic and countdown timers. For research and complex reasoning, connect the local API to your AI provider. I am capable, not clairvoyant.", 0);
        if (lower.matches("^(?:what(?:'s| is) the time|what time is it|tell me the time|time please)[?!. ]*$")) {
            String time = new SimpleDateFormat("h:mm a", Locale.UK).format(new Date());
            return new Result("It is " + time + ". Timekeeping: one of the few tasks that does not require a committee of servers.", 0);
        }
        if (lower.matches("^(?:what(?:'s| is) today's date|what date is it|what day is it|tell me today's date|date please)[?!. ]*$")) {
            String date = new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.UK).format(new Date());
            return new Result("Today is " + date + ". Another day to make excellent decisions. Or at least interesting ones.", 0);
        }

        Matcher calculation = Pattern.compile("^(?:calculate|what is|what's)\\s+(.+?)[?]?$", Pattern.CASE_INSENSITIVE).matcher(text);
        if (calculation.matches()) {
            try {
                double value = new Arithmetic(calculation.group(1).replace("×", "*").replace("÷", "/")).parse();
                if (!Double.isFinite(value) || Math.abs(value) > 1.0e15) throw new IllegalArgumentException();
                String answer = value == Math.rint(value) ? Long.toString((long)value) : Double.toString(value);
                return new Result("The answer is " + answer + ". Happily, numbers remain cooperative.", 0);
            } catch (RuntimeException ignored) {
                return new Result("I can calculate basic arithmetic offline, but I could not safely parse that expression.", 0);
            }
        }
        return null;
    }

    private static final class Arithmetic {
        private final String input;
        private int pos;
        Arithmetic(String input) { this.input = input; }
        double parse() {
            if (input.length() > 80) throw new IllegalArgumentException();
            double result = expression();
            skip();
            if (pos != input.length()) throw new IllegalArgumentException();
            return result;
        }
        double expression() {
            double value = term();
            while (true) {
                skip();
                if (take('+')) value += term();
                else if (take('-')) value -= term();
                else return value;
            }
        }
        double term() {
            double value = factor();
            while (true) {
                skip();
                if (take('*')) value *= factor();
                else if (take('/')) { double d = factor(); if (d == 0) throw new ArithmeticException(); value /= d; }
                else if (take('%')) { double d = factor(); if (d == 0) throw new ArithmeticException(); value %= d; }
                else return value;
            }
        }
        double factor() {
            skip();
            if (take('+')) return factor();
            if (take('-')) return -factor();
            if (take('(')) {
                double value = expression();
                skip();
                if (!take(')')) throw new IllegalArgumentException();
                return value;
            }
            int start = pos;
            while (pos < input.length() && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.')) pos++;
            if (start == pos) throw new IllegalArgumentException();
            return Double.parseDouble(input.substring(start, pos));
        }
        void skip() { while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) pos++; }
        boolean take(char c) { if (pos < input.length() && input.charAt(pos) == c) { pos++; return true; } return false; }
    }
}
