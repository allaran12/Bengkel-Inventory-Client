package com.bengkel.inventory.desktop.ui.motion;

import java.util.function.DoubleConsumer;

public final class Animation {
    private final long start;
    private final long duration;
    private final Easing easing;
    private final DoubleConsumer update;
    private final Runnable complete;
    private final boolean repeating;
    private boolean finished;

    Animation(long start, int millis, Easing easing, DoubleConsumer update, Runnable complete, boolean repeating) {
        this.start = start;
        this.duration = millis * 1_000_000L;
        this.easing = easing;
        this.update = update;
        this.complete = complete;
        this.repeating = repeating;
    }

    void advance(long now) {
        if (finished) return;
        long elapsed = Math.max(0, now - start);
        if (repeating) elapsed %= duration;
        if (elapsed >= duration) finish();
        else update.accept(easing.applyAsDouble((double) elapsed / duration));
    }

    void finish() {
        if (finished) return;
        finished = true;
        update.accept(1);
        complete.run();
    }

    public void cancel() {
        finished = true;
        AnimationManager.remove(this);
    }

    boolean isFinished() { return finished; }
}
