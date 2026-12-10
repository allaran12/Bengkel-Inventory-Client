package com.bengkel.inventory.desktop.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.EventQueue;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class AppEventBusTest {

    @Test
    void listenerReceivesPublishedDataChangeOnEdt() throws Exception {
        AtomicReference<AppEventBus.DataChanged> received = new AtomicReference<>();
        try (AutoCloseable ignored = AppEventBus.subscribe(received::set)) {
            EventQueue.invokeAndWait(() -> AppEventBus.publish(AppEventBus.Kind.STOCK));
        }

        assertEquals(new AppEventBus.DataChanged(AppEventBus.Kind.STOCK), received.get());
    }
}
