package com.gathin.tvhome;

import android.view.KeyEvent;
import org.junit.Test;
import static org.junit.Assert.*;

public class RemoteShortcutsTest {
    @Test public void acerAppKeysOpenTheirLabelledApps() {
        assertEquals("com.google.android.youtube.tv", RemoteShortcuts.target(KeyEvent.KEYCODE_BUTTON_3));
        assertEquals("com.netflix.ninja", RemoteShortcuts.target(KeyEvent.KEYCODE_BUTTON_4));
        assertEquals("com.amazon.amazonvideo.livingroom", RemoteShortcuts.target(KeyEvent.KEYCODE_BUTTON_8));
    }
    @Test public void sourceAndMenuHaveDistinctActions() {
        assertEquals(RemoteShortcuts.INPUTS, RemoteShortcuts.target(KeyEvent.KEYCODE_TV_INPUT));
        assertEquals(RemoteShortcuts.MENU, RemoteShortcuts.target(KeyEvent.KEYCODE_MENU));
    }
    @Test public void settingsGridAndProfileHaveTheirOwnDestinations() {
        assertEquals(RemoteShortcuts.SYSTEM_SETTINGS, RemoteShortcuts.target(KeyEvent.KEYCODE_SETTINGS));
        assertEquals(RemoteShortcuts.QUICK_SETTINGS, RemoteShortcuts.target(KeyEvent.KEYCODE_NOTIFICATION));
        assertEquals(RemoteShortcuts.HOME, RemoteShortcuts.target(KeyEvent.KEYCODE_HOME));
        assertEquals(RemoteShortcuts.ALL_APPS, RemoteShortcuts.target(KeyEvent.KEYCODE_ALL_APPS));
        assertEquals(RemoteShortcuts.PROFILE, RemoteShortcuts.target(KeyEvent.KEYCODE_PROFILE_SWITCH));
    }
    @Test public void navigationAndVolumePassThrough() {
        for (int code : new int[]{KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_BACK,
                KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_POWER}) {
            assertNull(RemoteShortcuts.target(code));
        }
    }
    @Test public void playbackAndUnmappedVendorKeysAreNeverRedirected() {
        for (int code : new int[]{KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY,
                KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                KeyEvent.KEYCODE_BUTTON_1, KeyEvent.KEYCODE_BUTTON_2, KeyEvent.KEYCODE_PROG_RED, 285, 286, 287}) {
            assertNull(RemoteShortcuts.target(code));
        }
    }
}
