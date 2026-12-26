package com.bandybus.infwhat.compat.relics;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Tracks the last A2 request sequence without depending on optional Relics classes. */
public final class RelicRequestTracker {
    private static final Map<UUID, Long> LAST_REQUEST = new ConcurrentHashMap<>();

    private RelicRequestTracker() {
    }

    public static boolean isDuplicate(UUID player, long sequence) {
        if (sequence == Long.MIN_VALUE) {
            return false;
        }
        Long previous = LAST_REQUEST.get(player);
        if (previous != null && previous == sequence) {
            return true;
        }
        LAST_REQUEST.put(player, sequence);
        return false;
    }

    public static void clear(UUID player) {
        LAST_REQUEST.remove(player);
    }
}
