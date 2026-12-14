package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.util.UIScale;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public final class ConfirmDialog {

    private ConfirmDialog() {
    }

    public static boolean confirm(java.awt.Component parent, String title, String detail, String confirmLabel, boolean danger) {
        return confirm(parent, title, detail, confirmLabel, danger, null);
    }

    public static boolean confirmTyped(java.awt.Component parent, String title, String detail,
            String confirmLabel, String requiredText) {
        return confirm(parent, title, detail, confirmLabel, true, requiredText);
    }

    private static boolean confirm(java.awt.Component parent, String title, String detail, String confirmLabel,
            boolean danger, String requiredText) {
        java.awt.Window owner = SwingUtilities.getWindowAncestor(parent);
        if (parent instanceof java.awt.Window window) owner = window;
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        RoundedPanel content = new RoundedPanel(UiColors.BG_SURFACE, UiMetrics.DIALOG_RADIUS);
        content.setShadow(false);
        content.setLayout(new BorderLayout(UIScale.scale(UiSpacing.MD), UIScale.scale(UiSpacing.LG)));
        int padding = UIScale.scale(UiSpacing.LG);
        content.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        JLabel message = new JLabel("<html><div style='width:380px'>" + escape(detail) + "</div></html>");
        message.setFont(UiTypography.BODY);
        message.setForeground(UiColors.TEXT_SECONDARY);
        content.add(message, BorderLayout.CENTER);

        boolean[] confirmed = {false};
        JButton cancel = new JButton("Batal");
        JButton confirm = new JButton(confirmLabel);
        JTextField input = new JTextField();
        input.putClientProperty(FlatClientProperties.STYLE, "arc:" + UiMetrics.FORM_RADIUS);
        if (requiredText != null) {
            JPanel prompt = new JPanel(new BorderLayout(0, UiSpacing.SM));
            prompt.setOpaque(false);
            JLabel label = new JLabel("Ketik " + requiredText + " untuk melanjutkan.");
            label.setLabelFor(input);
            prompt.add(message, BorderLayout.NORTH);
            JPanel entry = new JPanel(new BorderLayout(0, UiSpacing.XS));
            entry.setOpaque(false);
            entry.add(label, BorderLayout.NORTH);
            entry.add(input, BorderLayout.CENTER);
            prompt.add(entry, BorderLayout.CENTER);
            content.add(prompt, BorderLayout.CENTER);
            confirm.setEnabled(false);
            input.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent event) { update(); }
                @Override public void removeUpdate(DocumentEvent event) { update(); }
                @Override public void changedUpdate(DocumentEvent event) { update(); }
                private void update() { confirm.setEnabled(requiredText.equals(input.getText())); }
            });
        }
        PillButton.style(confirm, danger ? "danger" : "primary");
        confirm.addActionListener(event -> {
            if (ScrimDialog.isClosing(dialog)) return;
            confirmed[0] = true;
            ScrimDialog.close(dialog);
        });
        cancel.addActionListener(event -> ScrimDialog.close(dialog));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiSpacing.SM, 0));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(confirm);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(danger ? cancel : confirm);
        InputMap inputMap = dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = dialog.getRootPane().getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
        actionMap.put("cancel", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                ScrimDialog.close(dialog);
            }
        });
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        if (danger) SwingUtilities.invokeLater((requiredText == null ? cancel : input)::requestFocusInWindow);
        ScrimDialog.show(dialog);
        return confirmed[0];
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
