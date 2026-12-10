package com.bengkel.inventory.desktop.ui.component;

import javax.swing.Timer;

public final class LoadingDelay {

    private final int delayMillis;
    private long generation;
    private Timer timer;

    public LoadingDelay(int delayMillis) {
        this.delayMillis = delayMillis;
    }

    public long begin(Runnable showLoading) {
        cancelCurrent();
        long token = ++generation;
        timer = new Timer(delayMillis, event -> {
            if (token == generation) showLoading.run();
        });
        timer.setRepeats(false);
        timer.start();
        return token;
    }

    public void cancel(long token) {
        if (token == generation) cancelCurrent();
    }

    private void cancelCurrent() {
        if (timer != null) timer.stop();
        timer = null;
        generation++;
    }
}
