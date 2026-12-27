package com.gathin.tvhome;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/** Remote shortcuts and one-time boot startup; window contents are never read. */
public class TvAccessibilityService extends AccessibilityService {
    private void launchCustomHome() {
        startActivity(new android.content.Intent(this, MainActivity.class)
                .setAction(RemoteShortcuts.HOME)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP));
    }

    @Override protected void onServiceConnected() {
        // Launch Home once per Android boot as a startup fallback, without
        // pulling the user Home on later service rebinds.
        int boot = android.provider.Settings.Global.getInt(getContentResolver(),
                android.provider.Settings.Global.BOOT_COUNT, -1);
        android.content.SharedPreferences startup = getSharedPreferences("startup", MODE_PRIVATE);
        if (boot < 0 || startup.getInt("last_home_boot", -1) != boot) {
            try {
                launchCustomHome();
                if (boot >= 0) startup.edit().putInt("last_home_boot", boot).apply();
                android.util.Log.i("HomeStartup", "Custom Home launched for boot " + boot);
            } catch (android.content.ActivityNotFoundException | SecurityException e) {
                android.util.Log.w("HomeStartup", "Could not open custom Home on service connection", e);
            }
        }
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }
    @Override protected boolean onKeyEvent(KeyEvent event) {
        return RemoteShortcuts.handle(this, event);
    }
}
