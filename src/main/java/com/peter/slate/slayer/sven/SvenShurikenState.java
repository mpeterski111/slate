package com.peter.slate.slayer.sven;

import java.util.function.LongSupplier;

/** A local throw must be followed by a new server marker on the same owned boss. */
final class SvenShurikenState {
    private final LongSupplier clock;
    private int boss = -1;
    private boolean marked, armed, notified;
    private long throwUntil, titleUntil;

    SvenShurikenState(LongSupplier clock) { this.clock = clock; }

    void arm(int id) {
        if (id < 0) return;
        if (boss != id) { clear(); boss = id; }
        if (marked || notified) return;
        armed = true;
        throwUntil = clock.getAsLong() + 3_000_000_000L;
    }

    void update(int id, boolean hasMarker) {
        if (id < 0) { clear(); return; }
        if (boss != id) { clear(); boss = id; }
        if (hasMarker && !marked && armed && !notified && clock.getAsLong() < throwUntil) {
            titleUntil = clock.getAsLong() + 2_000_000_000L;
            notified = true;
            armed = false;
        }
        marked = hasMarker;
        if (armed && clock.getAsLong() >= throwUntil) armed = false;
    }

    boolean visible() { return notified && clock.getAsLong() < titleUntil; }

    void clear() {
        boss = -1;
        marked = armed = notified = false;
        throwUntil = titleUntil = 0;
    }
}
