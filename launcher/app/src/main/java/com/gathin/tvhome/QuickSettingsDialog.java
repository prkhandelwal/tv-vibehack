package com.gathin.tvhome;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

/** Small, on-demand panel. Native settings own all system changes and timer scheduling. */
final class QuickSettingsDialog extends Dialog {
    private final Activity activity;
    private final Runnable inputs;
    QuickSettingsDialog(Activity activity, Runnable inputs) {
        super(activity);
        this.activity = activity;
        this.inputs = inputs;
    }
    private int dp(float value) { return (int) (value * activity.getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String value, int size, int color) {
        TextView view = new TextView(activity);
        view.setText(value); view.setTextSize(size); view.setTextColor(color);
        view.setTypeface(activity.getResources().getFont(R.font.outfit));
        view.setFontVariationSettings("'wght' 500");
        return view;
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFA18212C); bg.setCornerRadius(dp(20)); bg.setStroke(dp(1), 0x28FFFFFF);
        panel.setBackground(bg);
        LinearLayout header = new LinearLayout(activity); header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = text("Quick settings", 20, Color.WHITE);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = text("\u00d7", 22, Color.WHITE); close.setGravity(Gravity.CENTER);
        close.setContentDescription("Close quick settings");
        close.setFocusable(true); close.setClickable(true); close.setBackgroundResource(R.drawable.quick_settings_tile_bg);
        close.setOnClickListener(v -> dismiss());
        header.addView(close, new LinearLayout.LayoutParams(dp(36), dp(36)));
        panel.addView(header);
        TextClock clock = new TextClock(activity);
        clock.setFormat12Hour("h:mm a  \u00b7  EEE, d MMM");
        clock.setFormat24Hour("HH:mm  \u00b7  EEE, d MMM");
        clock.setTextSize(12); clock.setTextColor(0xFFA7B4C3);
        clock.setPadding(0, dp(6), 0, dp(18));
        panel.addView(clock);
        ScrollView scroll = new ScrollView(activity); scroll.setFillViewport(false);
        LinearLayout rows = new LinearLayout(activity); rows.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(rows, new ScrollView.LayoutParams(-1, -2));
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        View wifi = tile("Wi-Fi", R.drawable.ic_wifi,
                () -> launch(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        View bluetooth = tile("Bluetooth", R.drawable.ic_quick_bluetooth,
                () -> launch(new Intent("com.android.tv.settings.CONNECTED_DEVICES"),
                        new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        View input = tile("Inputs", R.drawable.ic_input, () -> { dismiss(); inputs.run(); });
        View display = tile("Display", R.drawable.ic_quick_display,
                () -> launch(new Intent(Settings.ACTION_DISPLAY_SETTINGS)));
        View sound = tile("Sound", R.drawable.ic_quick_sound,
                () -> launch(new Intent("com.android.tv.action.VIEW_SOUND_SETTINGS"), new Intent(Settings.ACTION_SOUND_SETTINGS)));
        View timer = tile("Sleep timer", R.drawable.ic_quick_timer,
                () -> launch(new Intent("android.settings.SLICE_SETTINGS").setPackage("com.realtek.slices")
                        .putExtra("slice_uri", "content://com.realtek.menuslices/Sys_Sleep_Timer")));
        addRow(rows, wifi, bluetooth); addRow(rows, input, display); addRow(rows, sound, timer);
        View all = tile("All settings", R.drawable.ic_settings, () -> launch(new Intent(Settings.ACTION_SETTINGS)));
        LinearLayout.LayoutParams allLp = new LinearLayout.LayoutParams(-1, dp(64));
        allLp.topMargin = dp(8); rows.addView(all, allLp);
        TextView hint = text("Back to close", 11, 0xFF8999AC);
        hint.setPadding(0, dp(12), 0, 0); panel.addView(hint);
        setContentView(panel);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(.42f);
            window.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            window.setLayout(dp(300), activity.getResources().getDisplayMetrics().heightPixels - dp(32));
            android.view.WindowManager.LayoutParams params = window.getAttributes(); params.x = dp(16); window.setAttributes(params);
        }
        wifi.post(wifi::requestFocus);
    }
    private View tile(String label, int iconId, Runnable action) {
        LinearLayout tile = new LinearLayout(activity);
        tile.setId(View.generateViewId()); tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER); tile.setPadding(dp(8), dp(8), dp(8), dp(8));
        tile.setFocusable(true); tile.setClickable(true); tile.setContentDescription(label);
        tile.setBackgroundResource(R.drawable.quick_settings_tile_bg);
        ImageView icon = new ImageView(activity); icon.setImageResource(iconId);
        icon.setImageTintList(android.content.res.ColorStateList.valueOf(0xFFE4EDF6));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        tile.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView title = text(label, 14, 0xFFE4EDF6); title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(-1, -2); titleLp.topMargin = dp(5);
        tile.addView(title, titleLp);
        tile.setOnClickListener(v -> action.run());
        return tile;
    }
    private void addRow(LinearLayout rows, View left, View right) {
        LinearLayout row = new LinearLayout(activity);
        LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, dp(76), 1); a.setMargins(0, 0, dp(4), dp(8));
        LinearLayout.LayoutParams b = new LinearLayout.LayoutParams(0, dp(76), 1); b.setMargins(dp(4), 0, 0, dp(8));
        row.addView(left, a); row.addView(right, b); rows.addView(row);
    }
    private void launch(Intent... candidates) {
        for (Intent intent : candidates) {
            if (intent.resolveActivity(activity.getPackageManager()) == null) continue;
            try { activity.startActivity(intent); dismiss(); return; }
            catch (android.content.ActivityNotFoundException | SecurityException ignored) { }
        }
        Toast.makeText(activity, "This control is unavailable on this TV", Toast.LENGTH_SHORT).show();
    }
}
