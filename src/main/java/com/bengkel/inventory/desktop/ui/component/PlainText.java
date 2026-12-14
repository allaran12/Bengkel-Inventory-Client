package com.bengkel.inventory.desktop.ui.component;

import javax.swing.JComponent;
import javax.swing.JLabel;

public final class PlainText {
    private PlainText() {
    }

    public static JLabel label(String text) {
        JLabel label = new JLabel();
        disableMarkup(label);
        label.setText(text);
        return label;
    }

    public static void disableMarkup(JComponent component) {
        component.putClientProperty("html.disable", Boolean.TRUE);
    }

    public static String tooltip(String text) {
        if (text == null || !text.regionMatches(true, 0, "<html>", 0, 6)) return text;
        return "<html>" + text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</html>";
    }
}
