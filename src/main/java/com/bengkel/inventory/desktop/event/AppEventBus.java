package com.bengkel.inventory.desktop.event;

import java.awt.EventQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class AppEventBus {

    public enum Kind { PRODUCT, STOCK, CATEGORY, SUPPLIER, PURCHASE, SALE }
    public record DataChanged(Kind jenis) { }

    private static final CopyOnWriteArrayList<Consumer<DataChanged>> LISTENERS = new CopyOnWriteArrayList<>();

    private AppEventBus() { }

    public static AutoCloseable subscribe(Consumer<DataChanged> listener) {
        LISTENERS.add(listener);
        return () -> LISTENERS.remove(listener);
    }

    public static void publish(Kind kind) {
        Runnable notify = () -> {
            DataChanged event = new DataChanged(kind);
            LISTENERS.forEach(listener -> listener.accept(event));
        };
        if (EventQueue.isDispatchThread()) notify.run();
        else EventQueue.invokeLater(notify);
    }
}
