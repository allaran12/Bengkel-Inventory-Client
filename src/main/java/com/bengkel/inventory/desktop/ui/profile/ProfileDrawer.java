package com.bengkel.inventory.desktop.ui.profile;

import com.bengkel.inventory.desktop.api.ApiClient;
import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.AuthApi;
import com.bengkel.inventory.desktop.api.BackupApi;
import com.bengkel.inventory.desktop.config.BackupHistory;
import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.BackupDto;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.RoundedPanel;
import com.bengkel.inventory.desktop.ui.component.ScrimDialog;
import com.bengkel.inventory.desktop.ui.component.LoadingOverlay;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.formdev.flatlaf.util.UIScale;
import com.bengkel.inventory.desktop.util.DateFormatter;
import com.bengkel.inventory.desktop.util.ImageUtil;
import com.bengkel.inventory.desktop.util.MessageDialog;
import com.bengkel.inventory.desktop.util.SwingTask;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.io.IOException;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.LayoutFocusTraversalPolicy;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

public final class ProfileDrawer extends JPanel {
    private static final String ICONS = "com/bengkel/inventory/desktop/icons/";
    private static final ZoneId JAKARTA = ZoneId.of("Asia/Jakarta");
    private static final Locale INDONESIAN = Locale.forLanguageTag("id-ID");
    private final Frame owner;
    private final BackupApi backups;
    private final URI server;
    private final BackupHistory history = new BackupHistory(ClientConfig.dataDirectory().resolve("backup-history.json"));
    private final JButton close = new JButton("×");
    private final JButton create = action("Simpan Cadangan", UiColors.PRIMARY);
    private final JButton signOut = action("Keluar", UiColors.DANGER);
    private final JTextField filename = new JTextField(17);
    private final JPanel recent = stack();
    private final boolean admin;
    private final boolean canRestore;
    private final Runnable onRestored;
    private boolean historyLoaded;
    private boolean backingUp;

    public ProfileDrawer(Frame owner, AuthApi.LoginData login, ApiClient apiClient, Runnable onClose,
            Runnable onLogout, Runnable onRestored) {
        super(new BorderLayout(UiSpacing.MD, UiSpacing.MD));
        this.owner = owner;
        this.onRestored = onRestored;
        this.backups = new BackupApi(apiClient);
        this.server = apiClient.config().baseUri();
        this.canRestore = "OWNER".equalsIgnoreCase(login.namaRole());
        this.admin = canRestore || "ADMIN".equalsIgnoreCase(login.namaRole());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.LG + UiSpacing.DRAWER_SHADOW_WIDTH,
                UiSpacing.MD, UiSpacing.LG));
        setFocusCycleRoot(true);
        setFocusTraversalPolicy(new LayoutFocusTraversalPolicy());

        close.setText("");
        close.setIcon(new FlatSVGIcon(ICONS + "close.svg", UiSpacing.ICON_SIZE, UiSpacing.ICON_SIZE)
                .setColorFilter(new FlatSVGIcon.ColorFilter(ignored -> UiColors.PRIMARY)));
        PillButton.style(close, "link");
        close.setToolTipText("Tutup profil (Esc)");
        close.getAccessibleContext().setAccessibleName("Tutup profil");
        close.addActionListener(event -> onClose.run());
        JPanel header = new JPanel(new BorderLayout(UiSpacing.SM, 0));
        header.setOpaque(false);
        header.add(heading("Profil"), BorderLayout.WEST);
        header.add(close, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel body = stack();
        addLeft(body, identity(login));
        if (admin) {
            body.add(Box.createVerticalStrut(UiSpacing.MD));
            addLeft(body, backupCard());
        }

        JPanel viewport = new DrawerViewport();
        viewport.add(body, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(viewport, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        TableStyle.scrollPane(scroll);
        scroll.getVerticalScrollBar().setUnitIncrement(UiSpacing.MD);
        enableFocusScroll(body);
        add(scroll, BorderLayout.CENTER);

        signOut.setIcon(new FlatSVGIcon(ICONS + "logout.svg", UiSpacing.ICON_SIZE, UiSpacing.ICON_SIZE)
                .setColorFilter(new FlatSVGIcon.ColorFilter(ignored -> UiColors.ON_PRIMARY)));
        signOut.addActionListener(event -> onLogout.run());
        add(signOut, BorderLayout.SOUTH);
    }

    public void onOpened() {
        close.requestFocusInWindow();
        if (!admin || historyLoaded) return;
        historyLoaded = true;
        create.setEnabled(false);
        new SwingTask<>(() -> history.load(server), this::showHistory,
                error -> setHistoryMessage("Riwayat cadangan lokal tidak dapat dibaca."),
                () -> create.setEnabled(true)).execute();
    }

    public void setLogoutEnabled(boolean enabled) {
        signOut.setEnabled(enabled);
    }

    private JPanel identity(AuthApi.LoginData login) {
        JPanel identity = new JPanel(new BorderLayout(UiSpacing.MD, 0));
        identity.setOpaque(false);
        identity.add(new JLabel(ImageUtil.avatar(login.username(), UiSpacing.PROFILE_DRAWER_AVATAR_SIZE)), BorderLayout.WEST);
        JPanel name = new JPanel(new BorderLayout());
        name.setOpaque(false);
        JPanel labels = stack();
        addLeft(labels, heading(login.username()));
        labels.add(Box.createVerticalStrut(UiSpacing.XS));
        addLeft(labels, note(login.namaRole()));
        name.add(labels, BorderLayout.CENTER);
        identity.add(name, BorderLayout.CENTER);
        return identity;
    }

    private JPanel backupCard() {
        RoundedPanel card = card();
        addLeft(card, heading("Cadangkan & Pulihkan Data"));
        card.add(Box.createVerticalStrut(UiSpacing.SM));
        addLeft(card, note("Simpan salinan seluruh data. Disarankan setiap hari kerja."));
        card.add(Box.createVerticalStrut(UiSpacing.SM));
        create.addActionListener(event -> createBackup());
        create.setMaximumSize(new Dimension(Integer.MAX_VALUE, create.getPreferredSize().height));
        addLeft(card, create);
        card.add(Box.createVerticalStrut(UiSpacing.MD));
        addLeft(card, heading("Cadangan terakhir dari komputer ini"));
        card.add(Box.createVerticalStrut(UiSpacing.SM));
        setHistoryMessage("Memuat riwayat cadangan…");
        addLeft(card, recent);
        card.add(Box.createVerticalStrut(UiSpacing.MD));

        addLeft(card, heading("Pulihkan Data"));
        card.add(Box.createVerticalStrut(UiSpacing.SM));
        RoundedPanel warning = new RoundedPanel(UiColors.LOW_STOCK_BG, UiMetrics.FORM_RADIUS);
        warning.setOutline(UiColors.LOW_STOCK_BG);
        warning.setShadow(false);
        warning.setLayout(new BorderLayout());
        warning.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM));
        JLabel warningText = note("Data saat ini akan diganti saat pemulihan dijalankan. Minta pengguna lain menghentikan transaksi selama pemulihan.");
        warningText.setForeground(UiColors.LOW_STOCK);
        warning.add(warningText);
        addLeft(card, warning);
        card.add(Box.createVerticalStrut(UiSpacing.SM));
        JLabel label = new JLabel("Nama file cadangan");
        label.setLabelFor(filename);
        addLeft(card, label);
        card.add(Box.createVerticalStrut(UiSpacing.XS));
        filename.setMaximumSize(new Dimension(Integer.MAX_VALUE, UIScale.scale(UiSpacing.BUTTON_HEIGHT)));
        filename.setPreferredSize(new Dimension(filename.getPreferredSize().width, UIScale.scale(UiSpacing.BUTTON_HEIGHT)));
        filename.putClientProperty("JTextField.placeholderText", "Pilih dari riwayat atau ketik nama file");
        addLeft(card, filename);
        card.add(Box.createVerticalStrut(UiSpacing.SM));
        JButton restore = action("Pulihkan Data", UiColors.DANGER);
        restore.addActionListener(event -> restore());
        restore.setMaximumSize(new Dimension(Integer.MAX_VALUE, restore.getPreferredSize().height));
        if (canRestore) addLeft(card, restore);
        return card;
    }

    private void createBackup() {
        if (backingUp) return;
        backingUp = true;
        create.setEnabled(false);
        create.setText("Menyimpan cadangan…");
        var spinner = new com.bengkel.inventory.desktop.ui.component.MotionSpinner();
        create.setIcon(spinner);
        spinner.start(create);
        new SwingTask<>(() -> {
            BackupDto backup = backups.create();
            try {
                return new BackupResult(backup, history.remember(server, backup));
            } catch (IOException exception) {
                System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING, "Riwayat cadangan gagal disimpan", exception);
                return new BackupResult(backup, null);
            }
        }, result -> {
            if (result.history() != null) showHistory(result.history());
            if (owner instanceof javax.swing.JFrame frame && owner.isDisplayable()) {
                com.bengkel.inventory.desktop.ui.component.Toast.show(frame.getLayeredPane(),
                        "Cadangan berhasil dibuat. " + result.backup().filename()
                        + (result.history() == null ? " · Riwayat lokal gagal disimpan." : ""),
                        com.bengkel.inventory.desktop.ui.component.Toast.Type.SUCCESS);
            }
        }, error -> {
            if (owner.isDisplayable()) MessageDialog.error(owner,
                    error instanceof ApiException apiError ? apiError.getMessage() : "Cadangan gagal dibuat.");
        }, () -> {
            spinner.stop();
            create.setIcon(null);
            create.setText("Simpan Cadangan");
            create.setEnabled(true);
            backingUp = false;
        }).execute();
    }

    private void restore() {
        if (backingUp) return;
        String selected = filename.getText().strip();
        if (!BackupDto.isValidFilename(selected)) {
            MessageDialog.error(owner, "Pilih cadangan atau masukkan nama file bengkel_inventory_yyyyMMdd_HHmmss.sql.");
            filename.requestFocusInWindow();
            return;
        }
        if (!ConfirmDialog.confirm(owner, "Pulihkan data?", "Data saat ini akan diganti dengan isi " + selected
                + ". Cadangan pengaman akan dibuat sebelum pemulihan.", "Lanjutkan", true)) return;
        if (!ConfirmDialog.confirmTyped(owner, "Konfirmasi pemulihan",
                "Pulihkan data dari " + selected + "?", "Pulihkan Data", "PULIHKAN")) return;
        runOperation(() -> backups.restore(selected), result -> {
            onRestored.run();
            MessageDialog.info(owner, "Data berhasil dipulihkan dari " + result.filename() + ".");
        });
    }

    private <T> void runOperation(Callable<T> operation, Consumer<T> onSuccess) {
        JDialog progress = new JDialog(owner, "Pemulihan data", Dialog.ModalityType.APPLICATION_MODAL);
        progress.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        progress.setContentPane(new LoadingOverlay("Memulihkan data…"));
        progress.pack();
        progress.setLocationRelativeTo(owner);
        Runnable[] result = {() -> { }};
        new SwingTask<>(operation, restored -> {
            result[0] = () -> onSuccess.accept(restored);
            ScrimDialog.close(progress);
        }, error -> {
            result[0] = () -> showRestoreError(error);
            ScrimDialog.close(progress);
        }, () -> { }).execute();
        ScrimDialog.show(progress);
        if (owner.isDisplayable()) result[0].run();
    }

    private void showRestoreError(Throwable error) {
        if (error instanceof ApiException apiError) {
            if (apiError.status() == 401) return;
            if ("TIMEOUT".equals(apiError.code())) {
                MessageDialog.error(owner, "Server belum memberikan hasil. Periksa log server sebelum mengulang proses.");
            } else {
                MessageDialog.error(owner, apiError);
            }
        } else {
            MessageDialog.error(owner, "Proses gagal. Periksa koneksi server.");
        }
    }

    private void showHistory(List<BackupDto> backups) {
        if (backups.isEmpty()) {
            setHistoryMessage("Belum ada cadangan dari komputer ini.");
            return;
        }
        recent.removeAll();
        for (BackupDto backup : backups) {
            if (recent.getComponentCount() > 0) recent.add(Box.createVerticalStrut(UiSpacing.XS));
            var localDate = LocalDateTime.ofInstant(backup.createdAt(), JAKARTA).toLocalDate();
            JButton row = new JButton("<html><b>Salinan Data " + DateFormatter.display(localDate)
                    + "</b><br>" + description(backup) + "</html>");
            row.setToolTipText(backup.filename());
            row.setFont(UiTypography.SMALL);
            row.setHorizontalAlignment(SwingConstants.LEFT);
            row.setBackground(UiColors.BG_APP);
            row.putClientProperty("JButton.buttonType", "roundRect");
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            row.getAccessibleContext().setAccessibleName("Pilih cadangan " + backup.filename());
            row.addActionListener(event -> {
                filename.setText(backup.filename());
                filename.requestFocusInWindow();
            });
            enableFocusScroll(row);
            addLeft(recent, row);
        }
        recent.revalidate();
        recent.repaint();
    }

    private void setHistoryMessage(String message) {
        recent.removeAll();
        addLeft(recent, note(message));
        recent.revalidate();
        recent.repaint();
    }

    private void enableFocusScroll(JComponent component) {
        if (component.isFocusable()) component.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent event) {
                component.scrollRectToVisible(new Rectangle(0, 0, component.getWidth(), component.getHeight()));
            }
        });
        for (var child : component.getComponents()) {
            if (child instanceof JComponent nested) enableFocusScroll(nested);
        }
    }

    private static String description(BackupDto backup) {
        long size = backup.sizeBytes();
        String readable = size >= 1048576 ? String.format(INDONESIAN, "%.1f MB", size / 1048576.0)
                : size >= 1024 ? String.format(INDONESIAN, "%.1f KB", size / 1024.0) : size + " B";
        var date = LocalDateTime.ofInstant(backup.createdAt(), JAKARTA);
        return readable + " · " + DateFormatter.display(date.toLocalDate()) + ", "
                + date.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) + " WIB";
    }

    private static JButton action(String title, Color background) {
        JButton button = new JButton(title);
        button.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        PillButton.style(button, UiColors.DANGER.equals(background) ? "danger" : "primary");
        return button;
    }

    private static JLabel heading(String text) {
        JLabel label = new JLabel();
        label.putClientProperty("html.disable", true);
        label.setText(text);
        label.setFont(UiTypography.SECTION_TITLE);
        label.setForeground(UiColors.TEXT_PRIMARY);
        return label;
    }

    private static JLabel note(String text) {
        JLabel label = new JLabel("<html><div style='width:195px'>" + text + "</div></html>");
        label.setFont(UiTypography.SMALL);
        label.setForeground(UiColors.TEXT_SECONDARY);
        return label;
    }

    private static RoundedPanel card() {
        RoundedPanel panel = new RoundedPanel();
        panel.setShadow(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.MD, UiSpacing.MD, UiSpacing.MD));
        return panel;
    }

    private static JPanel stack() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        return panel;
    }

    private static void addLeft(JPanel panel, JComponent child) {
        child.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(child);
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int shadow = UIScale.scale(UiSpacing.DRAWER_SHADOW_WIDTH);
        int arc = UIScale.scale(UiMetrics.DIALOG_RADIUS);
        g.setColor(UiColors.SHADOW);
        g.fillRoundRect(shadow / 2, 0, getWidth() + arc, getHeight(), arc, arc);
        g.setColor(UiColors.BG_APP);
        g.fillRoundRect(shadow, 0, getWidth() + arc, getHeight(), arc, arc);
        g.dispose();
    }

    private record BackupResult(BackupDto backup, List<BackupDto> history) { }

    private static final class DrawerViewport extends JPanel implements Scrollable {
        private DrawerViewport() {
            super(new BorderLayout());
            setOpaque(false);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return UiSpacing.MD;
        }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height;
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
