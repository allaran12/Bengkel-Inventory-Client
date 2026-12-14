package com.bengkel.inventory.desktop.ui.motion;

import java.awt.AlphaComposite;

public final class MotionPaint {
    private static final AlphaComposite[] OPACITY = new AlphaComposite[101];

    static {
        for (int i = 0; i < OPACITY.length; i++) {
            OPACITY[i] = AlphaComposite.SrcOver.derive(i / 100f);
        }
    }

    private MotionPaint() { }

    public static AlphaComposite alpha(double opacity) {
        return OPACITY[(int) Math.round(Math.clamp(opacity, 0, 1) * 100)];
    }
}
