package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

public final class TransactionLayout {
    private TransactionLayout() { }

    public static JPanel items(JTable table) {
        int height = UIScale.scale(UiSpacing.PURCHASE_TABLE_HEIGHT);
        var layout = new CardLayout();
        var cards = new JPanel(layout);
        cards.setOpaque(false);
        cards.setPreferredSize(new Dimension(0, height));
        cards.setMinimumSize(new Dimension(0, UIScale.scale(88)));
        var scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.CARD_BORDER));
        cards.add(scroll, "rows");
        var empty = new JPanel(new GridBagLayout());
        empty.setBackground(UiColors.SURFACE_HOVER);
        var caption = new JLabel("Belum ada barang di daftar");
        caption.setFont(UiTypography.BODY);
        caption.setForeground(UiColors.TEXT_SECONDARY);
        empty.add(caption);
        cards.add(empty, "empty");
        Runnable show = () -> layout.show(cards, table.getRowCount() == 0 ? "empty" : "rows");
        table.getModel().addTableModelListener(event -> show.run());
        show.run();
        return cards;
    }

    public static JPanel footer(JLabel caption, JLabel amount, JLabel profit, JLabel message,
                                JButton cancel, JButton save) {
        int padding = UIScale.scale(UiSpacing.MD);
        var footer = new RoundedPanel();
        footer.setShadow(false);
        footer.setBorder(BorderFactory.createEmptyBorder(UIScale.scale(UiSpacing.SM), padding,
                UIScale.scale(UiSpacing.SM), padding));
        footer.setLayout(new BorderLayout(padding, UIScale.scale(UiSpacing.XS)));
        var totals = new JPanel();
        totals.setLayout(new BoxLayout(totals, BoxLayout.Y_AXIS));
        totals.setOpaque(false);
        caption.setFont(UiTypography.SIDEBAR_CAPTION);
        caption.setForeground(UiColors.TEXT_SECONDARY);
        amount.setFont(UiTypography.TOTAL);
        amount.setForeground(UiColors.PRIMARY);
        totals.add(caption);
        totals.add(amount);
        if (profit != null) {
            profit.setFont(UiTypography.BUTTON_SMALL);
            profit.setForeground(UiColors.SUCCESS);
            totals.add(profit);
        }
        var buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, UIScale.scale(UiSpacing.SM), 0));
        buttons.setOpaque(false);
        PillButton.style(cancel, "secondary");
        buttons.add(cancel);
        buttons.add(save);
        footer.add(totals, BorderLayout.WEST);
        var aligned = new JPanel(new GridBagLayout());
        aligned.setOpaque(false);
        aligned.add(buttons);
        footer.add(aligned, BorderLayout.EAST);
        if (message != null) footer.add(message, BorderLayout.SOUTH);
        return footer;
    }
}
