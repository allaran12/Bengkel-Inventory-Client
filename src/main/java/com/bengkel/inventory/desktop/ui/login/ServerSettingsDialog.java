package com.bengkel.inventory.desktop.ui.login;

import com.bengkel.inventory.desktop.api.ApiClient;
import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.util.MessageDialog;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class ServerSettingsDialog extends JDialog {

    private final JTextField baseUrl = new JTextField();
    private final JTextField connectTimeout = new JTextField();
    private final JTextField requestTimeout = new JTextField();
    private final JTextField reportTimeout = new JTextField();
    private ClientConfig savedConfig;

    public ServerSettingsDialog(java.awt.Frame owner, ClientConfig config, ApiClient apiClient) {
        super(owner, "Koneksi Server", Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        baseUrl.setText(config.baseUri().toString());
        connectTimeout.setText(Long.toString(config.connectTimeout().toSeconds()));
        requestTimeout.setText(Long.toString(config.requestTimeout().toSeconds()));
        reportTimeout.setText(Long.toString(config.reportTimeout().toSeconds()));

        JPanel fields = new JPanel(new GridLayout(0, 2, UiSpacing.MD, UiSpacing.SM));
        fields.setOpaque(false);
        addField(fields, "Alamat server", baseUrl);
        addField(fields, "Batas koneksi (detik)", connectTimeout);
        addField(fields, "Batas permintaan (detik)", requestTimeout);
        addField(fields, "Batas laporan (detik)", reportTimeout);

        JButton cancel = new JButton("Batal");
        JButton save = new JButton("Simpan");
        cancel.addActionListener(event -> dispose());
        save.addActionListener(event -> save(config, apiClient));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiSpacing.SM, 0));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(save);
        JPanel content = new JPanel(new BorderLayout(UiSpacing.MD, UiSpacing.LG));
        content.setBackground(UiColors.BG_SURFACE);
        content.setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.LG, UiSpacing.LG));
        content.add(fields, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(save);
        setMinimumSize(new java.awt.Dimension(520, 280));
        pack();
        setLocationRelativeTo(owner);
    }

    public ClientConfig savedConfig() {
        return savedConfig;
    }

    private void addField(JPanel fields, String label, JTextField field) {
        JLabel labelComponent = new JLabel(label);
        labelComponent.setFont(UiTypography.BODY);
        fields.add(labelComponent);
        fields.add(field);
    }

    private void save(ClientConfig current, ApiClient apiClient) {
        try {
            ClientConfig updated = new ClientConfig(URI.create(baseUrl.getText().trim()),
                    Duration.ofSeconds(Long.parseLong(connectTimeout.getText().trim())),
                    Duration.ofSeconds(Long.parseLong(requestTimeout.getText().trim())),
                    Duration.ofSeconds(Long.parseLong(reportTimeout.getText().trim())));
            updated.save();
            apiClient.updateConfig(updated);
            savedConfig = updated;
            dispose();
        } catch (IllegalArgumentException | IOException exception) {
            MessageDialog.error(this, "Alamat server dan batas waktu harus diisi dengan nilai yang valid.");
        }
    }
}
