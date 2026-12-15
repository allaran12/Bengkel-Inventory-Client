package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BasicStroke;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import javax.swing.JComponent;
import javax.swing.JLayer;
import javax.swing.plaf.LayerUI;

public final class ValidationField extends LayerUI<JComponent> {
    private static final String KEY = ValidationField.class.getName();
    private final BasicStroke errorStroke = new BasicStroke(UIScale.scale(2f));
    private Animation animation;
    private double progress = 1;
    private boolean invalid;

    private ValidationField() { }

    public static JComponent wrap(JComponent field) {
        var decoration = new ValidationField();
        var layer = new JLayer<>(field, decoration);
        field.putClientProperty(KEY, layer);
        layer.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !layer.isShowing()) clear(field);
        });
        return layer;
    }

    public static void clearOnEdit(javax.swing.text.JTextComponent editor, JComponent field) {
        editor.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent event) { clear(field); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent event) { clear(field); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent event) { clear(field); }
        });
    }

    public static void reject(JComponent field) {
        if (!(field.getClientProperty(KEY) instanceof JLayer<?> layer)
                || !(layer.getUI() instanceof ValidationField decoration)) return;
        if (decoration.animation != null) decoration.animation.cancel();
        decoration.invalid = true;
        decoration.animation = AnimationManager.play(220, Easing.LINEAR, value -> {
            decoration.progress = value;
            layer.repaint();
        }, () -> { });
    }

    public static void clear(JComponent field) {
        if (!(field.getClientProperty(KEY) instanceof JLayer<?> layer)
                || !(layer.getUI() instanceof ValidationField decoration) || !decoration.invalid) return;
        if (decoration.animation != null) decoration.animation.cancel();
        decoration.progress = 1;
        decoration.invalid = false;
        layer.repaint();
    }

    @Override public void paint(Graphics graphics, JComponent component) {
        if (!invalid) {
            super.paint(graphics, component);
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        double remaining = 1 - Easing.EASE_OUT.applyAsDouble(progress);
        int offset = (int) Math.round(UIScale.scale(4) * Math.sin(progress * 4 * Math.PI) * remaining);
        g.translate(offset, 0);
        super.paint(g, component);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(UiColors.DANGER);
        g.setStroke(errorStroke);
        int inset = UIScale.scale(2);
        int arc = UIScale.scale(UiMetrics.FORM_RADIUS);
        g.drawRoundRect(inset, inset, component.getWidth() - 2 * inset - 1, component.getHeight() - 2 * inset - 1,
                arc, arc);
        g.dispose();
    }
}
