package com.bengkel.inventory.desktop.util;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class SwingTask<T> extends SwingWorker<T, Void> {

    private static final System.Logger LOGGER = System.getLogger(SwingTask.class.getName());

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
        } catch (java.util.concurrent.CancellationException cancelled) {
            return;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            reportError(exception);
        } catch (ExecutionException exception) {
            reportError(exception.getCause());
        } catch (RuntimeException exception) {
            LOGGER.log(System.Logger.Level.ERROR, "Gagal memproses hasil tugas UI", exception);
            reportError(exception);
        } finally {
            try {
                onFinally.run();
            } catch (RuntimeException exception) {
                LOGGER.log(System.Logger.Level.ERROR, "Gagal menyelesaikan tugas UI", exception);
            }
        }
    }

    private void reportError(Throwable throwable) {
        try {
            onError.accept(throwable);
        } catch (RuntimeException exception) {
            LOGGER.log(System.Logger.Level.ERROR, "Gagal menampilkan error tugas UI", exception);
        }
    }
}
