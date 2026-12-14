package com.bengkel.inventory.desktop.util;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.ui.component.ScrimDialog;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Frame;

public final class MessageDialog {

    private MessageDialog() {
    }

    public static void error(Component parent, String message) {
        show(parent, "Periksa kembali", message, UiColors.DANGER);
    }

    public static void error(Component parent, ApiException exception) {
        String message = switch (exception.code()) {
            case "TIMEOUT" -> "Server tidak merespons. Periksa koneksi lalu coba lagi.";
            case "CONNECTION_FAILED" -> "Tidak dapat terhubung ke server. Pastikan aplikasi server berjalan.";
            case "UNAUTHORIZED" -> "Sesi berakhir, silakan masuk kembali.";
            case "FORBIDDEN" -> "Anda tidak memiliki akses ke fitur ini.";
            default -> exception.getMessage();
        };
        show(parent, "Permintaan belum berhasil", message, UiColors.DANGER);
    }

    public static void info(Component parent, String message) {
        show(parent, "Informasi", message, UiColors.INFO);
    }

    private static void show(Component parent, String title, String message, java.awt.Color color) {
        Frame owner = javax.swing.JOptionPane.getFrameForComponent(parent);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(UiSpacing.MD, UiSpacing.MD));
        content.setBackground(UiColors.BG_SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 0, 0, 0, color),
                BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.LG, UiSpacing.LG)));
        JLabel text = new JLabel("<html><div style='width:360px'>" + escape(message) + "</div></html>");
        text.setFont(UiTypography.BODY);
        text.setForeground(UiColors.TEXT_PRIMARY);
        text.setVerticalAlignment(SwingConstants.TOP);
        content.add(text, BorderLayout.CENTER);
        javax.swing.JButton close = new javax.swing.JButton("Mengerti");
        close.addActionListener(event -> ScrimDialog.close(dialog));
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(close);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(close);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        ScrimDialog.show(dialog);
    }

    private static String escape(String value) {
        return value == null ? "Terjadi kesalahan." : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
