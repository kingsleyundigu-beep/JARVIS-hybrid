package com.kingsley.jarvis;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.app.ActivityManager;
import android.os.StatFs;
import android.os.BatteryManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Build;
import android.media.MediaPlayer;
import android.os.CountDownTimer;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.provider.Settings;
import android.content.ClipData;
import android.content.ClipboardManager;
import org.json.JSONArray;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int MIC_PERMISSION = 41;
    private static final int WAKE_PERMISSION = 42;
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private TextView status, transcript;
    private EditText input;
    private String apiBase;
    private TextToSpeech tts;
    private SpeechRecognizer recognizer;
    private SharedPreferences prefs;
    private JarvisIntelligence intelligence;
    private boolean voiceEnabled = true;
    private CountDownTimer activeTimer;
    private long activeTimerReminderId = -1;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("jarvis", MODE_PRIVATE);
        intelligence = new JarvisIntelligence(this);
        apiBase = prefs.getString("api_base", "http://10.0.2.2:8000/api");
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) tts.setLanguage(Locale.UK);
        });
        buildInterface();
        append("J.A.R.V.I.S.", "Good evening. Local interface online. Shall we make something brilliant?");
        if (getIntent().getBooleanExtra("jarvis_wake_detected", false)) {
            startService(new Intent(this, WakeWordService.class).setAction(WakeWordService.ACTION_STOP));
            input.postDelayed(this::startListening, 500);
            getIntent().removeExtra("jarvis_wake_detected");
        }
    }

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density); }

    private GradientDrawable panelBackground(int strokeColor) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(7, 20, 39));
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), strokeColor);
        return bg;
    }

    private TextView label(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private LinearLayout panel(String heading) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackground(panelBackground(Color.rgb(30, 112, 157)));
        TextView title = label(heading, 10, Color.rgb(96, 211, 255));
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(.12f);
        box.addView(title);
        return box;
    }

    private void buildInterface() {
        getWindow().setStatusBarColor(Color.rgb(3, 8, 18));
        getWindow().setNavigationBarColor(Color.rgb(3, 8, 18));
        getWindow().getDecorView().setSystemUiVisibility(0);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(12), dp(12), dp(12), dp(12));
        page.setBackgroundColor(Color.rgb(3, 8, 18));

        ScrollView pageScroll = new ScrollView(this);
        pageScroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = label("◈  J.A.R.V.I.S.", 17, Color.rgb(112, 225, 255));
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setLetterSpacing(.16f);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView tagline = label("JUST A RATHER VERY\\nINTELLIGENT SYSTEM", 8, Color.rgb(115, 156, 185));
        tagline.setGravity(Gravity.RIGHT);
        header.addView(tagline);
        content.addView(header);

        TextView creator = label("CREATED BY KINGSLEY  •  PERSONAL AI SYSTEM", 8, Color.rgb(65, 140, 177));
        creator.setPadding(0, dp(3), 0, dp(10));
        content.addView(creator);

        LinearLayout topPanels = new LinearLayout(this);
        topPanels.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout clockPanel = panel("LOCAL TIME");
        TextView clock = label(new java.text.SimpleDateFormat("HH:mm", Locale.UK).format(new java.util.Date()), 27, Color.rgb(180, 237, 255));
        clock.setTypeface(Typeface.DEFAULT_BOLD);
        clockPanel.addView(clock);
        TextView date = label(new java.text.SimpleDateFormat("EEE, dd MMM yyyy", Locale.UK).format(new java.util.Date()), 9, Color.LTGRAY);
        clockPanel.addView(date);
        TextView location = label("LOCAL CORE  •  OFFLINE FIRST", 8, Color.rgb(91, 196, 228));
        location.setPadding(0, dp(6), 0, 0);
        clockPanel.addView(location);
        topPanels.addView(clockPanel, new LinearLayout.LayoutParams(0, dp(104), 1));

        LinearLayout stats = panel("SYSTEM STATUS");
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        ((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(memory);
        long totalMb = memory.totalMem / (1024 * 1024);
        long freeMb = memory.availMem / (1024 * 1024);
        int battery = 0;
        try {
            BatteryManager bm = (BatteryManager)getSystemService(BATTERY_SERVICE);
            battery = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        } catch (Exception ignored) {}
        StatFs fs = new StatFs(getFilesDir().getAbsolutePath());
        long freeGb = (fs.getAvailableBytes() / (1024L * 1024L * 1024L));
        stats.addView(label("RAM     " + (totalMb-freeMb) + " / " + totalMb + " MB", 9, Color.rgb(208, 227, 242)));
        stats.addView(label("STORAGE  " + freeGb + " GB free", 9, Color.rgb(208, 227, 242)));
        stats.addView(label("BATTERY  " + battery + "%", 9, Color.rgb(208, 227, 242)));
        topPanels.addView(stats, new LinearLayout.LayoutParams(0, dp(104), 1));
        LinearLayout.LayoutParams topMargin = new LinearLayout.LayoutParams(-1, -2);
        topMargin.bottomMargin = dp(8);
        content.addView(topPanels, topMargin);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER);
        hero.setBackground(panelBackground(Color.rgb(23, 91, 142)));
        OrbView orb = new OrbView(this);
        hero.addView(orb, new LinearLayout.LayoutParams(-1, dp(210)));
        TextView heroCaption = label("J.A.R.V.I.S. CORE  •  NEURAL INTERFACE", 9, Color.rgb(87, 204, 255));
        heroCaption.setGravity(Gravity.CENTER);
        heroCaption.setPadding(0, 0, 0, dp(9));
        hero.addView(heroCaption);
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(-1, -2);
        heroParams.bottomMargin = dp(9);
        content.addView(hero, heroParams);

        status = label("SYSTEMS STANDBY  •  LOCAL CORE READY", 10, Color.rgb(99, 221, 255));
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(5), 0, dp(9));
        content.addView(status);

        LinearLayout shortcuts = panel("QUICK ACCESS");
        String[][] apps = {{"YouTube","com.google.android.youtube"},{"Chrome","com.android.chrome"},
            {"WhatsApp","com.whatsapp"},{"Gmail","com.google.android.gm"},
            {"Camera","com.sec.android.app.camera"},{"Settings","com.android.settings"}};
        for (int i=0;i<apps.length;i+=2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int j=i;j<Math.min(i+2,apps.length);j++) {
                final String appName=apps[j][0], pkg=apps[j][1];
                Button shortcut=button("◉  "+appName);
                shortcut.setTextSize(11);
                row.addView(shortcut,new LinearLayout.LayoutParams(0,dp(40),1));
                shortcut.setOnClickListener(v -> launchApp(pkg, appName));
            }
            shortcuts.addView(row);
        }
        LinearLayout.LayoutParams shortcutParams = new LinearLayout.LayoutParams(-1,-2);
        shortcutParams.bottomMargin=dp(9);
        content.addView(shortcuts,shortcutParams);

        LinearLayout commandPanel = panel("TODAY'S SYSTEM CONTROLS");
        LinearLayout commandRow = new LinearLayout(this);
        commandRow.setOrientation(LinearLayout.HORIZONTAL);
        Button wake = button("WAKE WORD");
        Button phone = button("PHONE CONTROL");
        commandRow.addView(wake,new LinearLayout.LayoutParams(0,dp(44),1));
        commandRow.addView(phone,new LinearLayout.LayoutParams(0,dp(44),1));
        commandPanel.addView(commandRow);
        Button messages = button("WHATSAPP / GMAIL MESSAGE CENTRE");
        commandPanel.addView(messages,new LinearLayout.LayoutParams(-1,dp(42)));
        Button settings = button("BACKEND ADDRESS");
        commandPanel.addView(settings,new LinearLayout.LayoutParams(-1,dp(40)));
        Button providers = button("AI & VOICE PROVIDERS");
        commandPanel.addView(providers,new LinearLayout.LayoutParams(-1,dp(40)));
        Button memoryButton = button("LOCAL MEMORY & KNOWLEDGE");
        commandPanel.addView(memoryButton,new LinearLayout.LayoutParams(-1,dp(40)));
        LinearLayout.LayoutParams commandParams = new LinearLayout.LayoutParams(-1,-2);
        commandParams.bottomMargin=dp(9);
        content.addView(commandPanel,commandParams);

        LinearLayout voicePanel = new LinearLayout(this);
        voicePanel.setOrientation(LinearLayout.VERTICAL);
        voicePanel.setPadding(dp(12),dp(10),dp(12),dp(10));
        voicePanel.setGravity(Gravity.CENTER);
        voicePanel.setBackground(panelBackground(Color.rgb(24,145,195)));
        TextView voiceTitle = label("◉   HELLO, I'M J.A.R.V.I.S.",11,Color.rgb(130,231,255));
        voiceTitle.setTypeface(Typeface.DEFAULT_BOLD);
        voicePanel.addView(voiceTitle);
        TextView voiceHint = label("How can I help you today?",10,Color.LTGRAY);
        voicePanel.addView(voiceHint);
        Button mic = button("TAP TO SPEAK");
        voicePanel.addView(mic,new LinearLayout.LayoutParams(-1,dp(44)));
        LinearLayout.LayoutParams voiceParams = new LinearLayout.LayoutParams(-1,-2);
        voiceParams.bottomMargin=dp(8);
        content.addView(voicePanel,voiceParams);

        LinearLayout chatPanel = panel("LIVE CONVERSATION");
        ScrollView transcriptScroll = new ScrollView(this);
        transcript = label("",12,Color.rgb(220,236,248));
        transcript.setPadding(dp(4),dp(6),dp(4),dp(6));
        transcriptScroll.addView(transcript);
        chatPanel.addView(transcriptScroll,new LinearLayout.LayoutParams(-1,dp(95)));
        content.addView(chatPanel);

        pageScroll.addView(content);
        page.addView(pageScroll,new LinearLayout.LayoutParams(-1,0,1));

        input = new EditText(this);
        input.setSingleLine(true);
        input.setTextColor(Color.WHITE);
        input.setHint("Message J.A.R.V.I.S...");
        input.setHintTextColor(Color.rgb(105,137,162));
        input.setPadding(dp(12),0,dp(12),0);
        input.setBackground(panelBackground(Color.rgb(32,132,180)));
        LinearLayout.LayoutParams inputParams=new LinearLayout.LayoutParams(-1,dp(48));
        inputParams.topMargin=dp(8);
        page.addView(input,inputParams);
        Button send=button("SEND MESSAGE");
        page.addView(send,new LinearLayout.LayoutParams(-1,dp(42)));
        setContentView(page);

        send.setOnClickListener(v -> sendMessage(input.getText().toString()));
        mic.setOnClickListener(v -> startListening());
        settings.setOnClickListener(v -> showApiSettings());
        providers.setOnClickListener(v -> showProviderSettings());
        memoryButton.setOnClickListener(v -> showMemoryOverview());
        wake.setOnClickListener(v -> toggleWakeService());
        phone.setOnClickListener(v -> showPhoneControlHelp());
        messages.setOnClickListener(v -> showMessages());
    }

    private void launchApp(String packageName, String label) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch != null) startActivity(launch);
        else Toast.makeText(this, label + " is not installed or available.", Toast.LENGTH_SHORT).show();
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.rgb(125, 226, 255));
        b.setTextSize(10);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(panelBackground(Color.rgb(25, 107, 153)));
        b.setMinHeight(dp(38));
        b.setPadding(dp(6), 0, dp(6), 0);
        return b;
    }

    private void append(String who, String message) {
        transcript.append("\n" + who + "\n" + message + "\n");
    }

    private void sendMessage(String raw) {
        String message = raw.trim();
        if (message.isEmpty()) return;
        input.setText("");
        append("YOU", message);
        if (message.equalsIgnoreCase("cancel timer") || message.equalsIgnoreCase("stop timer")) {
            boolean hadActiveTimer = activeTimer != null || activeTimerReminderId > 0;
            if (activeTimer != null) {
                activeTimer.cancel();
                activeTimer = null;
            }
            if (activeTimerReminderId > 0) {
                ReminderScheduler.cancel(this, activeTimerReminderId);
                activeTimerReminderId = -1;
            }
            int cancelled = ReminderScheduler.cancelCountdowns(this);
            String reply = hadActiveTimer || cancelled > 0
                    ? "Countdown cancelled. No alarm will interrupt your plans."
                    : "There is no pending countdown to cancel.";
            append("J.A.R.V.I.S.", reply);
            status.setText("LOCAL CORE  •  TIMER CONTROL");
            if (voiceEnabled && tts != null) tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "jarvis-cancel-timer");
            return;
        }
        String phoneReply = PhoneActions.handle(this, message);
        if (phoneReply != null) {
            append("J.A.R.V.I.S.", phoneReply);
            status.setText("PHONE ACTION  •  USER CONTROLLED");
            if (tts != null) tts.speak(phoneReply, TextToSpeech.QUEUE_FLUSH, null, "jarvis-phone-action");
            return;
        }
        JarvisIntelligence.Result understood = intelligence.understand(message);
        if (understood != null) {
            if ("reminder_create".equals(understood.intent) && Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 43);
            }
            intelligenceResult(understood.reply, understood.intent);
            return;
        }
        LocalAssistant.Result local = LocalAssistant.respond(message);
        if (local != null) {
            if (local.timerMillis > 0) {
                if (Build.VERSION.SDK_INT >= 33 &&
                        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 43);
                }
                if (activeTimer != null) activeTimer.cancel();
                if (activeTimerReminderId > 0) ReminderScheduler.cancel(this, activeTimerReminderId);
                activeTimerReminderId = ReminderScheduler.create(this,
                        "Your countdown has finished.", System.currentTimeMillis() + local.timerMillis);
                final long persistentTimerId = activeTimerReminderId;
                activeTimer = new CountDownTimer(local.timerMillis, 1000) {
                    @Override public void onTick(long remaining) {
                        long seconds = (remaining + 999) / 1000;
                        long hours = seconds / 3600;
                        long minutes = (seconds % 3600) / 60;
                        long secs = seconds % 60;
                        status.setText(String.format(Locale.UK, "TIMER  •  %02d:%02d:%02d", hours, minutes, secs));
                    }
                    @Override public void onFinish() {
                        if (persistentTimerId > 0) ReminderScheduler.cancel(MainActivity.this, persistentTimerId);
                        activeTimerReminderId = -1;
                        String done = "Your countdown has finished. Right on cue; punctuality is one of my more charming qualities.";
                        append("J.A.R.V.I.S.", done);
                        status.setText("LOCAL CORE READY");
                        if (tts != null) tts.speak(done, TextToSpeech.QUEUE_FLUSH, null, "jarvis-timer");
                        activeTimer = null;
                    }
                }.start();
                status.setText("TIMER  •  RUNNING");
            } else {
                status.setText("LOCAL CORE  •  OFFLINE READY");
            }
            append("J.A.R.V.I.S.", local.reply);
            if (voiceEnabled && tts != null) tts.speak(local.reply, TextToSpeech.QUEUE_FLUSH, null, "jarvis-local");
            return;
        }
        if (!prefs.getBoolean("online_fallback", false)) {
            String offline = "I have not recognised that request yet. My independent core is available offline for memory, planning, calculations, timers and supported phone actions. You can teach me useful facts with 'Remember that...'. Optional online assistance is currently switched off.";
            intelligenceResult(offline, "unrecognised");
            return;
        }
        status.setText("ONLINE ASSIST  •  OPTIONAL");
        network.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(apiBase + "/chat");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(20000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");
                byte[] body = new JSONObject().put("message", message).toString().getBytes("UTF-8");
                try (OutputStream out = connection.getOutputStream()) { out.write(body); }
                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buffer = new byte[2048]; int count;
                while ((count = stream.read(buffer)) != -1) bytes.write(buffer, 0, count);
                if (code < 200 || code >= 300) throw new Exception("Backend returned HTTP " + code);
                JSONObject result = new JSONObject(bytes.toString("UTF-8"));
                String reply = result.optString("message", "I received an empty response.");
                runOnUiThread(() -> {
                    append("J.A.R.V.I.S.", reply);
                    status.setText("ONLINE  •  " + result.optString("status", "READY").toUpperCase(Locale.UK));
                    if (voiceEnabled) speakFishAudio(reply);
                });
            } catch (Exception error) {
                String offline = "The backend is unreachable. Local interface remains operational; please check the API address and ensure the computer is running. Even I cannot reach through a disconnected cable.";
                runOnUiThread(() -> {
                    append("J.A.R.V.I.S. / OFFLINE", offline);
                    status.setText("OFFLINE  •  CHECK API CONNECTION");
                    if (tts != null) tts.speak(offline, TextToSpeech.QUEUE_FLUSH, null, "jarvis-offline");
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }


    private void intelligenceResult(String reply, String intent) {
        append("J.A.R.V.I.S.", reply);
        status.setText("LOCAL INTELLIGENCE  •  " + intent.replace("_", " ").toUpperCase(Locale.UK));
        if (voiceEnabled && tts != null) tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "jarvis-local-intelligence");
    }

    private void showMemoryOverview() {
        JarvisMemory memory = new JarvisMemory(this);
        java.util.List<String> facts = memory.listFacts(30);
        memory.close();
        if (facts.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("LOCAL MEMORY")
                .setMessage("No saved facts yet. Try: Remember that my favourite colour is blue.\n\nMemories are stored in this app's private database on this phone; they are not uploaded to an AI provider.")
                .setPositiveButton("Understood", null).show();
            return;
        }
        StringBuilder body = new StringBuilder("Stored only on this phone:\n\n");
        for (String fact : facts) body.append("• ").append(fact).append("\n");
        new AlertDialog.Builder(this).setTitle("LOCAL MEMORY")
            .setMessage(body.toString())
            .setNeutralButton("Clear all", (d, w) -> new AlertDialog.Builder(this)
                .setTitle("Clear local memory?")
                .setMessage("This permanently deletes saved facts from this device. It does not clear message previews or other app data.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete memories", (confirm, which) -> {
                    JarvisMemory clear = new JarvisMemory(this);
                    clear.getWritableDatabase().delete("facts", null, null);
                    clear.close();
                    Toast.makeText(this, "Local memories cleared.", Toast.LENGTH_SHORT).show();
                }).show())
            .setPositiveButton("Close", null).show();
    }

    private void speakFishAudio(String text) {
        network.execute(() -> {
            HttpURLConnection connection = null;
            File audioFile = new File(getCacheDir(), "jarvis-reply.mp3");
            try {
                URL url = new URL(apiBase + "/voice/speech");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(45000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");
                byte[] body = new JSONObject().put("text", text).toString().getBytes("UTF-8");
                try (OutputStream out = connection.getOutputStream()) { out.write(body); }
                if (connection.getResponseCode() != 200) throw new Exception("Fish Audio unavailable");
                try (InputStream in = connection.getInputStream(); FileOutputStream out = new FileOutputStream(audioFile)) {
                    byte[] buffer = new byte[4096]; int count;
                    while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                }
                runOnUiThread(() -> {
                    MediaPlayer player = new MediaPlayer();
                    try {
                        player.setDataSource(audioFile.getAbsolutePath());
                        player.setOnPreparedListener(mp -> mp.start());
                        player.setOnCompletionListener(mp -> {
                            mp.release();
                            audioFile.delete();
                        });
                        player.setOnErrorListener((mp, what, extra) -> {
                            mp.release();
                            audioFile.delete();
                            if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-fallback");
                            return true;
                        });
                        player.prepareAsync();
                    } catch (Exception playbackError) {
                        player.release();
                        audioFile.delete();
                        if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-fallback");
                    }
                });
            } catch (Exception unavailable) {
                audioFile.delete();
                runOnUiThread(() -> {
                    if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-system-voice");
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }


    private void toggleWakeService() {
        if (prefs.getBoolean("wake_enabled", false)) {
            startService(new Intent(this, WakeWordService.class).setAction(WakeWordService.ACTION_STOP));
            prefs.edit().putBoolean("wake_enabled", false).apply();
            status.setText("WAKE WORD  •  OFF");
            Toast.makeText(this, "Wake-word listener stopped.", Toast.LENGTH_SHORT).show();
            return;
        }
        String key = prefs.getString("picovoice_access_key", "");
        if (key.trim().isEmpty()) {
            EditText field = new EditText(this);
            field.setSingleLine(true);
            field.setHint("Picovoice AccessKey");
            new AlertDialog.Builder(this)
                .setTitle("Configure voice awakener")
                .setMessage("Create a private Picovoice AccessKey and download a custom English wake-word .ppn model for “Hey J.A.R.V.I.S.” from the Picovoice Console. Your key stays on this phone; do not send it in chat. You will select the model file next.")
                .setView(field)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save and continue", (dialog, which) -> {
                    String value = field.getText().toString().trim();
                    if (value.isEmpty()) {
                        Toast.makeText(this, "An AccessKey is required.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    prefs.edit().putString("picovoice_access_key", value).apply();
                    selectWakeModel();
                }).show();
        } else if (prefs.getString("wake_model_path", "").isEmpty()) {
            selectWakeModel();
        } else {
            requestWakePermissions();
        }
    }

    private void selectWakeModel() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.setType("*/*");
        startActivityForResult(picker, 43);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 43 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try {
                File destination = new File(getFilesDir(), "jarvis_android.ppn");
                try (InputStream in = getContentResolver().openInputStream(data.getData());
                     FileOutputStream out = new FileOutputStream(destination)) {
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                }
                prefs.edit().putString("wake_model_path", destination.getAbsolutePath()).apply();
                Toast.makeText(this, "Custom wake-word model saved privately.", Toast.LENGTH_SHORT).show();
                requestWakePermissions();
            } catch (Exception error) {
                Toast.makeText(this, "Could not import that model file.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void requestWakePermissions() {
        java.util.ArrayList<String> needed = new java.util.ArrayList<>();
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            needed.add(Manifest.permission.RECORD_AUDIO);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        if (!needed.isEmpty()) {
            requestPermissions(needed.toArray(new String[0]), WAKE_PERMISSION);
            return;
        }
        startWakeServiceNow();
    }

    private void startWakeServiceNow() {
        Intent service = new Intent(this, WakeWordService.class).setAction(WakeWordService.ACTION_START);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
        else startService(service);
        prefs.edit().putBoolean("wake_enabled", true).apply();
        status.setText("WAKE WORD  •  STARTING");
    }

    private boolean isNotificationAccessEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return enabled != null && enabled.contains(getPackageName());
    }

    private void showMessages() {
        if (!isNotificationAccessEnabled()) {
            new AlertDialog.Builder(this)
                .setTitle("Enable message access")
                .setMessage("To read incoming WhatsApp and Gmail notification previews, enable J.A.R.V.I.S. under Android Notification access. Android will show a warning because this permission can expose notification content. Only enable it if you trust this app. J.A.R.V.I.S. stores up to 25 recent previews locally on this phone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Open settings", (d, w) -> {
                    try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
                    catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                }).show();
            return;
        }
        try {
            JSONArray messages = new JSONArray(getSharedPreferences("jarvis_messages", MODE_PRIVATE)
                    .getString("recent_messages", "[]"));
            if (messages.length() == 0) {
                new AlertDialog.Builder(this).setTitle("Message centre")
                    .setMessage("No WhatsApp or Gmail notification previews have been received yet. New notifications will appear here while notification access is enabled.")
                    .setPositiveButton("Understood", null).show();
                return;
            }
            String[] labels = new String[messages.length()];
            for (int i = 0; i < messages.length(); i++) {
                JSONObject item = messages.getJSONObject(i);
                String body = item.optString("text", "").replace("\\n", " ");
                if (body.length() > 72) body = body.substring(0, 69) + "...";
                labels[i] = item.optString("source", "Message") + " • "
                    + item.optString("sender", "Unknown") + "\\n" + body;
            }
            new AlertDialog.Builder(this).setTitle("Recent messages")
                .setItems(labels, (dialog, which) -> showMessageDetail(messages.optJSONObject(which)))
                .setNeutralButton("Clear history", (dialog, which) ->
                    getSharedPreferences("jarvis_messages", MODE_PRIVATE).edit().remove("recent_messages").apply())
                .setNegativeButton("Close", null).show();
        } catch (Exception error) {
            Toast.makeText(this, "Could not read the local message list.", Toast.LENGTH_LONG).show();
        }
    }

    private void showMessageDetail(JSONObject item) {
        if (item == null) return;
        String source = item.optString("source", "Message");
        String sender = item.optString("sender", "Unknown sender");
        String body = item.optString("text", "");
        String pkg = item.optString("package", "");
        new AlertDialog.Builder(this)
            .setTitle(source + " • " + sender)
            .setMessage(body)
            .setPositiveButton("Read aloud", (d, w) -> {
                if (tts != null && !body.isEmpty())
                    tts.speak(source + " message from " + sender + ". " + body,
                        TextToSpeech.QUEUE_FLUSH, null, "jarvis-message-read");
            })
            .setNeutralButton("Draft reply", (d, w) -> showReplyDraft(source, pkg, sender, body))
            .setNegativeButton("Open app", (d, w) -> openMessageApp(pkg))
            .show();
    }

    private void showReplyDraft(String source, String pkg, String sender, String original) {
        String suggestion = original.contains("?")
            ? "Thanks for your message. I'll check this and get back to you shortly."
            : "Thanks for the update. I'll get back to you if I need anything further.";
        EditText draft = new EditText(this);
        draft.setText(suggestion);
        draft.setMinLines(3);
        draft.setTextColor(Color.WHITE);
        draft.setHintTextColor(Color.LTGRAY);
        new AlertDialog.Builder(this)
            .setTitle("Review " + source + " reply")
            .setMessage("Draft for " + sender + ". Edit it, then copy it into the conversation. J.A.R.V.I.S. will not send it.")
            .setView(draft)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Copy draft", (d, w) -> {
                String text = draft.getText().toString().trim();
                if (text.isEmpty()) return;
                ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("J.A.R.V.I.S. reply draft", text));
                Toast.makeText(this, "Draft copied. Open the conversation and review it before sending.", Toast.LENGTH_LONG).show();
                openMessageApp(pkg);
            }).show();
    }

    private void openMessageApp(String pkg) {
        if (pkg == null || pkg.isEmpty()) return;
        Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch != null) startActivity(launch);
        else Toast.makeText(this, "The original messaging app is unavailable.", Toast.LENGTH_SHORT).show();
    }

    private void showPhoneControlHelp() {
        new AlertDialog.Builder(this)
            .setTitle("J.A.R.V.I.S. phone controls")
            .setMessage("Try these commands:\\n\\n• Open WhatsApp / Chrome / YouTube / Maps / Gmail / Camera / Settings / Phone\\n• Volume up / volume down / mute / unmute\\n• Brightness up / brightness down (this app)\\n• Open Wi-Fi settings / open Bluetooth settings\\n• Play music / pause music\\n• Call +254… (opens dialler; you place the call)\\n• Text +254… saying Hello (opens a draft; you press Send)\\n\\nAndroid keeps sensitive actions under your control. Wi-Fi and Bluetooth changes are made in system settings.")
            .setPositiveButton("Understood", null)
            .show();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra("jarvis_wake_detected", false)) {
            startService(new Intent(this, WakeWordService.class).setAction(WakeWordService.ACTION_STOP));
            prefs.edit().putBoolean("wake_enabled", false).apply();
            status.setText("WAKE PHRASE DETECTED  •  LISTENING");
            input.postDelayed(this::startListening, 350);
            intent.removeExtra("jarvis_wake_detected");
        }
    }

    private void showApiSettings() {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setText(apiBase);
        new AlertDialog.Builder(this)
            .setTitle("Backend address")
            .setMessage("Use the Android emulator address or a trusted HTTPS endpoint. Plain HTTP phone-to-PC LAN pairing is disabled until encrypted pairing is implemented.")
            .setView(field)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", (dialog, which) -> {
                String value = field.getText().toString().trim().replaceAll("/+$", "");
                boolean safeLocalHttp = value.startsWith("http://10.0.2.2:")
                    || value.startsWith("http://127.0.0.1:")
                    || value.startsWith("http://localhost:");
                boolean secureHttps = value.startsWith("https://");
                if (safeLocalHttp || secureHttps) {
                    apiBase = value;
                    prefs.edit().putString("api_base", apiBase).apply();
                    Toast.makeText(this, "Backend address saved", Toast.LENGTH_SHORT).show();
                } else Toast.makeText(this, "Use the emulator's local address or a trusted HTTPS endpoint. Plain HTTP LAN access is disabled.", Toast.LENGTH_LONG).show();
            }).show();
    }

    private void showProviderSettings() {
        TextView details = label(
            "OPENAI AI  •  CHECKING...\\nFISH AUDIO VOICE  •  CHECKING...\\n\\n" +
            "VOICE REFERENCE ID\\n29c31f6e158c4c8f84c14f9f3d8ba008\\n\\n" +
            "Local intelligence always runs first. Online fallback is optional and starts OFF. Provider keys belong on your Windows backend, not inside this APK.\\n\\n" +
            "On your PC, open the JARVIS-hybrid project folder and create or edit the private .env file in the project root. Add these entries:\\n\\n" +
            "OPENAI_API_KEY=your_openai_key\\nFISH_API_KEY=your_fish_audio_key\\nFISH_AUDIO_REFERENCE_ID=29c31f6e158c4c8f84c14f9f3d8ba008\\n\\n" +
            "Save .env and restart the backend. Never share these keys or commit .env to GitHub.",
            12, Color.rgb(205, 229, 245)
        );
        details.setPadding(dp(12), dp(10), dp(12), dp(10));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(details);
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("AI & VOICE PROVIDERS")
            .setView(scroll)
            .setPositiveButton("CHECK AGAIN", (d, w) -> refreshProviderStatus(details))
            .setNeutralButton(prefs.getBoolean("online_fallback", false) ? "ONLINE FALLBACK: ON" : "ONLINE FALLBACK: OFF", (d, w) -> {
                boolean enabled = !prefs.getBoolean("online_fallback", false);
                prefs.edit().putBoolean("online_fallback", enabled).apply();
                Toast.makeText(this, enabled ? "Optional online fallback enabled. Local intelligence remains first." : "Online fallback disabled. J.A.R.V.I.S. will answer locally.", Toast.LENGTH_LONG).show();
            })
            .setNegativeButton("CLOSE", null)
            .create();
        dialog.show();
        refreshProviderStatus(details);
    }

    private void refreshProviderStatus(TextView target) {
        network.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(apiBase + "/health").openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(7000);
                if (connection.getResponseCode() != 200) throw new Exception("Backend health check failed");
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                try (InputStream in = connection.getInputStream()) {
                    byte[] buffer = new byte[1024]; int count;
                    while ((count = in.read(buffer)) != -1) bytes.write(buffer, 0, count);
                }
                JSONObject root = new JSONObject(bytes.toString("UTF-8"));
                JSONObject providers = root.optJSONObject("providers");
                JSONObject openai = providers == null ? null : providers.optJSONObject("openai");
                JSONObject fish = providers == null ? null : providers.optJSONObject("fish_audio");
                String ai = openai != null && openai.optBoolean("configured")
                    ? "OPENAI AI  •  CONFIGURED" : "OPENAI AI  •  KEY NOT CONFIGURED";
                String voice = fish != null && fish.optBoolean("configured")
                    ? "FISH AUDIO  •  CONFIGURED" : "FISH AUDIO  •  KEY NOT CONFIGURED";
                runOnUiThread(() -> {
                    String tail = "VOICE REFERENCE ID\\n29c31f6e158c4c8f84c14f9f3d8ba008\\n\\n" +
                        "Your private provider keys belong on your Windows backend, not inside this APK.\\n\\n" +
                        "On your PC, open the JARVIS-hybrid project folder and create or edit the private .env file in the project root. Add these entries:\\n\\n" +
                        "OPENAI_API_KEY=your_openai_key\\nFISH_API_KEY=your_fish_audio_key\\nFISH_AUDIO_REFERENCE_ID=29c31f6e158c4c8f84c14f9f3d8ba008\\n\\n" +
                        "Save .env and restart the backend. Never share these keys or commit .env to GitHub.";
                    target.setText(ai + "\\n" + voice + "\\n\\n" + tail);
                });
            } catch (Exception error) {
                runOnUiThread(() -> target.setText(
                    "BACKEND UNREACHABLE • STATUS UNKNOWN\\n\\n" +
                    "Check the backend address and make sure the Windows backend is running.\\n\\n" +
                    "Provider keys must be entered in the private .env file on your PC, not in this app."
                ));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition is unavailable on this device.", Toast.LENGTH_LONG).show();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC_PERMISSION);
            return;
        }
        if (recognizer != null) recognizer.destroy();
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new android.speech.RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) { status.setText("LISTENING..."); }
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() { status.setText("THINKING..."); }
            @Override public void onError(int error) { status.setText("VOICE INPUT UNAVAILABLE"); }
            @Override public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) sendMessage(matches.get(0));
            }
            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.UK.toLanguageTag());
        intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        recognizer.startListening(intent);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == MIC_PERMISSION && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) startListening();
        if (requestCode == WAKE_PERMISSION) {
            boolean audioGranted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
            boolean notificationGranted = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            if (audioGranted && notificationGranted) startWakeServiceNow();
            else Toast.makeText(this, "Microphone and notification permissions are required for visible wake-word listening.", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        if (activeTimer != null) activeTimer.cancel();
        if (tts != null) { tts.stop(); tts.shutdown(); }
        if (intelligence != null) intelligence.close();
        network.shutdownNow();
        super.onDestroy();
    }

    private class OrbView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long started = System.currentTimeMillis();
        OrbView(Activity context) { super(context); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx=getWidth()/2f, cy=getHeight()/2f;
            float pulse=(float)(Math.sin((System.currentTimeMillis()-started)/620.0)*.5+.5);
            float scale=Math.min(getWidth()/dp(300f),getHeight()/dp(210f));
            canvas.save();
            canvas.translate(cx,cy);
            canvas.scale(scale,scale);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.4f);
            paint.setColor(Color.argb(75,35,170,255));
            canvas.drawCircle(0,0,91+pulse*5,paint);
            paint.setStrokeWidth(2f);
            paint.setColor(Color.argb(170,30,186,255));
            canvas.drawCircle(0,0,79,paint);
            paint.setColor(Color.argb(125,35,130,220));
            canvas.drawCircle(0,0,67,paint);
            canvas.save();
            canvas.rotate((System.currentTimeMillis()-started)/55f);
            paint.setColor(Color.rgb(74,214,255));
            paint.setStrokeWidth(3);
            canvas.drawArc(new RectF(-88,-88,88,88),205,72,false,paint);
            paint.setColor(Color.rgb(255,72,86));
            canvas.drawArc(new RectF(-88,-88,88,88),25,42,false,paint);
            canvas.restore();

            // Original J.A.R.V.I.S. synthetic visor: not a copy of a film character.
            paint.setStyle(Paint.Style.FILL);
            paint.setShadowLayer(20,0,0,Color.rgb(0,130,255));
            paint.setColor(Color.rgb(9,37,66));
            Path helmet=new Path();
            helmet.moveTo(0,-67); helmet.lineTo(43,-49); helmet.lineTo(54,-8);
            helmet.lineTo(42,45); helmet.lineTo(0,66); helmet.lineTo(-42,45);
            helmet.lineTo(-54,-8); helmet.lineTo(-43,-49); helmet.close();
            canvas.drawPath(helmet,paint);
            paint.clearShadowLayer();
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(Color.rgb(76,190,235));
            canvas.drawPath(helmet,paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.rgb(18,67,105));
            Path forehead=new Path();
            forehead.moveTo(0,-57); forehead.lineTo(31,-42); forehead.lineTo(23,-17);
            forehead.lineTo(0,-9); forehead.lineTo(-23,-17); forehead.lineTo(-31,-42);
            forehead.close();
            canvas.drawPath(forehead,paint);

            paint.setColor(Color.rgb(4,18,37));
            Path mask=new Path();
            mask.moveTo(-39,-10); mask.lineTo(-14,-5); mask.lineTo(-5,8);
            mask.lineTo(5,8); mask.lineTo(14,-5); mask.lineTo(39,-10);
            mask.lineTo(29,31); mask.lineTo(0,52); mask.lineTo(-29,31);
            mask.close();
            canvas.drawPath(mask,paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setShadowLayer(10,0,0,Color.rgb(0,180,255));
            paint.setColor(Color.rgb(73,224,255));
            Path eyes=new Path();
            eyes.moveTo(-34,-14); eyes.lineTo(-13,-8); eyes.lineTo(-5,-1);
            eyes.moveTo(34,-14); eyes.lineTo(13,-8); eyes.lineTo(5,-1);
            canvas.drawPath(eyes,paint);
            paint.clearShadowLayer();
            paint.setStrokeWidth(1.5f);
            paint.setColor(Color.rgb(47,134,190));
            canvas.drawLine(-17,25,17,25,paint);
            canvas.drawLine(-10,34,10,34,paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(180,68,205,255));
            canvas.drawCircle(0,0,3+pulse*2,paint);
            canvas.restore();
            postInvalidateDelayed(40);
        }
    }
}
