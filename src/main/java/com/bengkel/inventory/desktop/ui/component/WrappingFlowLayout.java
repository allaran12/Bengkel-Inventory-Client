package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiSpacing;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;

public final class WrappingFlowLayout extends FlowLayout {
    public WrappingFlowLayout() {
        this(LEFT, UIScale.scale(UiSpacing.SM), UIScale.scale(UiSpacing.XS));
    }

    public WrappingFlowLayout(int alignment, int horizontalGap, int verticalGap) {
        super(alignment, horizontalGap, verticalGap);
    }

    @Override public Dimension preferredLayoutSize(Container target) {
        Dimension preferred = super.preferredLayoutSize(target);
        int width = target.getWidth();
        if (width <= 0 && target.getParent() != null) width = target.getParent().getWidth();
        if (width <= 0 || width >= preferred.width) return preferred;

        var insets = target.getInsets();
        int rowWidth = 0;
        int rowHeight = 0;
        int height = insets.top + insets.bottom + 2 * getVgap();
        int available = width - insets.left - insets.right - 2 * getHgap();
        for (Component component : target.getComponents()) {
            if (!component.isVisible()) continue;
            Dimension size = component.getPreferredSize();
            if (rowWidth > 0 && rowWidth + getHgap() + size.width > available) {
                height += rowHeight + getVgap();
                rowWidth = 0;
                rowHeight = 0;
            }
            rowWidth += (rowWidth == 0 ? 0 : getHgap()) + size.width;
            rowHeight = Math.max(rowHeight, size.height);
        }
        return new Dimension(width, height + rowHeight);
    }
}
