package com.bengkel.inventory.desktop.ui.motion;

import com.bengkel.inventory.desktop.config.UiColors;
import java.awt.Color;

public final class Tween {
    private Tween() { }

    public static double lerp(double start, double end, double progress) {
        return start + (end - start) * progress;
    }

    public static Color[] palette(Color start, Color end) {
        Color[] palette = new Color[33];
        for (int step = 0; step < palette.length; step++) {
            palette[step] = UiColors.mix(start, end, (float) step / (palette.length - 1));
        }
        return palette;
    }

    public static Color color(Color[] palette, double progress) {
        return palette[(int) Math.round(progress * (palette.length - 1))];
    }
}
