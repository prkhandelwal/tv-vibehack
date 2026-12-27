package com.gathin.tvhome;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaDescription;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Lifecycle-bound display of the user's active Android media sessions. No network access. */
final class NowPlayingPanel {
    private final Activity activity;
    private final LinearLayout host;
    private final Runnable focusApps;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final MediaSessionManager manager;
    private final ComponentName listenerComponent;
    private final List<MediaController> sessions = new ArrayList<>();
    private MediaController current;
    private static android.media.session.MediaSession.Token dismissedToken;
    private static String dismissedTrack;

    private String trackKey(MediaController controller) {
        MediaMetadata metadata = controller.getMetadata();
        if (metadata == null) return controller.getPackageName();
        return controller.getPackageName() + ":" + metadata.getString(MediaMetadata.METADATA_KEY_MEDIA_ID)
                + ":" + metadata.getString(MediaMetadata.METADATA_KEY_TITLE);
    }

    private boolean dismissed() {
        return current != null && current.getSessionToken().equals(dismissedToken)
                && trackKey(current).equals(dismissedTrack);
    }
    private boolean started, listening, blocked;
    private final ImageView artwork;
    private final TextView source, title, subtitle, elapsed, previous, toggle, next, open, enable, close;
    private final ProgressBar progress;
    private final LinearLayout content, access, controls;
    private final MediaController.Callback callback = new MediaController.Callback() {
        @Override public void onPlaybackStateChanged(PlaybackState state) { render(); }
        @Override public void onMetadataChanged(MediaMetadata metadata) { render(); }
        @Override public void onSessionDestroyed() { refreshSessions(); }
    };
    private final MediaSessionManager.OnActiveSessionsChangedListener sessionListener = list -> replaceSessions(list);
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!started) return;
            // Also recovers after permission is granted/revoked while Home remains visible.
            if (hasAccess() != listening) refreshSessions();
            if (current != null) updateProgress();
            handler.postDelayed(this, 1000);
        }
    };

    NowPlayingPanel(Activity activity, LinearLayout host, Runnable focusApps) {
        this.activity = activity;
        this.host = host;
        this.focusApps = focusApps;
        manager = activity.getSystemService(MediaSessionManager.class);
        listenerComponent = new ComponentName(activity, MediaListenerService.class);
        host.setPadding(dp(10), dp(8), dp(10), dp(8));
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xC21C2533);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1), 0x18FFFFFF);
        host.setElevation(dp(3));
        host.setBackground(background);

        access = row();
        TextView explanation = text("Show background media\nEnable notification access for track details and playback controls.", 13, 0xFFE5E7EB);
        access.addView(explanation, new LinearLayout.LayoutParams(0, -2, 1));
        enable = button("Enable", "Enable media access");
        access.addView(enable);
        enable.setOnClickListener(v -> {
            try { activity.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
            catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(activity, "Notification access is unavailable on this TV", Toast.LENGTH_LONG).show();
            }
        });
        host.addView(access);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout summary = row();
        content.addView(summary);
        artwork = new ImageView(activity);
        artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable artShape = new GradientDrawable();
        artShape.setColor(0xFF283747); artShape.setCornerRadius(dp(10));
        artwork.setBackground(artShape); artwork.setClipToOutline(true);
        artwork.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        summary.addView(artwork, new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout details = new LinearLayout(activity);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(10), 0, 0, 0);
        source = text("Now playing", 10, 0xFFAFDDCE);
        title = text("", 14, Color.WHITE);
        title.setFontVariationSettings("'wght' 600");
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        subtitle = text("", 12, 0xFFCBD5E1);
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        details.addView(title); details.addView(source);
        source.setSingleLine(true);
        source.setEllipsize(TextUtils.TruncateAt.END);
        progress = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000);
        progress.setProgressTintList(ColorStateList.valueOf(0xFF67E8C0));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(0x44FFFFFF));
        // Keep the resting chip to two lines; progress is deliberately not displayed.
        elapsed = text("", 10, 0xFFCBD5E1);

        summary.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
        controls = row();
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(0, dp(6), 0, 0);
        controls.setVisibility(View.GONE);
        content.addView(controls);
        previous = button("", "Previous track");
        icon(previous, R.drawable.ic_media_previous);
        toggle = button("", "Play");
        icon(toggle, R.drawable.ic_media_play);
        next = button("", "Next track");
        icon(next, R.drawable.ic_media_next);
        open = button("", "Open media app");
        icon(open, R.drawable.ic_media_open);
        close = button("", "Dismiss media card without stopping playback");
        icon(close, R.drawable.ic_media_close);
        controls.addView(previous); controls.addView(toggle); controls.addView(next); controls.addView(open); controls.addView(close);
        close.setOnClickListener(v -> {
            if (current == null) return;
            dismissedToken = current.getSessionToken();
            dismissedTrack = trackKey(current);
            render();
        });
        previous.setOnClickListener(v -> transport(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        toggle.setOnClickListener(v -> transport(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        next.setOnClickListener(v -> transport(KeyEvent.KEYCODE_MEDIA_NEXT));
        open.setOnClickListener(v -> openApp());
        host.addView(content);
        host.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            boolean inside = false;
            android.view.ViewParent parent = newFocus != null ? newFocus.getParent() : null;
            while (parent != null) {
                if (parent == host) { inside = true; break; }
                parent = parent.getParent();
            }
            controls.setVisibility(inside && current != null ? View.VISIBLE : View.GONE);
        });
    }

    private void icon(TextView view, int resource) {
        android.graphics.drawable.Drawable drawable = activity.getDrawable(resource);
        drawable.setBounds(0, 0, dp(18), dp(18));
        view.setCompoundDrawables(drawable, null, null, null);
        view.setContentDescription(view == toggle ? "Play / pause" : view.getContentDescription());
    }

    private int dp(float value) { return (int) (value * activity.getResources().getDisplayMetrics().density + .5f); }
    private LinearLayout row() {
        LinearLayout view = new LinearLayout(activity);
        view.setOrientation(LinearLayout.HORIZONTAL); view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }
    private TextView text(String value, int size, int color) {
        TextView view = new TextView(activity);
        view.setText(value); view.setTextSize(size); view.setTextColor(color);
        view.setTypeface(activity.getResources().getFont(R.font.outfit));
        view.setFontVariationSettings("'wght' 450");
        return view;
    }
    private TextView button(String label, String description) {
        TextView view = text(label, 13, Color.WHITE);
        view.setId(View.generateViewId());
        view.setContentDescription(description);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(9), 0, dp(9), 0);
        view.setMinimumWidth(dp(36));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(36));
        lp.setMargins(dp(4), 0, 0, 0); view.setLayoutParams(lp);
        view.setFocusable(true); view.setClickable(true);
        view.setOnFocusChangeListener((v, focused) -> {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(18));
            bg.setColor(focused ? 0x28FFFFFF : Color.TRANSPARENT);
            bg.setStroke(dp(1), focused ? 0x99FFFFFF : Color.TRANSPARENT);
            v.setBackground(bg);
        });
        GradientDrawable bg = new GradientDrawable(); bg.setColor(Color.TRANSPARENT); bg.setCornerRadius(dp(18)); view.setBackground(bg);
        view.setOnKeyListener((v, code, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (code == KeyEvent.KEYCODE_DPAD_DOWN) { focusApps.run(); return true; }
            if (code == KeyEvent.KEYCODE_DPAD_UP) { activity.findViewById(R.id.btnCalendar).requestFocus(); return true; }
            return false;
        });
        return view;
    }

    void start() {
        if (started) return;
        started = true; refreshSessions(); handler.post(tick);
    }
    void stop() {
        started = false; handler.removeCallbacks(tick);
        if (listening) manager.removeOnActiveSessionsChangedListener(sessionListener);
        listening = false;
        for (MediaController controller : sessions) controller.unregisterCallback(callback);
        sessions.clear(); current = null;
    }
    private boolean hasAccess() {
        String enabled = Settings.Secure.getString(activity.getContentResolver(), "enabled_notification_listeners");
        if (enabled == null) return false;
        for (String name : enabled.split(":")) {
            if (listenerComponent.equals(ComponentName.unflattenFromString(name))) return true;
        }
        return false;
    }
    private void refreshSessions() {
        if (!started) return;
        try {
            if (!hasAccess()) throw new SecurityException("Media access disabled");
            if (!listening) {
                manager.addOnActiveSessionsChangedListener(sessionListener, listenerComponent, handler);
                listening = true;
            }
            replaceSessions(manager.getActiveSessions(listenerComponent));
        } catch (SecurityException e) {
            if (listening) manager.removeOnActiveSessionsChangedListener(sessionListener);
            listening = false;
            replaceSessions(null);
        }
    }
    private void replaceSessions(List<MediaController> controllers) {
        for (MediaController controller : sessions) controller.unregisterCallback(callback);
        sessions.clear();
        if (controllers != null) sessions.addAll(controllers);
        for (MediaController controller : sessions) controller.registerCallback(callback, handler);
        render();
    }
    private static boolean playing(PlaybackState state) {
        if (state == null) return false;
        int value = state.getState();
        return value == PlaybackState.STATE_PLAYING || value == PlaybackState.STATE_BUFFERING
                || value == PlaybackState.STATE_CONNECTING || value == PlaybackState.STATE_FAST_FORWARDING
                || value == PlaybackState.STATE_REWINDING;
    }
    private void render() {
        current = null;
        for (MediaController controller : sessions) {
            PlaybackState state = controller.getPlaybackState();
            if (playing(state)) { current = controller; break; }
            if (current == null && state != null && state.getState() == PlaybackState.STATE_PAUSED) current = controller;
        }
        if (dismissedToken != null && !dismissed()) {
            dismissedToken = null;
            dismissedTrack = null;
        }
        boolean focused = host.hasFocus();
        access.setVisibility(listening ? View.GONE : View.VISIBLE);
        content.setVisibility(current != null && !dismissed() ? View.VISIBLE : View.GONE);
        host.setVisibility(!blocked && (!listening || current != null && !dismissed()) ? View.VISIBLE : View.GONE);
        if (focused && host.getVisibility() == View.GONE) activity.findViewById(R.id.btnCalendar).requestFocus();
        if (current == null) return;
        MediaMetadata metadata = current.getMetadata();
        MediaDescription description = metadata != null ? metadata.getDescription() : null;
        String app = current.getPackageName();
        try { app = String.valueOf(activity.getPackageManager().getApplicationLabel(activity.getPackageManager().getApplicationInfo(app, 0))); }
        catch (PackageManager.NameNotFoundException ignored) { }
        PlaybackState state = current.getPlaybackState();
        source.setText(app + (playing(state) ? "  \u00b7  Playing" : "  \u00b7  Paused"));
        title.setText(description != null && !TextUtils.isEmpty(description.getTitle()) ? description.getTitle() : app);
        CharSequence artist = metadata != null ? metadata.getText(MediaMetadata.METADATA_KEY_ARTIST) : null;
        subtitle.setText(!TextUtils.isEmpty(artist) ? artist : description != null ? description.getSubtitle() : "");
        Bitmap bitmap = description != null ? description.getIconBitmap() : null;
        if (bitmap == null && metadata != null) bitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (bitmap == null && metadata != null) bitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART);
        artwork.setImageBitmap(bitmap);
        if (bitmap == null) {
            try { artwork.setImageDrawable(activity.getPackageManager().getApplicationIcon(current.getPackageName())); }
            catch (PackageManager.NameNotFoundException ignored) { artwork.setImageDrawable(null); }
        }
        long actions = state != null ? state.getActions() : 0;
        previous.setEnabled((actions & PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0);
        next.setEnabled((actions & PlaybackState.ACTION_SKIP_TO_NEXT) != 0);
        long toggleAction = playing(state) ? PlaybackState.ACTION_PAUSE : PlaybackState.ACTION_PLAY;
        toggle.setEnabled((actions & (toggleAction | PlaybackState.ACTION_PLAY_PAUSE)) != 0);
        icon(toggle, playing(state) ? R.drawable.ic_media_pause : R.drawable.ic_media_play);
        toggle.setContentDescription(playing(state) ? "Pause playback" : "Resume playback");
        for (TextView control : new TextView[]{previous, toggle, next}) control.setAlpha(control.isEnabled() ? 1f : .35f);
        updateProgress();
        if (focused && host.findFocus() != null && !host.findFocus().isEnabled()) focusControls();
    }
    private void updateProgress() {
        if (current == null) return;
        MediaMetadata metadata = current.getMetadata();
        PlaybackState state = current.getPlaybackState();
        long duration = metadata != null ? metadata.getLong(MediaMetadata.METADATA_KEY_DURATION) : 0;
        long position = state != null ? state.getPosition() : 0;
        position = PlaybackProgress.position(position, duration,
                state != null && state.getState() == PlaybackState.STATE_PLAYING,
                state != null ? state.getPlaybackSpeed() : 0,
                state != null ? state.getLastPositionUpdateTime() : 0,
                SystemClock.elapsedRealtime());
        progress.setVisibility(duration > 0 ? View.VISIBLE : View.GONE);
        progress.setProgress(duration > 0 ? (int) (1000.0 * position / duration) : 0);
        elapsed.setText(duration > 0 ? time(position) + " / " + time(duration) : "");
    }
    private static String time(long millis) {
        long seconds = millis / 1000;
        return seconds >= 3600 ? String.format(Locale.US, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
                : String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60);
    }
    boolean focusControls() {
        if (blocked || host.getVisibility() != View.VISIBLE) return false;
        if (access.getVisibility() == View.VISIBLE) return enable.requestFocus();
        controls.setVisibility(View.VISIBLE);
        return (toggle.isEnabled() ? toggle : open).requestFocus();
    }
    void setBlocked(boolean blocked) {
        this.blocked = blocked;
        host.setVisibility(blocked ? View.GONE : host.getVisibility());
        if (!blocked) render();
        host.setDescendantFocusability(blocked ? ViewGroup.FOCUS_BLOCK_DESCENDANTS : ViewGroup.FOCUS_AFTER_DESCENDANTS);
    }
    boolean handleMediaKey(int code) {
        if (current == null) return false;
        switch (code) {
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_PLAY:
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_NEXT:
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                transport(code); return true;
            default: return false;
        }
    }
    private void transport(int code) {
        if (current == null) return;
        try {
            MediaController.TransportControls controls = current.getTransportControls();
            if (code == KeyEvent.KEYCODE_MEDIA_NEXT) controls.skipToNext();
            else if (code == KeyEvent.KEYCODE_MEDIA_PREVIOUS) controls.skipToPrevious();
            else if (code == KeyEvent.KEYCODE_MEDIA_PAUSE || code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE && playing(current.getPlaybackState())) controls.pause();
            else controls.play();
        } catch (RuntimeException e) { refreshSessions(); }
    }
    private void openApp() {
        if (current == null) return;
        try {
            PendingIntent intent = current.getSessionActivity();
            if (intent != null) { intent.send(); return; }
            Intent launch = activity.getPackageManager().getLeanbackLaunchIntentForPackage(current.getPackageName());
            if (launch == null) launch = activity.getPackageManager().getLaunchIntentForPackage(current.getPackageName());
            if (launch != null) activity.startActivity(launch);
        } catch (PendingIntent.CanceledException | android.content.ActivityNotFoundException e) {
            Toast.makeText(activity, "Could not open media app", Toast.LENGTH_SHORT).show();
        }
    }
}
