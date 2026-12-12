package com.bengkel.inventory.desktop.ui.dashboard;

import com.bengkel.inventory.desktop.api.DashboardApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.DashboardSummaryDto;
import com.bengkel.inventory.desktop.dto.LowStockItemDto;
import com.bengkel.inventory.desktop.dto.RecentTransactionDto;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.BadgeCellRenderer;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.IconBadge;
import com.bengkel.inventory.desktop.ui.component.RoundedPanel;
import com.bengkel.inventory.desktop.ui.component.SegmentedControl;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.util.DateFormatter;
import com.bengkel.inventory.desktop.util.MoneyFormatter;
import com.bengkel.inventory.desktop.util.SwingTask;
import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.Locale;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

public final class DashboardPanel extends BasePagePanel {

    private static final int PREVIEW_ROWS = 5;

    private final DashboardApi dashboardApi;
    private final Consumer<String> navigate;
    private final Consumer<LowStockItemDto> recordPurchase;
    private final Consumer<Boolean> onConnectivity;
    private final JPanel content = new JPanel(new BorderLayout(UiSpacing.MD, UiSpacing.MD));
    private JScrollPane dashboardScroller;
    private final JLabel rangeLabel = new JLabel();
    private final JButton refreshButton = new JButton();
    private final JPanel cardsPanel = new JPanel(new GridLayout(2, 3, UiSpacing.MD, UiSpacing.MD));
    private final JPanel tablesPanel = new JPanel(new GridBagLayout());
    private DashboardSummaryDto summary;
    private LocalDate startDate;
    private LocalDate endDate;
    private final SegmentedControl periodControl = new SegmentedControl();

    public DashboardPanel(DashboardApi dashboardApi) {
        this(dashboardApi, page -> { });
    }

    public DashboardPanel(DashboardApi dashboardApi, Consumer<String> navigate) {
        this(dashboardApi, navigate, item -> navigate.accept("Pembelian"));
    }

    public DashboardPanel(DashboardApi dashboardApi, Consumer<String> navigate,
            Consumer<LowStockItemDto> recordPurchase) {
        this(dashboardApi, navigate, recordPurchase, connected -> { });
    }

    public DashboardPanel(DashboardApi dashboardApi, Consumer<String> navigate,
            Consumer<LowStockItemDto> recordPurchase, Consumer<Boolean> onConnectivity) {
        super("", "");
        this.dashboardApi = dashboardApi;
        this.navigate = navigate;
        this.recordPurchase = recordPurchase;
        this.onConnectivity = onConnectivity;
        LocalDate today = LocalDate.now();
        startDate = today.withDayOfMonth(1);
        endDate = today.withDayOfMonth(today.lengthOfMonth());
        initUi();
    }

    private void initUi() {
        JPanel filter = new JPanel(new BorderLayout(UiSpacing.MD, 0));
        filter.setOpaque(false);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        controls.setOpaque(false);
        periodControl.addOption("Hari ini", false, () -> choosePeriod(Period.TODAY));
        periodControl.addOption("7 hari", false, () -> choosePeriod(Period.WEEK));
        periodControl.addOption("Bulan ini", true, () -> choosePeriod(Period.MONTH));
        periodControl.addOption("Pilih tanggal", false, () -> choosePeriod(Period.CUSTOM));
        controls.add(periodControl);
        rangeLabel.setFont(UiTypography.SMALL);
        rangeLabel.setForeground(UiColors.TEXT_SECONDARY);
        controls.add(Box.createHorizontalStrut(UiSpacing.MD));
        controls.add(rangeLabel);
        filter.add(controls, BorderLayout.WEST);

        refreshButton.setFont(UiTypography.BODY);
        refreshButton.setForeground(UiColors.PRIMARY);
        refreshButton.setIcon(new com.formdev.flatlaf.extras.FlatSVGIcon(
                "com/bengkel/inventory/desktop/icons/refresh.svg", UiSpacing.ICON_SIZE, UiSpacing.ICON_SIZE)
                .setColorFilter(new com.formdev.flatlaf.extras.FlatSVGIcon.ColorFilter(ignored -> UiColors.PRIMARY)));
        refreshButton.setBorder(BorderFactory.createEmptyBorder(UiSpacing.XS, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM));
        refreshButton.setContentAreaFilled(false);
        refreshButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refreshButton.setToolTipText("Muat ulang");
        refreshButton.getAccessibleContext().setAccessibleName("Muat ulang dashboard");
        refreshButton.addActionListener(event -> loadData());
        filter.add(refreshButton, BorderLayout.EAST);
        setFilter(filter);

        content.setOpaque(false);
        cardsPanel.setOpaque(false);
        tablesPanel.setOpaque(false);
        content.add(cardsPanel, BorderLayout.NORTH);
        content.add(tablesPanel, BorderLayout.CENTER);
        dashboardScroller = new JScrollPane(content);
        dashboardScroller.setBorder(null);
        dashboardScroller.setOpaque(false);
        dashboardScroller.getViewport().setOpaque(false);
        dashboardScroller.getVerticalScrollBar().setUnitIncrement(UiSpacing.MD);
        dashboardScroller.getVerticalScrollBar().setPreferredSize(new Dimension(UiSpacing.SIDEBAR_SCROLLBAR_WIDTH, 0));
        setContent(dashboardScroller);
        updateRangeLabel();
    }

    private void choosePeriod(Period period) {
        LocalDate today = LocalDate.now();
        switch (period) {
            case TODAY -> { startDate = today; endDate = today; }
            case WEEK -> { startDate = today.minusDays(6); endDate = today; }
            case MONTH -> { startDate = today.withDayOfMonth(1); endDate = today.withDayOfMonth(today.lengthOfMonth()); }
            case CUSTOM -> {
                if (!chooseCustomPeriod()) return;
            }
        }
        updateRangeLabel();
        loadData();
    }

    private boolean chooseCustomPeriod() {
        DatePickerSettings fromSettings = datePickerSettings();
        DatePickerSettings toSettings = datePickerSettings();
        DatePicker from = new DatePicker(fromSettings);
        DatePicker to = new DatePicker(toSettings);
        from.setDate(startDate);
        to.setDate(endDate);
        styleDatePicker(from);
        styleDatePicker(to);

        JPanel range = new JPanel(new GridLayout(1, 2, UiSpacing.MD, 0));
        range.setOpaque(false);
        range.add(datePickerBox("Dari tanggal", from));
        range.add(datePickerBox("Sampai tanggal", to));
        int result = JOptionPane.showConfirmDialog(this, range, "Pilih rentang tanggal",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return false;
        LocalDate selectedStart = from.getDate();
        LocalDate selectedEnd = to.getDate();
        if (selectedStart == null || selectedEnd == null || selectedEnd.isBefore(selectedStart)) {
            JOptionPane.showMessageDialog(this, "Pilih rentang tanggal yang valid.",
                    "Tanggal tidak valid", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        startDate = selectedStart;
        endDate = selectedEnd;
        return true;
    }

    private static DatePickerSettings datePickerSettings() {
        DatePickerSettings settings = new DatePickerSettings();
        settings.setLocale(Locale.forLanguageTag("id-ID"));
        settings.setAllowKeyboardEditing(false);
        return settings;
    }

    private static RoundedPanel datePickerBox(String label, DatePicker picker) {
        RoundedPanel box = new RoundedPanel();
        box.setLayout(new BorderLayout(UiSpacing.SM, UiSpacing.SM));
        box.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.MD, UiSpacing.MD, UiSpacing.MD));
        JLabel title = new JLabel(label);
        title.setFont(UiTypography.SMALL);
        title.setForeground(UiColors.TEXT_SECONDARY);
        box.add(title, BorderLayout.NORTH);
        box.add(picker, BorderLayout.CENTER);
        return box;
    }

    private static void styleDatePicker(DatePicker picker) {
        picker.getComponentDateTextField().setFont(UiTypography.BODY);
        picker.getComponentDateTextField().setPreferredSize(new Dimension(160, UiSpacing.INPUT_HEIGHT));
    }

    private void updateRangeLabel() {
        rangeLabel.setText(DateFormatter.format(startDate) + " – " + DateFormatter.format(endDate));
    }

    private void loadData() {
        refreshButton.setEnabled(false);
        new SwingTask<>(
                () -> dashboardApi.getSummary(Optional.of(startDate), Optional.of(endDate)),
                result -> { onConnectivity.accept(true); summary = result; setContent(dashboardScroller); render(); },
                error -> {
                    onConnectivity.accept(false);
                    setContent(new com.bengkel.inventory.desktop.ui.component.ErrorStatePanel(
                            "Gagal memuat dashboard: " + error.getMessage(), this::loadData));
                },
                () -> refreshButton.setEnabled(true)
        ).execute();
    }

    private void render() {
        if (summary == null) return;
        cardsPanel.removeAll();
        cardsPanel.add(statCard("Jenis Barang", String.valueOf(summary.totalJenisBarang()), "Barang aktif", "products.svg", UiColors.PRIMARY_SOFT, UiColors.PRIMARY, "Data Barang"));
        cardsPanel.add(statCard("Stok Rendah", String.valueOf(summary.jumlahStokRendah()), summary.jumlahStokRendah() == 0 ? "Semua aman" : "Perlu diperiksa", "adjustment.svg", UiColors.LOW_STOCK_BG, UiColors.LOW_STOCK, "Data Barang"));
        cardsPanel.add(statCard("Stok Habis", String.valueOf(summary.jumlahStokHabis()), summary.jumlahStokHabis() == 0 ? "Semua aman" : "Segera isi ulang", "stock.svg", UiColors.DANGER_BG, UiColors.DANGER, "Data Barang"));
        cardsPanel.add(statCard("Total Pembelian", MoneyFormatter.format(summary.nilaiPembelian()), "Pada periode ini", "purchase.svg", UiColors.PRIMARY_SOFT, UiColors.PRIMARY, "Pembelian"));
        cardsPanel.add(statCard("Total Penjualan", MoneyFormatter.format(summary.nilaiPenjualan()), "Pada periode ini", "sale.svg", UiColors.PRIMARY_SOFT, UiColors.PRIMARY, "Penjualan"));
        cardsPanel.add(statCard("Estimasi Keuntungan", MoneyFormatter.format(summary.keuntungan()), "Berdasarkan transaksi", "report.svg", UiColors.SUCCESS_BG, UiColors.SUCCESS, "Laporan"));
        renderTables();
        cardsPanel.revalidate(); cardsPanel.repaint();
    }

    private JPanel statCard(String title, String value, String caption, String icon, Color badgeBackground,
            Color accent, String targetPage) {
        RoundedPanel card = new RoundedPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(UiSpacing.DASHBOARD_CARD_PADDING, UiSpacing.DASHBOARD_CARD_PADDING,
                UiSpacing.DASHBOARD_CARD_PADDING, UiSpacing.DASHBOARD_CARD_PADDING));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        IconBadge badge = new IconBadge("com/bengkel/inventory/desktop/icons/" + icon,
                UiSpacing.DASHBOARD_ICON_SIZE, UiSpacing.DASHBOARD_ICON_BADGE_SIZE, UiSpacing.BUTTON_RADIUS,
                badgeBackground, accent);
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel label = new JLabel(title);
        label.setFont(UiTypography.SMALL); label.setForeground(UiColors.TEXT_SECONDARY);
        JPanel heading = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        heading.setOpaque(false);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, UiSpacing.DASHBOARD_ICON_BADGE_SIZE));
        heading.add(badge);
        heading.add(Box.createHorizontalStrut(UiSpacing.SM));
        heading.add(label);
        JLabel amount = new JLabel(value);
        amount.setFont(UiTypography.STAT); amount.setForeground((title.equals("Stok Rendah") && summary.jumlahStokRendah() > 0)
                || (title.equals("Stok Habis") && summary.jumlahStokHabis() > 0) ? accent : UiColors.TEXT_PRIMARY);
        if ((title.equals("Stok Rendah") && summary.jumlahStokRendah() == 0)
                || (title.equals("Stok Habis") && summary.jumlahStokHabis() == 0)) amount.setForeground(UiColors.TEXT_DISABLED);
        amount.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel detail = new JLabel(caption);
        detail.setFont(UiTypography.SMALL); detail.setForeground(UiColors.TEXT_SECONDARY);
        detail.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(heading); card.add(Box.createVerticalStrut(UiSpacing.XS)); card.add(amount); card.add(detail);
        card.setPreferredSize(new Dimension(0, UiSpacing.DASHBOARD_CARD_HEIGHT));
        card.setToolTipText(title.equals("Estimasi Keuntungan") ? "Penjualan dikurangi harga modal saat transaksi" : title);
        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) { navigate.accept(targetPage); }
            @Override public void mouseEntered(java.awt.event.MouseEvent event) { card.setSurface(UiColors.SURFACE_HOVER); }
            @Override public void mouseExited(java.awt.event.MouseEvent event) { card.setSurface(UiColors.BG_SURFACE); }
        });
        return card;
    }

    private void renderTables() {
        tablesPanel.removeAll();
        List<LowStockItemDto> lowStock = summary.barangPerluDibeli() == null ? List.of() : summary.barangPerluDibeli();
        List<RecentTransactionDto> recent = summary.transaksiTerbaru() == null ? List.of() : summary.transaksiTerbaru();
        JPanel lowPanel = tablePanel("Barang yang Perlu Dibeli", "Data Barang", lowStock.isEmpty()
                ? new EmptyStatePanel("Semua stok aman", "Tidak ada barang di bawah stok minimum.", null, null)
                : table(new LowStockTableModel(lowStock.subList(0, Math.min(PREVIEW_ROWS, lowStock.size()))), false));
        JPanel recentPanel = tablePanel("Transaksi Terbaru", "Laporan", recent.isEmpty()
                ? new EmptyStatePanel("Belum ada transaksi", "Transaksi terbaru akan tampil di sini.", null, null)
                : table(new RecentTransactionTableModel(recent.subList(0, Math.min(PREVIEW_ROWS, recent.size()))), true));
        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0; left.gridy = 0; left.weightx = 0.6; left.fill = GridBagConstraints.BOTH;
        left.anchor = GridBagConstraints.NORTH; left.insets = new Insets(0, 0, 0, UiSpacing.SM);
        tablesPanel.add(lowPanel, left);
        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1; right.gridy = 0; right.weightx = 0.4; right.fill = GridBagConstraints.BOTH;
        right.anchor = GridBagConstraints.NORTH; right.insets = new Insets(0, UiSpacing.SM, 0, 0);
        tablesPanel.add(recentPanel, right);
        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0; filler.gridy = 1; filler.weighty = 1; filler.gridwidth = 2;
        tablesPanel.add(Box.createVerticalGlue(), filler);
        tablesPanel.revalidate(); tablesPanel.repaint();
    }

    private JPanel tablePanel(String title, String target, Component body) {
        RoundedPanel panel = new RoundedPanel();
        panel.setOutline(UiColors.BG_SURFACE);
        panel.setShadow(false);
        panel.setLayout(new BorderLayout(UiSpacing.SM, UiSpacing.SM));
        panel.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.MD, UiSpacing.MD, UiSpacing.MD));
        JPanel heading = new JPanel(new BorderLayout()); heading.setOpaque(false);
        JLabel label = new JLabel(title); label.setFont(UiTypography.SECTION_TITLE); label.setForeground(UiColors.TEXT_PRIMARY);
        JButton link = new JButton("Lihat semua"); link.setFont(UiTypography.SMALL); link.setForeground(UiColors.PRIMARY);
        link.setBorder(BorderFactory.createEmptyBorder()); link.setContentAreaFilled(false); link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.addActionListener(event -> navigate.accept(target));
        heading.add(label, BorderLayout.WEST); heading.add(link, BorderLayout.EAST);
        panel.add(heading, BorderLayout.NORTH);
        if (body instanceof EmptyStatePanel) {
            body.setPreferredSize(new Dimension(0, UiSpacing.DASHBOARD_EMPTY_PANEL_HEIGHT));
        }
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel table(AbstractTableModel model, boolean recent) {
        JTable table = new JTable(model);
        TableStyle.apply(table);
        for (int column = 0; column < table.getColumnCount(); column++) {
            DefaultTableCellRenderer heading = new DefaultTableCellRenderer();
            heading.setHorizontalAlignment((column == (recent ? 3 : 2) || (!recent && column == 3))
                    ? SwingConstants.RIGHT : SwingConstants.LEFT);
            heading.setForeground(UiColors.TEXT_SECONDARY);
            heading.setBackground(UiColors.BG_SURFACE);
            heading.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.CARD_BORDER));
            table.getColumnModel().getColumn(column).setHeaderRenderer(heading);
            if (column == (recent ? 3 : 2) || (!recent && column == 3)) {
                DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
                renderer.setHorizontalAlignment(SwingConstants.RIGHT);
                renderer.setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.TABLE_CELL_PADDING, 0, UiSpacing.TABLE_CELL_PADDING));
                table.getColumnModel().getColumn(column).setCellRenderer(renderer);
            }
        }
        if (recent) table.getColumnModel().getColumn(0).setCellRenderer(new BadgeCellRenderer());
        else {
            table.getColumnModel().getColumn(4).setCellRenderer(new BadgeCellRenderer());
            table.getColumnModel().getColumn(5).setCellRenderer(new PurchaseButtonRenderer());
            table.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                    int row = table.rowAtPoint(event.getPoint());
                    int column = table.columnAtPoint(event.getPoint());
                    if (row >= 0 && column == 5) recordPurchase.accept(((LowStockTableModel) model).items.get(row));
                }
            });
        }
        JPanel preview = new JPanel(new BorderLayout());
        preview.setOpaque(false);
        preview.add(table.getTableHeader(), BorderLayout.NORTH);
        preview.add(table, BorderLayout.CENTER);
        preview.setPreferredSize(new Dimension(0,
                table.getTableHeader().getPreferredSize().height + table.getRowHeight() * model.getRowCount()));
        return preview;
    }

    @Override protected boolean isAffected(AppEventBus.DataChanged event) {
        return event.jenis() == AppEventBus.Kind.PRODUCT || event.jenis() == AppEventBus.Kind.STOCK
                || event.jenis() == AppEventBus.Kind.PURCHASE || event.jenis() == AppEventBus.Kind.SALE;
    }

    @Override protected void refreshData() { loadData(); }

    private enum Period { TODAY, WEEK, MONTH, CUSTOM }

    private static final class LowStockTableModel extends AbstractTableModel {
        private final List<LowStockItemDto> items;
        private LowStockTableModel(List<LowStockItemDto> items) { this.items = items; }
        @Override public int getRowCount() { return items.size(); }
        @Override public int getColumnCount() { return 6; }
        @Override public String getColumnName(int c) { return switch (c) { case 0 -> "Kode"; case 1 -> "Nama Barang"; case 2 -> "Stok"; case 3 -> "Min."; case 4 -> "Status"; default -> ""; }; }
        @Override public Object getValueAt(int r, int c) {
            LowStockItemDto item = items.get(r);
            return switch (c) {
                case 0 -> item.kodeBarang();
                case 1 -> item.namaBarang();
                case 2 -> item.satuan() == null || item.satuan().isBlank()
                        ? Integer.toString(item.stok()) : item.stok() + " " + item.satuan();
                case 3 -> item.stokMinimum();
                case 4 -> item.stok() == 0 ? "Habis" : "Rendah";
                default -> "Catat Pembelian";
            };
        }
    }

    private static final class PurchaseButtonRenderer extends javax.swing.JButton
            implements javax.swing.table.TableCellRenderer {
        private PurchaseButtonRenderer() {
            super("Catat Pembelian");
            setFont(UiTypography.SIDEBAR_CAPTION);
            setForeground(UiColors.PRIMARY);
            setBackground(UiColors.PRIMARY_SOFT);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder(UiSpacing.XS, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM));
        }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) { return this; }
    }

    private static final class RecentTransactionTableModel extends AbstractTableModel {
        private final List<RecentTransactionDto> items;
        private RecentTransactionTableModel(List<RecentTransactionDto> items) { this.items = items; }
        @Override public int getRowCount() { return items.size(); }
        @Override public int getColumnCount() { return 4; }
        @Override public String getColumnName(int c) { return switch (c) { case 0 -> "Jenis"; case 1 -> "No. Transaksi"; case 2 -> "Tanggal"; default -> "Total"; }; }
        @Override public Object getValueAt(int r, int c) {
            RecentTransactionDto item = items.get(r);
            return switch (c) { case 0 -> "PENJUALAN".equalsIgnoreCase(item.jenis()) ? "Penjualan" : "Pembelian"; case 1 -> item.nomorTransaksi(); case 2 -> DateFormatter.format(item.tanggal()); default -> MoneyFormatter.format(item.total()); };
        }
    }
}
