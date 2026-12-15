package com.bengkel.inventory.desktop.ui.motion;

import java.util.function.DoubleUnaryOperator;

public enum Easing implements DoubleUnaryOperator {
    LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT;

    @Override public double applyAsDouble(double t) {
        return switch (this) {
            case LINEAR -> t;
            case EASE_IN -> t * t * t;
            case EASE_OUT -> 1 - Math.pow(1 - t, 3);
            case EASE_IN_OUT -> t < .5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
        };
    }
}
