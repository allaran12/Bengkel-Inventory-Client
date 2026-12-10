package com.bengkel.inventory.desktop.util;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class SwingTask<T> extends SwingWorker<T, Void> {

    private final Callable<T> task;
    private final Consumer<T> onSuccess;
    private final Consumer<Throwable> onError;
    private final Runnable onFinally;

    public SwingTask(Callable<T> task, Consumer<T> onSuccess, Consumer<Throwable> onError, Runnable onFinally) {
        this.task = task;
        this.onSuccess = onSuccess;
        this.onError = onError;
        this.onFinally = onFinally == null ? () -> { } : onFinally;
    }

    @Override
    protected T doInBackground() throws Exception {
        return task.call();
    }

    @Override
    protected void done() {
        try {
            onSuccess.accept(get());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            onError.accept(exception);
        } catch (ExecutionException exception) {
            onError.accept(exception.getCause());
        } finally {
            onFinally.run();
        }
    }
}
