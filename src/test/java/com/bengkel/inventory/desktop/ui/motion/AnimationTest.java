package com.bengkel.inventory.desktop.ui.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class AnimationTest {
    @Test void easingIsMonotonicAndReachesBothEndpoints() {
        for (Easing easing : Easing.values()) {
            assertEquals(0d, easing.applyAsDouble(0));
            double previous = 0;
            for (int step = 1; step <= 100; step++) {
                double current = easing.applyAsDouble(step / 100d);
                assertTrue(current >= previous);
                previous = current;
            }
            assertEquals(1d, previous);
        }
    }

    @Test void completesOnceAtTheExactEndpoint() {
        List<Double> values = new ArrayList<>();
        AtomicInteger completed = new AtomicInteger();
        Animation animation = new Animation(10, 200, Easing.LINEAR, values::add, completed::incrementAndGet, false);
        animation.advance(100_000_010L);
        animation.advance(220_000_010L);
        animation.advance(250_000_010L);
        assertEquals(List.of(.5, 1d), values);
        assertEquals(1, completed.get());
    }

    @Test void cancellationDoesNotRunCompletion() {
        AtomicInteger calls = new AtomicInteger();
        Animation animation = new Animation(0, 200, Easing.LINEAR, value -> calls.incrementAndGet(),
                calls::incrementAndGet, false);
        animation.cancel();
        animation.advance(250_000_000L);
        assertEquals(0, calls.get());
    }
}
