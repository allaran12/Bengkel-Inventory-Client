package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.formdev.flatlaf.util.UIScale;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatCardTest {
    @Test
    void showValue_keepsCaptionInsideCardAtDifferentWidths() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var card = new StatCard("Estimasi Keuntungan",
                    "com/bengkel/inventory/desktop/icons/report.svg", UiColors.SUCCESS_BG, UiColors.SUCCESS, () -> {});
            int loadingHeight = card.getPreferredSize().height;
            card.showValue("Rp 24.000", "Berdasarkan transaksi");
            assertEquals(loadingHeight, card.getPreferredSize().height);

            for (int width : new int[]{UIScale.scale(260), UIScale.scale(480)}) {
                card.setSize(width, loadingHeight);
                card.doLayout();
                var stack = (JPanel) card.getComponent(0);
                stack.doLayout();
                var caption = (JLabel) stack.getComponent(stack.getComponentCount() - 1);
                int availableBottom = card.getHeight() - UIScale.scale(UiMetrics.SHADOW_DEPTH);
                int captionBottom = stack.getY() + caption.getY() + caption.getHeight();
                assertEquals(caption.getPreferredSize().height, caption.getHeight());
                assertTrue(availableBottom - captionBottom >= UIScale.scale(UiSpacing.SM));
            }
        });
    }

    @Test
    void open_enterAndSpace_invokeCardAction() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var activations = new AtomicInteger();
            var card = new StatCard("Jenis Barang", "com/bengkel/inventory/desktop/icons/products.svg",
                    UiColors.PRIMARY_SOFT, UiColors.PRIMARY, activations::incrementAndGet);

            for (int key : new int[]{KeyEvent.VK_ENTER, KeyEvent.VK_SPACE}) {
                Object actionKey = card.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke(key, 0));
                card.getActionMap().get(actionKey).actionPerformed(new ActionEvent(card, ActionEvent.ACTION_PERFORMED, "open"));
            }
            assertEquals(2, activations.get());
        });
    }
}
