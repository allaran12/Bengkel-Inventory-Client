package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import java.awt.Component;
import java.util.function.Function;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;

public final class NamedItemRenderer<T> extends DefaultListCellRenderer {

    private final Function<T, String> label;
    private final String placeholder;

    public NamedItemRenderer(Function<T, String> label, String placeholder) {
        PlainText.disableMarkup(this);
        this.label = label;
        this.placeholder = placeholder;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Component getListCellRendererComponent(JList<?> list, Object value, int index,
            boolean selected, boolean focused) {
        boolean empty = value == null;
        String text = empty ? placeholder : label.apply((T) value);
        super.getListCellRendererComponent(list, text, index, selected, focused);
        if (empty && !selected) setForeground(UiColors.TEXT_DISABLED);
        return this;
    }
}
