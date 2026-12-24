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
    private boolean voiceEnabled = true;
    private CountDownTimer activeTimer;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("jarvis", MODE_PRIVATE);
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

    private void buildInterface() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(20), dp(20), dp(16));
        root.setBackgroundColor(Color.rgb(4, 9, 22));

        TextView brand = new TextView(this);
        brand.setText("J.A.R.V.I.S.   //   CREATED BY KINGSLEY");
        brand.setTextColor(Color.rgb(99, 218, 255));
        brand.setTextSize(13);
        brand.setLetterSpacing(.12f);
        root.addView(brand);

        OrbView orb = new OrbView(this);
        LinearLayout.LayoutParams orbParams = new LinearLayout.LayoutParams(-1, dp(230));
        orbParams.topMargin = dp(10);
        root.addView(orb, orbParams);

        status = new TextView(this);
        status.setText("SYSTEMS STANDBY  •  LOCAL CORE READY");
        status.setTextColor(Color.rgb(94, 210, 246));
        status.setGravity(Gravity.CENTER);
        status.setTextSize(11);
        root.addView(status);

        ScrollView scroll = new ScrollView(this);
        transcript = new TextView(this);
        transcript.setTextColor(Color.rgb(221, 235, 248));
        transcript.setTextSize(15);
        transcript.setPadding(dp(4), dp(14), dp(4), dp(14));
        scroll.addView(transcript);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Ask me anything...");
        input.setHintTextColor(Color.rgb(108, 133, 157));
        input.setTextColor(Color.WHITE);
        input.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(35, 164, 220)));
        root.addView(input, new LinearLayout.LayoutParams(-1, dp(52)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button mic = button("MIC");
        Button send = button("SEND");
        Button settings = button("API");
        actions.addView(mic, new LinearLayout.LayoutParams(0, dp(48), 1));
        actions.addView(send, new LinearLayout.LayoutParams(0, dp(48), 1));
        actions.addView(settings, new LinearLayout.LayoutParams(0, dp(48), 1));
        root.addView(actions);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        Button wake = button("WAKE WORD");
        Button phone = button("PHONE CONTROL");
        controls.addView(wake, new LinearLayout.LayoutParams(0, dp(46), 1));
        controls.addView(phone, new LinearLayout.LayoutParams(0, dp(46), 1));
        root.addView(controls);
        Button messages = button("WHATSAPP / GMAIL MESSAGES");
        root.addView(messages, new LinearLayout.LayoutParams(-1, dp(46)));
        setContentView(root);

        send.setOnClickListener(v -> sendMessage(input.getText().toString()));
        mic.setOnClickListener(v -> startListening());
        settings.setOnClickListener(v -> showApiSettings());
        wake.setOnClickListener(v -> toggleWakeService());
        phone.setOnClickListener(v -> showPhoneControlHelp());
        messages.setOnClickListener(v -> showMessages());
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.rgb(111, 225, 255));
        b.setTextSize(12);
        b.setAllCaps(false);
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
        String phoneReply = PhoneActions.handle(this, message);
        if (phoneReply != null) {
            append("J.A.R.V.I.S.", phoneReply);
            status.setText("PHONE ACTION  •  USER CONTROLLED");
            if (tts != null) tts.speak(phoneReply, TextToSpeech.QUEUE_FLUSH, null, "jarvis-phone-action");
            return;
        }
        LocalAssistant.Result local = LocalAssistant.respond(message);
        if (local != null) {
            if (local.timerMillis > 0) {
                if (activeTimer != null) activeTimer.cancel();
                activeTimer = new CountDownTimer(local.timerMillis, 1000) {
                    @Override public void onTick(long remaining) {
                        long seconds = (remaining + 999) / 1000;
                        long hours = seconds / 3600;
                        long minutes = (seconds % 3600) / 60;
                        long secs = seconds % 60;
                        status.setText(String.format(Locale.UK, "TIMER  •  %02d:%02d:%02d", hours, minutes, secs));
                    }
                    @Override public void onFinish() {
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
        status.setText("PROCESSING REQUEST...");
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
        network.shutdownNow();
        super.onDestroy();
    }

    private class OrbView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private long started = System.currentTimeMillis();
        OrbView(Activity context) { super(context); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth()/2f, cy = getHeight()/2f;
            float pulse = (float)(Math.sin((System.currentTimeMillis()-started)/650.0)*.5+.5);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.3f));
            paint.setColor(Color.argb(90, 34, 170, 255));
            canvas.drawCircle(cx, cy, dp(75)+pulse*dp(5), paint);
            canvas.save();
            canvas.rotate((System.currentTimeMillis()-started)/45f, cx, cy);
            RectF ring = new RectF(cx-dp(94), cy-dp(35), cx+dp(94), cy+dp(35));
            paint.setColor(Color.argb(170, 36, 190, 255));
            paint.setStrokeWidth(dp(2));
            canvas.drawOval(ring, paint);
            canvas.restore();
            paint.setStyle(Paint.Style.FILL);
            paint.setShadowLayer(dp(24), 0, 0, Color.rgb(0, 130, 255));
            paint.setColor(Color.rgb(15, 100, 180));
            canvas.drawCircle(cx, cy, dp(48)+pulse*dp(3), paint);
            paint.clearShadowLayer();
            paint.setColor(Color.rgb(5, 23, 52));
            canvas.drawCircle(cx, cy, dp(38), paint);
            paint.setColor(Color.rgb(70, 206, 255));
            canvas.drawCircle(cx, cy, dp(13)+pulse*dp(4), paint);
            paint.setColor(Color.argb(190, 150, 235, 255));
            canvas.drawCircle(cx-dp(11), cy-dp(15), dp(5), paint);
            postInvalidateDelayed(40);
        }
    }
}
