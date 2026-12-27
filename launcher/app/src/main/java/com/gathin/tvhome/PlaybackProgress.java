package com.gathin.tvhome;

/** Pure playback-position calculation shared by rendering and regression tests. */
final class PlaybackProgress {
    static long position(long position, long duration, boolean playing, float speed,
                         long updated, long now) {
        if (playing && updated > 0 && now > updated) {
            position += (long) ((now - updated) * (double) speed);
        }
        return Math.max(0, duration > 0 ? Math.min(position, duration) : position);
    }
}
