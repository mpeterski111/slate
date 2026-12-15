package com.peter.slate.slayer.sven;

import java.util.function.LongSupplier;

/** Reports the authoritative server marker once per tracked owned boss. */
final class SvenShurikenState {
    private final LongSupplier clock;
    private int boss = -1;
    private boolean notified;
    private long titleUntil;

    SvenShurikenState(LongSupplier clock) { this.clock = clock; }

    void update(int id, boolean hasMarker) {
        if (id < 0) { clear(); return; }
        if (boss != id) { clear(); boss = id; }
        if (hasMarker && !notified) {
            titleUntil = clock.getAsLong() + 2_000_000_000L;
            notified = true;
        }
    }

    boolean visible() { return notified && clock.getAsLong() < titleUntil; }

    void clear() {
        boss = -1;
        notified = false;
        titleUntil = 0;
    }
}
