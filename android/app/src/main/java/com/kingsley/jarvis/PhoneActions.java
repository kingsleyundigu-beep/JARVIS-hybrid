package com.kingsley.jarvis;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioManager;
import android.provider.Settings;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.WindowManager;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Explicit, allow-listed phone actions. No arbitrary command execution. */
final class PhoneActions {
    private PhoneActions() {}

    static String handle(Activity activity, String raw) {
        String text = raw == null ? "" : raw.trim();
        String lower = text.toLowerCase(Locale.UK);

        if (lower.matches("^(volume up|turn volume up|increase volume)$")) {
            audio(activity, AudioManager.ADJUST_RAISE);
            return "Volume increased. A little louder, as requested.";
        }
        if (lower.matches("^(volume down|turn volume down|decrease volume)$")) {
            audio(activity, AudioManager.ADJUST_LOWER);
            return "Volume decreased. Much more civilised.";
        }
        if (lower.matches("^(mute|mute volume)$")) {
            audio(activity, AudioManager.ADJUST_MUTE);
            return "Media volume muted.";
        }
        if (lower.matches("^(unmute|unmute volume)$")) {
            audio(activity, AudioManager.ADJUST_UNMUTE);
            return "Media volume restored.";
        }
        if (lower.matches("^(brightness up|increase brightness)$")) {
            setBrightness(activity, 0.85f);
            return "Screen brightness increased for this app.";
        }
        if (lower.matches("^(brightness down|decrease brightness)$")) {
            setBrightness(activity, 0.25f);
            return "Screen brightness reduced for this app.";
        }
        if (lower.matches("^(open|show) (wi-?fi|wireless settings)$")) {
            activity.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
            return "Opening Wi-Fi settings. Android keeps the actual switch under your control.";
        }
        if (lower.matches("^(open|show) bluetooth settings$")) {
            activity.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
            return "Opening Bluetooth settings. Please confirm any system change there.";
        }
        if (lower.matches("^(play|pause|toggle) music$")) {
            AudioManager manager = (AudioManager) activity.getSystemService(Activity.AUDIO_SERVICE);
            manager.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
            manager.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
            return "Sent the media play/pause command to the active player.";
        }

        Matcher app = Pattern.compile("^(?:open|launch) (whatsapp|chrome|youtube|settings|camera|maps|gmail|phone)$").matcher(lower);
        if (app.matches()) {
            String pkg;
            switch (app.group(1)) {
                case "whatsapp": pkg = "com.whatsapp"; break;
                case "chrome": pkg = "com.android.chrome"; break;
                case "youtube": pkg = "com.google.android.youtube"; break;
                case "settings": pkg = "com.android.settings"; break;
                case "camera": pkg = "com.android.camera2"; break;
                case "maps": pkg = "com.google.android.apps.maps"; break;
                case "gmail": pkg = "com.google.android.gm"; break;
                default: pkg = "com.google.android.dialer"; break;
            }
            Intent launch = activity.getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch == null) return "That app is not installed or Android does not expose a launch shortcut.";
            activity.startActivity(launch);
            return "Opening " + app.group(1) + ".";
        }

        Matcher call = Pattern.compile("^(?:call|dial) ([+0-9][0-9 +()-]{5,19})$").matcher(text);
        if (call.matches()) {
            String number = call.group(1).replaceAll("[^+0-9]", "");
            activity.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))));
            return "Opening the dialler with that number. You decide whether to place the call.";
        }

        Matcher sms = Pattern.compile("^(?:text|message) ([+0-9][0-9 +()-]{5,19}) (?:saying|that) (.+)$", Pattern.CASE_INSENSITIVE).matcher(text);
        if (sms.matches()) {
            String number = sms.group(1).replaceAll("[^+0-9]", "");
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number)));
            intent.putExtra("sms_body", sms.group(2));
            activity.startActivity(intent);
            return "Opening your messaging app with the draft. Review it and press Send yourself.";
        }
        return null;
    }

    private static void audio(Activity activity, int direction) {
        AudioManager manager = (AudioManager) activity.getSystemService(Activity.AUDIO_SERVICE);
        manager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
    }

    private static void setBrightness(Activity activity, float value) {
        WindowManager.LayoutParams params = activity.getWindow().getAttributes();
        params.screenBrightness = value;
        activity.getWindow().setAttributes(params);
    }
}
