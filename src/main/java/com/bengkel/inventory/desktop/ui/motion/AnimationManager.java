package com.bengkel.inventory.desktop.ui.motion;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.DoubleConsumer;
import javax.swing.Timer;

public final class AnimationManager {
    private static final System.Logger LOG = System.getLogger(AnimationManager.class.getName());
    private static final boolean DEBUG = Boolean.getBoolean("bengkel.debugMotion");
    private static final Set<Animation> ACTIVE = new LinkedHashSet<>();
    private static final ArrayList<Animation> FRAME = new ArrayList<>();
    private static final Timer TIMER = new Timer(16, event -> tick());
    private static boolean enabled = true;
    private static boolean adaptiveOff;
    private static long sampleStart;
    private static long tickWork;
    private static int ticks;

    private AnimationManager() { }

    public static void configure(boolean allowMotion) { enabled = allowMotion; }

    public static Animation play(int millis, Easing easing, DoubleConsumer update, Runnable complete) {
        return start(millis, easing, update, complete, false);
    }

    public static Animation loop(int millis, DoubleConsumer update) {
        return start(millis, Easing.LINEAR, update, () -> { }, true);
    }

    private static Animation start(int millis, Easing easing, DoubleConsumer update, Runnable complete,
                                   boolean repeating) {
        long now = System.nanoTime();
        Animation animation = new Animation(now, millis, easing, update, complete, repeating);
        if (!enabled || adaptiveOff || Boolean.getBoolean("bengkel.reduceMotion")) {
            animation.finish();
        } else {
            update.accept(0);
            ACTIVE.add(animation);
            if (!TIMER.isRunning()) {
                sampleStart = now;
                tickWork = 0;
                ticks = 0;
                TIMER.start();
            }
        }
        return animation;
    }

    static void remove(Animation animation) {
        ACTIVE.remove(animation);
        stopWhenIdle();
    }

    private static void stopWhenIdle() {
        if (ACTIVE.isEmpty() && TIMER.isRunning()) {
            TIMER.stop();
            if (DEBUG) LOG.log(System.Logger.Level.INFO, "Motion idle, 0 active animations");
        }
    }

    private static void tick() {
        long now = System.nanoTime();
        FRAME.addAll(ACTIVE);
        for (Animation animation : FRAME) animation.advance(now);
        FRAME.clear();
        ACTIVE.removeIf(Animation::isFinished);
        tickWork += System.nanoTime() - now;
        ticks++;
        long interval = now - sampleStart;
        if (interval >= 1_000_000_000L && TIMER.isRunning()) {
            double averageGap = interval / (ticks * 1_000_000d);
            if (DEBUG) LOG.log(System.Logger.Level.INFO, "Motion tick work {0} ms, gap {1} ms, active {2}",
                    tickWork / (ticks * 1_000_000d), averageGap, ACTIVE.size());
            if (averageGap > 30) {
                adaptiveOff = true;
                LOG.log(System.Logger.Level.WARNING, "Motion disabled after slow Swing animation ticks");
                FRAME.addAll(ACTIVE);
                for (Animation animation : FRAME) animation.finish();
                FRAME.clear();
                ACTIVE.removeIf(Animation::isFinished);
            }
            sampleStart = now;
            tickWork = 0;
            ticks = 0;
        }
        stopWhenIdle();
    }
}
