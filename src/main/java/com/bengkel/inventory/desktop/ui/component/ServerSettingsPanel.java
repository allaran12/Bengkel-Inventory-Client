package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.util.MessageDialog;
import com.bengkel.inventory.desktop.util.SwingTask;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.net.URI;
import java.time.Duration;
import java.util.function.Consumer;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

public final class ServerSettingsPanel extends JPanel {
    private final JTextField address = new JTextField(19);
    private final JTextField connection = new JTextField(4);
    private final JTextField request = new JTextField(4);
    private final JTextField longRequest = new JTextField(4);
    private final JButton save = new JButton("Simpan");
    private final JLabel status = new JLabel();
    private boolean saving;
    private final boolean animationEnabled;

    public ServerSettingsPanel(ClientConfig config, Consumer<ClientConfig> onSaved) {
        animationEnabled = config.animationEnabled();
        setOpaque(false);
        setLayout(new BorderLayout(0, UiSpacing.SM));
        address.setText(config.baseUri().toString());
        connection.setText(Long.toString(config.connectTimeout().toSeconds()));
        request.setText(Long.toString(config.requestTimeout().toSeconds()));
        longRequest.setText(Long.toString(config.reportTimeout().toSeconds()));

        JPanel durations = new JPanel(new GridLayout(1, 2, UiSpacing.SM, 0));
        durations.setOpaque(false);
        durations.add(field("Koneksi (detik)", connection));
        durations.add(field("Permintaan (detik)", request));
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, UiSpacing.SM));
        fields.setOpaque(false);
        fields.add(field("Alamat server", address));
        fields.add(durations);
        fields.add(field("Laporan, cadangan, pemulihan (detik)", longRequest));
        add(fields, BorderLayout.CENTER);

        save.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        PillButton.style(save, "primary");
        save.putClientProperty("JButton.buttonType", "roundRect");
        save.addActionListener(event -> save(onSaved));
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        status.setForeground(UiColors.SUCCESS);
        actions.add(status, BorderLayout.WEST);
        actions.add(save, BorderLayout.EAST);
        add(actions, BorderLayout.SOUTH);
    }

    public JButton saveButton() {
        return save;
    }

    public boolean isSaving() {
        return saving;
    }

    private JPanel field(String title, JTextField input) {
        JPanel field = new JPanel();
        field.setOpaque(false);
        field.setLayout(new BoxLayout(field, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(title);
        label.setFont(UiTypography.SMALL);
        label.setForeground(UiColors.TEXT_SECONDARY);
        label.setLabelFor(input);
        label.setAlignmentX(LEFT_ALIGNMENT);
        input.setAlignmentX(LEFT_ALIGNMENT);
        input.setPreferredSize(new Dimension(input.getPreferredSize().width, UiSpacing.XL));
        field.add(label);
        field.add(input);
        return field;
    }

    private void save(Consumer<ClientConfig> onSaved) {
        if (saving) return;
        ClientConfig updated;
        try {
            updated = new ClientConfig(URI.create(address.getText().strip()),
                    seconds(connection), seconds(request), seconds(longRequest), animationEnabled);
        } catch (IllegalArgumentException exception) {
            MessageDialog.error(this, "Isi alamat HTTP atau HTTPS yang valid dan batas waktu dalam detik positif.");
            return;
        }
        status.setText("");
        setSaving(true);
        new SwingTask<>(() -> {
            updated.save();
            return updated;
        }, saved -> {
            status.setText("Tersimpan");
            onSaved.accept(saved);
        }, error -> MessageDialog.error(this, "Pengaturan koneksi gagal disimpan. Periksa akses ke folder data aplikasi."),
                () -> setSaving(false)).execute();
    }

    private static Duration seconds(JTextField field) {
        return Duration.ofSeconds(Integer.parseInt(field.getText().strip()));
    }

    private void setSaving(boolean busy) {
        saving = busy;
        save.setText(busy ? "Menyimpan…" : "Simpan");
        for (var component : new javax.swing.JComponent[]{address, connection, request, longRequest, save}) {
            component.setEnabled(!busy);
        }
    }
}
