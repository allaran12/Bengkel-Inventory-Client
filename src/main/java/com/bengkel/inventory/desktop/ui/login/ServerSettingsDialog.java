package com.bengkel.inventory.desktop.ui.login;

import com.bengkel.inventory.desktop.ui.component.ScrimDialog;
import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.ui.component.ServerSettingsPanel;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Frame;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

public final class ServerSettingsDialog extends JDialog {
    public ServerSettingsDialog(Frame owner, ClientConfig config, Consumer<ClientConfig> onSaved) {
        super(owner, "Koneksi Server", Dialog.ModalityType.APPLICATION_MODAL);
        ServerSettingsPanel settings = new ServerSettingsPanel(config, updated -> {
            ScrimDialog.close(this, () -> onSaved.accept(updated));
        });
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) {
                if (!settings.isSaving()) ScrimDialog.close(ServerSettingsDialog.this);
            }
        });
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(UiColors.BG_SURFACE);
        content.setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.LG, UiSpacing.LG));
        content.add(settings);
        setContentPane(content);
        getRootPane().setDefaultButton(settings.saveButton());
        getRootPane().registerKeyboardAction(event -> {
            if (!settings.isSaving()) ScrimDialog.close(ServerSettingsDialog.this);
        }, KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setLocationRelativeTo(owner);
    }
}
