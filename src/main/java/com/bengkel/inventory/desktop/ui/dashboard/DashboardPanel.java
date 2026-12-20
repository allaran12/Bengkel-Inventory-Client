package com.bengkel.inventory.desktop.ui.dashboard;

import com.bengkel.inventory.desktop.api.DashboardApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.DashboardSummaryDto;
import com.bengkel.inventory.desktop.dto.LowStockItemDto;
import com.bengkel.inventory.desktop.dto.RecentTransactionDto;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.Badge;
import com.bengkel.inventory.desktop.ui.component.BadgeCellRenderer;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.LoadingDelay;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.StatCard;
import com.bengkel.inventory.desktop.ui.component.RoundedPanel;
import com.bengkel.inventory.desktop.ui.component.SegmentedControl;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.ui.component.MotionTable;
import com.bengkel.inventory.desktop.ui.component.DateRangeDialog;
import com.bengkel.inventory.desktop.util.DateFormatter;
import com.bengkel.inventory.desktop.util.MoneyFormatter;
import com.bengkel.inventory.desktop.util.SwingTask;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import javax.swing.AbstractAction;
import javax.swing.Icon;
import javax.swing.KeyStroke;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import java.math.BigDecimal;
import javax.swing.table.TableColumn;

public final class DashboardPanel extends BasePagePanel {

    private static final int PREVIEW_ROWS = 5;
    private static final int COMPACT_CELL_PADDING = 2;
    private static final String ICONS = "com/bengkel/inventory/desktop/icons/";
    private static final int[] RECENT_MIN_WIDTHS = {80, 117, 96, 66};
    private static final int[] RECENT_COMPACT = {68, 84, 57, 55};
    private static final int[] STOCK_COMPACT = {54, 69, 52, 31, 79, 119};
    private static final int[] RECENT_WIDTHS = {96, 170, 130, 110};
    private static final int[] STOCK_MIN_WIDTHS = {72, 86, 52, 35, 98, UiMetrics.DASHBOARD_ACTION_WIDTH};
    private static final int[] STOCK_WIDTHS = {82, 160, 70, 43, 106, UiMetrics.DASHBOARD_ACTION_WIDTH};

    private final DashboardApi dashboardApi;
    private final Consumer<String> navigate;
    private final Consumer<LowStockItemDto> recordPurchase;
    private final Consumer<Boolean> onConnectivity;
    private final Runnable onReconnect;
    private int loadSequence;
    private List<LowStockItemDto> renderedStock;
    private List<RecentTransactionDto> renderedTransactions;
    private JPanel stockHeading;
    private JPanel recentHeading;
    private final JPanel content = new JPanel(new BorderLayout(UIScale.scale(UiSpacing.MD), UIScale.scale(UiSpacing.MD)));
    private JScrollPane dashboardScroller;
    private final JLabel rangeLabel = new JLabel();
    private final RefreshIcon refreshIcon = new RefreshIcon();
    private final JButton refreshButton = new PillButton.IconButton("Muat ulang", refreshIcon);
    private Animation refreshMotion;
    private final JLabel reconciliation = new JLabel();
    private final JPanel cardsPanel = new JPanel(new GridLayout(2, 3, UIScale.scale(UiSpacing.MD), UIScale.scale(UiSpacing.MD)));
    private final LoadingDelay shimmerDelay = new LoadingDelay(300);
    private Animation shimmer;
    private boolean shimmering;
    private double shimmerProgress;
    private java.awt.image.BufferedImage shimmerBand;
    private int shimmerScale;
    private final JPanel tablesPanel = new JPanel(new GridBagLayout()) {
        @Override public Dimension getPreferredSize() {
            Dimension preferred = super.getPreferredSize();
            if (getComponentCount() == 0) preferred.height = UIScale.scale(180);
            return preferred;
        }

        @Override protected void paintChildren(Graphics graphics) {
            super.paintChildren(graphics);
            if (!shimmering) return;
            Graphics2D copy = (Graphics2D) graphics.create();
            copy.setColor(UiColors.BG_APP);
            copy.fillRect(0, 0, getWidth(), getHeight());
            int gap = UIScale.scale(UiSpacing.MD);
            int leftWidth = (int) ((getWidth() - gap) * .6);
            paintSkeleton(copy, 0, leftWidth, getHeight());
            paintSkeleton(copy, leftWidth + gap, getWidth() - leftWidth - gap, getHeight());
            copy.dispose();
        }
    };

    private void paintSkeleton(Graphics2D graphics, int x, int width, int height) {
        if (width <= 0 || height <= 0) return;
        int padding = UIScale.scale(UiSpacing.MD);
        int rowHeight = UIScale.scale(UiSpacing.TABLE_ROW_HEIGHT);
        int arc = UIScale.scale(UiMetrics.PANEL_RADIUS);
        graphics.setColor(UiColors.BG_SURFACE);
        graphics.fillRoundRect(x, 0, width, height, arc, arc);
        int scale = Math.max(1, (int) Math.ceil(graphics.getTransform().getScaleX()));
        int band = UIScale.scale(110);
        if (shimmerBand == null || shimmerScale != scale) {
            shimmerScale = scale;
            shimmerBand = new java.awt.image.BufferedImage(band * scale, scale, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D image = shimmerBand.createGraphics();
            image.setPaint(new java.awt.LinearGradientPaint(0, 0, band * scale, 0,
                    new float[]{0f, .5f, 1f}, new java.awt.Color[]{UiColors.TRANSPARENT, UiColors.BG_SURFACE, UiColors.TRANSPARENT}));
            image.fillRect(0, 0, band * scale, scale);
            image.dispose();
        }
        int bandX = x - band + (int) ((width + band) * shimmerProgress);
        java.awt.Shape clip = graphics.getClip();
        for (int row = 0; row < 5; row++) {
            int y = padding + row * rowHeight;
            int barWidth = Math.max(0, width - 2 * padding) * (row == 0 ? 2 : 4) / 5;
            int barHeight = UIScale.scale(12);
            if (y + barHeight > height) break;
            graphics.setColor(UiColors.TABLE_HEADER);
            graphics.fillRoundRect(x + padding, y, barWidth, barHeight, barHeight, barHeight);
            graphics.clipRect(x + padding, y, barWidth, barHeight);
            graphics.drawImage(shimmerBand, bandX, y, band, barHeight, null);
            graphics.setClip(clip);
        }
    }

    private void stopShimmer() {
        if (shimmer != null) shimmer.cancel();
        shimmering = false;
        tablesPanel.repaint();
    }
    private StatCard productCard;
    private StatCard lowCard;
    private StatCard emptyCard;
    private StatCard purchaseCard;
    private StatCard saleCard;
    private StatCard profitCard;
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
        this(dashboardApi, navigate, recordPurchase, onConnectivity, () -> { });
    }

    public DashboardPanel(DashboardApi dashboardApi, Consumer<String> navigate,
            Consumer<LowStockItemDto> recordPurchase, Consumer<Boolean> onConnectivity, Runnable onReconnect) {
        super("", "");
        this.dashboardApi = dashboardApi;
        this.navigate = navigate;
        this.recordPurchase = recordPurchase;
        this.onConnectivity = onConnectivity;
        this.onReconnect = onReconnect;
        LocalDate today = LocalDate.now();
        startDate = today.withDayOfMonth(1);
        endDate = today.withDayOfMonth(today.lengthOfMonth());
        initUi();
    }

    private void initUi() {
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        controls.setOpaque(false);
        periodControl.addOption("Hari ini", false, () -> choosePeriod(Period.TODAY));
        periodControl.addOption("7 hari", false, () -> choosePeriod(Period.WEEK));
        periodControl.addOption("Bulan ini", true, () -> choosePeriod(Period.MONTH));
        periodControl.addOption("Pilih tanggal", false, () -> choosePeriod(Period.CUSTOM));
        controls.add(periodControl);
        rangeLabel.setFont(UiTypography.SMALL);
        rangeLabel.setForeground(UiColors.TEXT_SECONDARY);
        controls.add(Box.createHorizontalStrut(UIScale.scale(UiSpacing.MD)));
        controls.add(rangeLabel);
        controls.add(Box.createHorizontalStrut(UIScale.scale(UiSpacing.MD)));
        refreshButton.setDisabledIcon(refreshIcon);
        refreshButton.getAccessibleContext().setAccessibleName("Muat ulang dashboard");
        refreshButton.addActionListener(event -> loadData());
        JPanel periodRow = new JPanel(new BorderLayout());
        periodRow.setOpaque(false);
        periodRow.add(controls, BorderLayout.CENTER);
        refreshButton.setContentAreaFilled(true);
        PillButton.style(refreshButton, "pill");
        int refreshSize = UIScale.scale(32);
        refreshButton.setPreferredSize(new Dimension(refreshSize, refreshSize));
        periodRow.add(refreshButton, BorderLayout.EAST);
        setFilter(periodRow);

        productCard = addCard("Jenis Barang", "products.svg", "Data Barang");
        lowCard = addCard("Stok Rendah", "adjustment.svg", "Data Barang");
        emptyCard = addCard("Stok Habis", "stock.svg", "Data Barang");
        if (recordPurchase != null) purchaseCard = addCard("Total Pembelian", "purchase.svg", "Pembelian");
        saleCard = addCard("Total Penjualan", "sale.svg", "Penjualan");
        if (recordPurchase != null) {
            profitCard = addCard("Laba Kotor", "report.svg", "Laporan");
            profitCard.setToolTipText("Penjualan dikurangi harga modal saat transaksi");
        }

        content.setOpaque(false);
        cardsPanel.setOpaque(false);
        tablesPanel.setOpaque(false);
        JPanel overview = new JPanel(new BorderLayout(0, UiSpacing.SM));
        overview.setOpaque(false);
        overview.add(cardsPanel, BorderLayout.CENTER);
        reconciliation.setFont(UiTypography.SMALL);
        if (recordPurchase != null) overview.add(reconciliation, BorderLayout.SOUTH);
        content.add(overview, BorderLayout.NORTH);
        content.add(tablesPanel, BorderLayout.CENTER);
        dashboardScroller = TableStyle.scrollPane(new JScrollPane(content));
        dashboardScroller.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        dashboardScroller.getVerticalScrollBar().setUnitIncrement(UIScale.scale(UiSpacing.MD));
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
        var selected = DateRangeDialog.choose(this, new DateRangeDialog.Range(startDate, endDate), false);
        if (selected == null) return false;
        startDate = selected.from();
        endDate = selected.to();
        return true;
    }

    private void updateRangeLabel() {
        rangeLabel.setText(DateFormatter.display(startDate) + " – " + DateFormatter.display(endDate));
    }

    private void loadData() {
        int sequence = ++loadSequence;
        LocalDate requestedStart = startDate;
        LocalDate requestedEnd = endDate;
        onReconnect.run();
        refreshButton.setEnabled(false);
        if (refreshMotion != null) refreshMotion.cancel();
        long loading = shimmerDelay.begin(() -> {
            if (!isShowing()) return;
            shimmering = true;
            shimmer = AnimationManager.loop(1200, progress -> {
                shimmerProgress = progress;
                tablesPanel.repaint();
            });
        });
        refreshMotion = AnimationManager.loop(900, progress -> {
            refreshIcon.frame = (int) (progress * RefreshIcon.FRAMES) % RefreshIcon.FRAMES;
            refreshButton.repaint();
        });
        new SwingTask<>(
                () -> dashboardApi.getSummary(Optional.of(requestedStart), Optional.of(requestedEnd)),
                result -> {
                    if (sequence != loadSequence) return;
                    onConnectivity.accept(true);
                    summary = result;
                    setContent(dashboardScroller);
                    render();
                },
                error -> {
                    if (sequence != loadSequence) return;
                    onConnectivity.accept(false);
                    setContent(new com.bengkel.inventory.desktop.ui.component.ErrorStatePanel(
                            "Gagal memuat dashboard: " + error.getMessage(), this::loadData));
                },
                () -> {
                    if (sequence != loadSequence) return;
                    shimmerDelay.cancel(loading);
                    stopShimmer();
                    if (refreshMotion != null) refreshMotion.cancel();
                    refreshIcon.frame = 0;
                    refreshButton.setEnabled(true);
                    refreshButton.repaint();
                }
        ).execute();
    }

    private void render() {
        if (summary == null) return;
        productCard.showValue(BigDecimal.valueOf(summary.totalJenisBarang()), value -> Integer.toString(value.intValue()), "Barang aktif");
        int low = summary.jumlahStokRendah();
        lowCard.showValue(BigDecimal.valueOf(low), value -> Integer.toString(value.intValue()), "Perlu diperiksa");
        int empty = summary.jumlahStokHabis();
        emptyCard.showValue(BigDecimal.valueOf(empty), value -> Integer.toString(value.intValue()), empty == 0 ? "Semua aman" : "Segera isi ulang");
        if (purchaseCard != null) purchaseCard.showValue(summary.nilaiPembelian(), MoneyFormatter::format, "Pada periode ini");
        saleCard.showValue(summary.nilaiPenjualan(), MoneyFormatter::format, "Pada periode ini");
        if (profitCard != null) profitCard.showValue(summary.keuntungan(), MoneyFormatter::format, "Berdasarkan transaksi");
        if (summary.selisihStok() == null || summary.selisihTransaksi() == null) {
            reconciliation.setText("Pemeriksaan saldo belum tersedia. Perbarui backend.");
            reconciliation.setForeground(UiColors.LOW_STOCK);
            renderTables();
            return;
        }
        long stock = summary.selisihStok();
        long totals = summary.selisihTransaksi();
        boolean balanced = stock == 0 && totals == 0;
        reconciliation.setForeground(balanced ? UiColors.SUCCESS : UiColors.DANGER);
        reconciliation.setText(balanced ? "Stok sesuai mutasi  ·  Total transaksi sesuai rincian periode ini"
                : "Periksa selisih  ·  " + stock + " saldo stok  ·  " + totals + " transaksi pada periode ini");
        renderTables();
    }

    private StatCard addCard(String title, String icon, String target) {
        StatCard card = new StatCard(title, ICONS + icon, () -> navigate.accept(target));
        cardsPanel.add(card);
        return card;
    }

    private void renderTables() {
        List<LowStockItemDto> lowStock = summary.barangPerluDibeli() == null ? List.of() : summary.barangPerluDibeli();
        List<RecentTransactionDto> recent = summary.transaksiTerbaru() == null ? List.of() : summary.transaksiTerbaru();
        if (recordPurchase == null) recent = recent.stream()
                .filter(transaction -> "PENJUALAN".equalsIgnoreCase(transaction.jenis())).toList();
        if (lowStock.equals(renderedStock) && recent.equals(renderedTransactions)) return;
        renderedStock = lowStock;
        renderedTransactions = recent;
        stockHeading = null;
        recentHeading = null;
        tablesPanel.removeAll();
        JPanel lowPanel = tablePanel("Barang yang Perlu Dibeli", "Data Barang", lowStock.isEmpty()
                ? new EmptyStatePanel("Semua stok aman", "Tidak ada barang di bawah stok minimum.", null, null)
                : table(new LowStockTableModel(lowStock.subList(0, Math.min(PREVIEW_ROWS, lowStock.size())),
                        recordPurchase != null), false), lowStock.size());
        JPanel recentPanel = tablePanel("Transaksi Terbaru", recordPurchase == null ? "Penjualan" : "Laporan", recent.isEmpty()
                ? new EmptyStatePanel("Belum ada transaksi", "Transaksi terbaru akan tampil di sini.", null, null)
                : table(new RecentTransactionTableModel(recent.subList(0, Math.min(PREVIEW_ROWS, recent.size()))), true), 0);
        int gap = UIScale.scale(UiSpacing.SM);
        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.weightx = .6;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, gap);
        tablesPanel.add(lowPanel, left);
        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.weightx = .4;
        right.fill = GridBagConstraints.BOTH;
        right.insets = new Insets(0, gap, 0, 0);
        tablesPanel.add(recentPanel, right);
        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0;
        filler.gridy = 1;
        filler.weighty = 1;
        filler.gridwidth = 2;
        tablesPanel.add(Box.createVerticalGlue(), filler);
        syncPreviewHeadings();
        tablesPanel.revalidate();
        tablesPanel.repaint();
    }

    private JPanel tablePanel(String title, String target, Component body, int actionCount) {
        RoundedPanel panel = new RoundedPanel();
        panel.setLayout(new BorderLayout(0, UIScale.scale(UiSpacing.SM)));
        int top = UIScale.scale(UiMetrics.PANEL_PADDING);
        int bottom = UIScale.scale(UiMetrics.PANEL_PADDING + UiMetrics.SHADOW_DEPTH);
        int side = UIScale.scale(UiSpacing.SM);
        panel.setBorder(BorderFactory.createEmptyBorder(top, side, bottom, side));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createEmptyBorder(0, side, 0, side));
        JLabel label = new JLabel(title);
        label.setFont(UiTypography.SECTION_TITLE);
        label.setForeground(UiColors.TEXT_PRIMARY);
        JButton link = new PillButton("Lihat semua");
        PillButton.small(link, "link");
        link.setPreferredSize(new Dimension(link.getPreferredSize().width, UIScale.scale(UiMetrics.TABLE_ACTION_HEIGHT)));
        link.addActionListener(event -> navigate.accept(target));
        JPanel titleGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.XS), 0));
        titleGroup.setOpaque(false);
        titleGroup.add(label);
        if (actionCount > 0) titleGroup.add(new Badge(actionCount + " Perlu Tindakan", UiColors.LOW_STOCK_BG, UiColors.LOW_STOCK));
        heading.add(titleGroup, BorderLayout.CENTER);
        if ("Data Barang".equals(target)) stockHeading = heading;
        else recentHeading = heading;
        if (actionCount > 0) {
            Component badge = titleGroup.getComponent(1);
            JPanel compactBadge = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.XS), 0));
            compactBadge.setOpaque(false);
            heading.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override public void componentResized(java.awt.event.ComponentEvent event) {
                    int needed = label.getPreferredSize().width + badge.getPreferredSize().width
                            + link.getPreferredSize().width + UIScale.scale(4 * UiSpacing.XS);
                    boolean inline = heading.getWidth() >= needed;
                    if (inline && badge.getParent() != titleGroup) {
                        heading.remove(compactBadge);
                        titleGroup.add(badge);
                        syncPreviewHeadings();
                    } else if (!inline && badge.getParent() == titleGroup) {
                        titleGroup.remove(badge);
                        compactBadge.add(badge);
                        heading.add(compactBadge, BorderLayout.SOUTH);
                        syncPreviewHeadings();
                    }
                }
            });
        }
        if (!"Laporan".equals(target) || recordPurchase != null) {
            var action = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            action.setOpaque(false);
            action.add(link);
            heading.add(action, BorderLayout.EAST);
        }
        panel.add(heading, BorderLayout.NORTH);
        if (body instanceof EmptyStatePanel) {
            body.setPreferredSize(new Dimension(0, UIScale.scale(UiSpacing.DASHBOARD_EMPTY_PANEL_HEIGHT)));
        }
        panel.add(body, BorderLayout.CENTER);
        // Lebar awal kedua panel dibuat sama agar GridBag membagi ruang dengan rasio 60:40.
        Runnable updateHeight = () -> {
            int height = top + bottom + heading.getPreferredSize().height
                    + UIScale.scale(UiSpacing.SM) + body.getPreferredSize().height;
            var size = new Dimension(0, height);
            panel.setPreferredSize(size);
            panel.setMinimumSize(size);
        };
        heading.addPropertyChangeListener("preferredSize", event -> updateHeight.run());
        updateHeight.run();
        return panel;
    }

    private void syncPreviewHeadings() {
        if (stockHeading == null || recentHeading == null) return;
        int left = stockHeading.getLayout().preferredLayoutSize(stockHeading).height;
        int right = recentHeading.getLayout().preferredLayoutSize(recentHeading).height;
        var size = new Dimension(0, Math.max(left, right));
        stockHeading.setPreferredSize(size);
        recentHeading.setPreferredSize(size);
        stockHeading.revalidate();
        recentHeading.revalidate();
    }

    private JScrollPane table(AbstractTableModel model, boolean recent) {
        JTable table = new MotionTable(model) {
            @Override public boolean getScrollableTracksViewportWidth() {
                return getParent() != null && getParent().getWidth() >= getColumnModel().getTotalColumnWidth();
            }
        };
        TableStyle.apply(table);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setDefaultRenderer(Object.class, new TableStyle.CellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                                      boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                boolean compact = Boolean.TRUE.equals(source.getClientProperty("dashboard.compact"));
                setFont((recent && column == 1 || !recent && column == 0) ? UiTypography.CODE
                        : (recent && column == 3 || !recent && (column == 1 || column == 2))
                        ? UiTypography.BUTTON_SMALL : compact ? UiTypography.SMALL : UiTypography.BODY);
                if (!recent) {
                    LowStockItemDto item = ((LowStockTableModel) model).items.get(source.convertRowIndexToModel(row));
                    if (column == 2) setForeground(item.stok() == 0 ? UiColors.DANGER : UiColors.LOW_STOCK);
                    if (!selected && !TableStyle.isHovered(source, row)) {
                        setBackground(item.stok() == 0 ? UiColors.EMPTY_STOCK_TINT : UiColors.LOW_STOCK_TINT);
                    }
                } else if (column == 2) setForeground(UiColors.TEXT_SECONDARY);
                setToolTipText(TableStyle.tooltip(source, this, column));
                return this;
            }
        });
        table.getTableHeader().setResizingAllowed(false);
        int[] minimum = recent ? RECENT_MIN_WIDTHS : java.util.Arrays.copyOf(STOCK_MIN_WIDTHS, model.getColumnCount());
        int[] preferred = recent ? RECENT_WIDTHS : java.util.Arrays.copyOf(STOCK_WIDTHS, model.getColumnCount());
        for (int column = 0; column < minimum.length; column++) {
            table.getColumnModel().getColumn(column).setMinWidth(UIScale.scale(minimum[column]));
        }
        if (recent) {
            TableStyle.align(table, 0, SwingConstants.CENTER);
            TableStyle.align(table, 3, SwingConstants.RIGHT);
            table.getColumnModel().getColumn(0).setCellRenderer(new BadgeCellRenderer());
        } else {
            TableStyle.align(table, 2, SwingConstants.RIGHT);
            TableStyle.align(table, 3, SwingConstants.RIGHT);
            TableStyle.align(table, 4, SwingConstants.CENTER);
            table.getColumnModel().getColumn(4).setCellRenderer(new BadgeCellRenderer());
            if (recordPurchase != null) {
                TableStyle.align(table, 5, SwingConstants.CENTER);
                table.getColumnModel().getColumn(5).setCellRenderer(new TableStyle.ActionCell("Catat Pembelian"));
                addPurchaseAction(table, (LowStockTableModel) model);
            }
        }
        JScrollPane preview = TableStyle.scrollPane(new JScrollPane(table));
        preview.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        int height = UIScale.scale(UiMetrics.TABLE_HEADER_HEIGHT) + table.getRowHeight() * model.getRowCount();
        preview.setPreferredSize(new Dimension(0, height + UIScale.scale(UiMetrics.SCROLLBAR_WIDTH)));
        preview.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                int width = preview.getViewport().getWidth();
                int required = 0;
                for (int value : minimum) required += UIScale.scale(value);
                boolean compact = width < required;
                table.putClientProperty("dashboard.compact", compact);
                table.setFont(compact ? UiTypography.SMALL : UiTypography.BODY);
                int padding = compact ? COMPACT_CELL_PADDING : UiSpacing.TABLE_CELL_PADDING;
                TableStyle.setPadding(table, padding);
                int[] compactWidths = recent ? RECENT_COMPACT : STOCK_COMPACT;
                int[] widths = compact ? java.util.Arrays.copyOf(compactWidths, minimum.length) : minimum;
                if (recent) {
                    int total = 3;
                    widths = widths.clone();
                    int remaining = width;
                    for (int index = 0; index < total; index++) remaining -= UIScale.scale(widths[index]);
                    var metrics = table.getFontMetrics(UiTypography.BUTTON_SMALL);
                    int measured = 0;
                    for (int row = 0; row < table.getRowCount(); row++) {
                        measured = Math.max(measured, metrics.stringWidth(String.valueOf(table.getValueAt(row, total))));
                    }
                    int amountWidth = UIScale.unscale(measured + 2 * UIScale.scale(padding)) + 1;
                    widths[total] = Math.max(widths[total], Math.min(amountWidth, UIScale.unscale(remaining)));
                    int[] preferredRecent = preferred.clone();
                    preferredRecent[total] = Math.max(preferredRecent[total], widths[total]);
                    resizeColumns(table, widths, preferredRecent, width);
                } else {
                    resizeColumns(table, widths, preferred, width);
                }
            }
        });
        return preview;
    }

    private static void resizeColumns(JTable table, int[] minimum, int[] preferred, int viewportWidth) {
        int minimumWidth = 0;
        int preferredWidth = 0;
        for (int i = 0; i < minimum.length; i++) {
            minimumWidth += UIScale.scale(minimum[i]);
            preferredWidth += UIScale.scale(preferred[i]);
        }
        int surplus = Math.max(0, viewportWidth - minimumWidth);
        int flexibleWidth = preferredWidth - minimumWidth;
        int assigned = 0;
        for (int i = 0; i < minimum.length; i++) {
            int min = UIScale.scale(minimum[i]);
            int growth = UIScale.scale(preferred[i]) - min;
            int width = min + (flexibleWidth == 0 ? 0 : Math.min(surplus, flexibleWidth) * growth / flexibleWidth);
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setMinWidth(Math.min(width, UIScale.scale(minimum[i])));
            column.setPreferredWidth(width);
            column.setWidth(width);
            assigned += width;
        }
        TableColumn text = table.getColumnModel().getColumn(1);
        int remainder = Math.max(0, viewportWidth - assigned);
        text.setPreferredWidth(text.getWidth() + remainder);
        text.setWidth(text.getPreferredWidth());
        table.revalidate();
    }

    private void addPurchaseAction(JTable table, LowStockTableModel model) {
        table.setCellSelectionEnabled(true);
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                int row = table.rowAtPoint(event.getPoint());
                if (javax.swing.SwingUtilities.isLeftMouseButton(event) && row >= 0
                        && table.columnAtPoint(event.getPoint()) == 5) recordPurchase.accept(model.items.get(row));
            }
        });
        table.getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "recordPurchase");
        table.getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "recordPurchase");
        table.getActionMap().put("recordPurchase", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                if (table.getSelectedColumn() == 5 && table.getSelectedRow() >= 0) {
                    recordPurchase.accept(model.items.get(table.getSelectedRow()));
                }
            }
        });
    }

    @Override public void removeNotify() {
        if (refreshMotion != null) refreshMotion.cancel();
        stopShimmer();
        super.removeNotify();
    }

    @Override protected boolean isAffected(AppEventBus.DataChanged event) {
        return event.jenis() == AppEventBus.Kind.PRODUCT || event.jenis() == AppEventBus.Kind.STOCK
                || event.jenis() == AppEventBus.Kind.PURCHASE || event.jenis() == AppEventBus.Kind.SALE;
    }

    @Override protected void refreshData() { loadData(); }

    private enum Period { TODAY, WEEK, MONTH, CUSTOM }

    private static final class LowStockTableModel extends AbstractTableModel {
        private final List<LowStockItemDto> items;
        private final boolean showPurchase;
        private LowStockTableModel(List<LowStockItemDto> items, boolean showPurchase) {
            this.items = items;
            this.showPurchase = showPurchase;
        }
        @Override public int getRowCount() { return items.size(); }
        @Override public int getColumnCount() { return showPurchase ? 6 : 5; }
        @Override public String getColumnName(int c) { return switch (c) { case 0 -> "Kode"; case 1 -> "Nama Barang"; case 2 -> "Stok"; case 3 -> "Min."; case 4 -> "Status"; default -> "Aksi"; }; }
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

    private static final class RefreshIcon implements Icon {
        private static final int FRAMES = 12;
        private final FlatSVGIcon svg = new FlatSVGIcon(ICONS + "refresh.svg", UiSpacing.ICON_SIZE, UiSpacing.ICON_SIZE)
                .setColorFilter(new FlatSVGIcon.ColorFilter(ignored -> UiColors.PRIMARY));
        private int frame;

        @Override public int getIconWidth() { return svg.getIconWidth(); }
        @Override public int getIconHeight() { return svg.getIconHeight(); }

        @Override public void paintIcon(Component owner, Graphics graphics, int x, int y) {
            Graphics2D copy = (Graphics2D) graphics.create();
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            copy.rotate(frame * 2 * Math.PI / FRAMES, x + getIconWidth() / 2.0, y + getIconHeight() / 2.0);
            svg.paintIcon(owner, copy, x, y);
            copy.dispose();
        }
    }

    private static final class RecentTransactionTableModel extends AbstractTableModel {
        private final List<RecentTransactionDto> items;
        private RecentTransactionTableModel(List<RecentTransactionDto> items) { this.items = items; }
        @Override public int getRowCount() { return items.size(); }
        @Override public int getColumnCount() { return 4; }
        @Override public String getColumnName(int c) { return switch (c) { case 0 -> "Jenis"; case 1 -> "No. Transaksi"; case 2 -> "Tanggal"; default -> "Total"; }; }
        @Override public Object getValueAt(int r, int c) {
            RecentTransactionDto item = items.get(r);
            return switch (c) { case 0 -> "PENJUALAN".equalsIgnoreCase(item.jenis()) ? "Penjualan" : "Pembelian"; case 1 -> item.nomorTransaksi(); case 2 -> DateFormatter.display(item.tanggal() == null ? null : item.tanggal().toLocalDate()); default -> MoneyFormatter.format(item.total()); };
        }
    }
}
