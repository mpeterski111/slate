package com.peter.slate.general.ragtimer;

import java.util.function.LongSupplier;

/** A local attempt can arm detection; only a server cast cue starts the buff. */
final class RagTimerState {
    enum Phase { IDLE, ARMED, CHANNEL, BUFF }
    private static final long SECOND = 1_000_000_000L;
    private final LongSupplier clock;
    private Phase phase = Phase.IDLE;
    private long attemptedAt, channelAt, buffAt;
    private boolean preview;
    private boolean previewCast;
    private int strengthBonus = -1;
    private boolean cancelled;
    private long cancelledAt;

    RagTimerState(LongSupplier clock) { this.clock = clock; }

    boolean arm() {
        tick();
        if (preview) clear();
        if (cancelled && clock.getAsLong() - cancelledAt > 6 * SECOND) cancelled = false;
        if (phase != Phase.IDLE) return false;
        phase = Phase.ARMED;
        attemptedAt = clock.getAsLong();
        return true;
    }

    boolean armFromServer(double remainingSeconds) {
        tick();
        if (cancelled && clock.getAsLong() - cancelledAt <= 6 * SECOND) {
            if (!Double.isFinite(remainingSeconds) || remainingSeconds < 0 || remainingSeconds > 3) return false;
            long started = clock.getAsLong() - Math.round((3 - remainingSeconds) * SECOND);
            if (started <= cancelledAt) return false;
        }
        return arm();
    }

    void acknowledge() {
        acknowledge(3);
    }

    void acknowledge(double remainingSeconds) {
        tick();
        if (!pending() || !Double.isFinite(remainingSeconds) || remainingSeconds < 0 || remainingSeconds > 3) return;
        long started = clock.getAsLong() - Math.round((3 - remainingSeconds) * SECOND);
        if (cancelled && started <= cancelledAt) return;
        cancelled = false;
        channelAt = phase == Phase.CHANNEL ? Math.min(channelAt, started) : started;
        phase = Phase.CHANNEL;
    }

    void acknowledgeUse() {
        // The mana-use actionbar can remain visible after a cancelled channel.
        if (!cancelled) acknowledge(3);
    }

    boolean confirm() {
        tick();
        long age = clock.getAsLong() - (phase == Phase.CHANNEL ? channelAt : attemptedAt);
        if (cancelled || !pending() || age < 2 * SECOND || age > 6 * SECOND) return false;
        phase = Phase.BUFF;
        buffAt = clock.getAsLong();
        return true;
    }

    void cancel() {
        clearCast();
        cancelled = true;
        cancelledAt = clock.getAsLong();
    }

    // Repeated right-clicks can produce cooldown errors during a valid channel.
    void rejectAttempt() { if (phase == Phase.ARMED) clearCast(); }

    void swapped() {
        // A swap near the end can precede receipt of the successful cast packet.
        long start = phase == Phase.CHANNEL ? channelAt : attemptedAt;
        if (pending() && clock.getAsLong() - start < 2_750_000_000L) cancel();
    }

    void tick() {
        long now = clock.getAsLong();
        if (phase == Phase.BUFF && now - buffAt >= 10 * SECOND) clearCast();
        else if (pending() && now - attemptedAt > 6 * SECOND) clearCast();
    }

    boolean pending() { return phase == Phase.ARMED || phase == Phase.CHANNEL; }
    boolean isPreview() { return preview; }
    boolean buff() { tick(); return phase == Phase.BUFF; }
    boolean castAlert() { tick(); return phase == Phase.BUFF && !preview && clock.getAsLong() - buffAt < 2 * SECOND; }
    boolean previewCastAlert() { tick(); return preview && previewCast && clock.getAsLong() - buffAt < 2 * SECOND; }
    int strength() { tick(); return phase == Phase.BUFF ? strengthBonus : -1; }

    void captureStrength(int bonus) {
        tick();
        if (pending() && bonus >= 0) strengthBonus = bonus;
    }

    String text(boolean label, boolean showChannel) {
        return text(label, showChannel, false);
    }

    String text(boolean label, boolean showChannel, boolean milliseconds) {
        tick();
        long left;
        String prefix;
        if (phase == Phase.BUFF) { left = 10 * SECOND - (clock.getAsLong() - buffAt); prefix = "Rag: "; }
        else if (phase == Phase.CHANNEL && showChannel) { left = 3 * SECOND - (clock.getAsLong() - channelAt); prefix = "Rag channel: "; }
        else return null;
        if (left <= 0) return null;
        if (milliseconds) return (label ? prefix : "") + (left + 999_999L) / 1_000_000L + "ms";
        long tenths = (left + 99_999_999L) / 100_000_000L;
        return (label ? prefix : "") + tenths / 10 + "." + tenths % 10 + "s";
    }

    void preview() {
        preview(false);
    }

    void preview(boolean cast) {
        preview(cast, -1);
    }

    void preview(boolean cast, int bonus) {
        clear();
        phase = Phase.BUFF;
        buffAt = clock.getAsLong();
        preview = true;
        previewCast = cast;
        strengthBonus = Math.max(-1, bonus);
    }

    private void clearCast() { phase = Phase.IDLE; preview = previewCast = false; strengthBonus = -1; attemptedAt = channelAt = buffAt = 0; }

    void clear() { clearCast(); cancelled = false; cancelledAt = 0; }
}
