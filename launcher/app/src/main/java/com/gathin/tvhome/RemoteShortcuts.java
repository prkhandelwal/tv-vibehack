package com.gathin.tvhome;

import android.content.Context;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.view.KeyEvent;
import android.widget.Toast;

/** Exact mappings observed on the Acer DAC51U remote; unrelated keys pass through. */
final class RemoteShortcuts {
    static final String HOME = "com.gathin.tvhome.REMOTE_HOME";
    static final String QUICK_SETTINGS = "com.gathin.tvhome.REMOTE_QUICK_SETTINGS";
    static final String MENU = "com.gathin.tvhome.REMOTE_MENU";
    static final String ALL_APPS = "com.gathin.tvhome.REMOTE_ALL_APPS";
    static final String SYSTEM_SETTINGS = "android.settings.SETTINGS";
    static final String PROFILE = "android.settings.USER_SETTINGS";
    static final String INPUTS = "com.gathin.tvhome.REMOTE_INPUTS";

    static String target(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_BUTTON_3: return "com.google.android.youtube.tv";
            case KeyEvent.KEYCODE_BUTTON_4: return "com.netflix.ninja";
            case KeyEvent.KEYCODE_BUTTON_8: return "com.amazon.amazonvideo.livingroom";
            case KeyEvent.KEYCODE_TV_INPUT: return INPUTS;
            case KeyEvent.KEYCODE_MENU: return MENU;
            // Acer's gear key uses NOTIFICATION (observed scan code 240).
            case KeyEvent.KEYCODE_NOTIFICATION: return QUICK_SETTINGS;
            case KeyEvent.KEYCODE_SETTINGS: return SYSTEM_SETTINGS;
            case KeyEvent.KEYCODE_HOME: return HOME;
            case KeyEvent.KEYCODE_ALL_APPS: return ALL_APPS;
            case KeyEvent.KEYCODE_PROFILE_SWITCH: return PROFILE;
            default: return null;
        }
    }

    static boolean handle(Context context, KeyEvent event) {
        String target = target(event.getKeyCode());
        if (target == null) return false;
        // Consume both halves of a recognized key, but launch once per physical press.
        if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0 || event.isCanceled()) return true;
        try {
            if (MENU.equals(target) || INPUTS.equals(target) || ALL_APPS.equals(target) || HOME.equals(target) || QUICK_SETTINGS.equals(target)) {
                if (context instanceof MainActivity) {
                    ((MainActivity) context).openRemotePanel(target);
                } else {
                    context.startActivity(new Intent(context, MainActivity.class).setAction(target)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
                }
            } else if (SYSTEM_SETTINGS.equals(target) || PROFILE.equals(target)) {
                Intent settings = new Intent(target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (settings.resolveActivity(context.getPackageManager()) == null) {
                    settings.setAction(PROFILE.equals(target) ? android.provider.Settings.ACTION_SYNC_SETTINGS : android.provider.Settings.ACTION_SETTINGS);
                }
                context.startActivity(settings);
            } else {
                Intent launch = context.getPackageManager().getLeanbackLaunchIntentForPackage(target);
                if (launch == null) launch = context.getPackageManager().getLaunchIntentForPackage(target);
                if (launch == null) {
                    Toast.makeText(context, "This shortcut app is not installed", Toast.LENGTH_SHORT).show();
                } else {
                    context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
                }
            }
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(context, "Could not open this remote shortcut", Toast.LENGTH_SHORT).show();
        }
        return true;
    }
}
