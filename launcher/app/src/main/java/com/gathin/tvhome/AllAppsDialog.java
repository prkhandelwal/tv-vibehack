package com.gathin.tvhome;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A separate modal window keeps app-drawer navigation isolated from the desktop. */
final class AllAppsDialog extends Dialog {
    private final Activity activity;
    AllAppsDialog(Activity activity) {
        super(activity);
        this.activity = activity;
    }
    private int dp(float value) { return (int) (value * activity.getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String value, int size) {
        TextView text = new TextView(activity);
        text.setText(value); text.setTextSize(size); text.setTextColor(Color.WHITE);
        text.setTypeface(activity.getResources().getFont(R.font.outfit));
        text.setFontVariationSettings("'wght' 500");
        return text;
    }
    private void focusStyle(View view) {
        view.setFocusable(true); view.setClickable(true);
        view.setBackgroundResource(R.drawable.app_drawer_tile_bg);
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24), dp(18), dp(24), dp(18));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF51A202B); bg.setCornerRadius(dp(20)); bg.setStroke(dp(1), 0x33FFFFFF);
        panel.setBackground(bg);
        LinearLayout header = new LinearLayout(activity); header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = text("All apps", 24);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = text("\u00d7", 24); close.setGravity(Gravity.CENTER);
        close.setContentDescription("Close all apps"); focusStyle(close);
        close.setOnClickListener(v -> dismiss());
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(42)));
        panel.addView(header);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true); scroll.setClipToPadding(false);
        scroll.setPadding(0, dp(16), 0, 0);
        LinearLayout rows = new LinearLayout(activity); rows.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(rows, new ScrollView.LayoutParams(-1, -2));
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        Intent probe = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> results = new ArrayList<>(activity.getPackageManager().queryIntentActivities(probe, 0));
        results.sort((a, b) -> a.loadLabel(activity.getPackageManager()).toString()
                .compareToIgnoreCase(b.loadLabel(activity.getPackageManager()).toString()));
        Set<String> added = new HashSet<>();
        int count = 0;
        LinearLayout row = null;
        View first = null;
        for (ResolveInfo result : results) {
            if (result.activityInfo == null || result.activityInfo.packageName.equals(activity.getPackageName())
                    || !added.add(result.activityInfo.packageName)) continue;
            if (count % 5 == 0) {
                row = new LinearLayout(activity); row.setOrientation(LinearLayout.HORIZONTAL);
                rows.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            LinearLayout tile = new LinearLayout(activity);
            tile.setId(View.generateViewId());
            tile.setOrientation(LinearLayout.VERTICAL); tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(6), dp(10), dp(6), dp(8));
            focusStyle(tile);
            String label = result.loadLabel(activity.getPackageManager()).toString();
            tile.setContentDescription(label);
            ImageView icon = new ImageView(activity);
            icon.setImageDrawable(result.loadIcon(activity.getPackageManager()));
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            tile.addView(icon, new LinearLayout.LayoutParams(dp(44), dp(44)));
            TextView title = text(label, 13);
            title.setGravity(Gravity.CENTER); title.setSingleLine(true); title.setEllipsize(TextUtils.TruncateAt.END);
            tile.addView(title, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(92), 1);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            row.addView(tile, lp);
            ComponentName component = new ComponentName(result.activityInfo.packageName, result.activityInfo.name);
            tile.setOnClickListener(v -> {
                try {
                    activity.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
                            .setComponent(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
                    dismiss();
                } catch (android.content.ActivityNotFoundException | SecurityException e) {
                    Toast.makeText(activity, "Could not open " + label, Toast.LENGTH_SHORT).show();
                }
            });
            if (first == null) first = tile;
            count++;
        }
        if (row != null) {
            while (row.getChildCount() < 5) row.addView(new View(activity), new LinearLayout.LayoutParams(0, dp(92), 1));
        } else rows.addView(text("No TV apps installed", 16));
        setContentView(panel);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(.6f);
            window.setLayout((int) (activity.getResources().getDisplayMetrics().widthPixels * .84f),
                    (int) (activity.getResources().getDisplayMetrics().heightPixels * .78f));
        }
        View initial = first != null ? first : close;
        initial.post(initial::requestFocus);
    }
}
