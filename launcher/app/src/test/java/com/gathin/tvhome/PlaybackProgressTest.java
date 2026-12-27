package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class PlaybackProgressTest {
    @Test public void playingAdvancesAtSessionSpeed() {
        assertEquals(14000, PlaybackProgress.position(10000, 60000, true, 2f, 1000, 3000));
    }
    @Test public void pausedPositionDoesNotDrift() {
        assertEquals(10000, PlaybackProgress.position(10000, 60000, false, 1f, 1000, 3000));
    }
    @Test public void progressNeverPassesDuration() {
        assertEquals(60000, PlaybackProgress.position(59000, 60000, true, 1f, 1000, 9000));
    }
    @Test public void unknownPositionAndRewindDoNotGoNegative() {
        assertEquals(0, PlaybackProgress.position(-1, 0, false, 1f, 0, 9000));
        assertEquals(0, PlaybackProgress.position(1000, 60000, true, -2f, 1000, 3000));
    }
    @Test public void unknownUpdateTimeDoesNotInventElapsedPlayback() {
        assertEquals(10000, PlaybackProgress.position(10000, 0, true, 1f, 0, 9000));
    }
    @Test public void futureTimestampDoesNotMovePositionBackwards() {
        assertEquals(10000, PlaybackProgress.position(10000, 60000, true, 1f, 10000, 9000));
    }
}
