package com.bengkel.inventory.desktop.ui.stock;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.CategoryApi;
import com.bengkel.inventory.desktop.api.ProductApi;
import com.bengkel.inventory.desktop.api.StockApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.ui.component.MotionTable;
import com.bengkel.inventory.desktop.ui.component.DateRangeDialog;
import com.bengkel.inventory.desktop.ui.component.Toast;
import com.formdev.flatlaf.util.UIScale;
import java.util.LinkedHashMap;
import java.util.Map;
import com.bengkel.inventory.desktop.ui.component.WrappingFlowLayout;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.CategoryDto;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.bengkel.inventory.desktop.dto.StockMovementDto;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.ErrorStatePanel;
import com.bengkel.inventory.desktop.ui.component.LoadingDelay;
import com.bengkel.inventory.desktop.ui.component.LoadingOverlay;
import com.bengkel.inventory.desktop.ui.component.NamedItemRenderer;
import com.bengkel.inventory.desktop.ui.component.PaginationBar;
import com.bengkel.inventory.desktop.ui.component.ProductComboBox;
import com.bengkel.inventory.desktop.util.DateFormatter;
import com.bengkel.inventory.desktop.util.SwingTask;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;

public class StockMovementPanel extends BasePagePanel {
    private static final String[] COLUMNS = {"Tanggal", "Kode", "Nama Barang", "Jenis", "No. Transaksi", "Masuk", "Keluar", "Perubahan", "Oleh"};
    private final StockApi stockApi;
    private final ProductApi productApi;
    private final CategoryApi categoryApi;
    private final MovementTableModel model = new MovementTableModel();
    private final JTable table = new MotionTable(model);
    private final PaginationBar pagination = new PaginationBar();
    private final JButton period = new JButton();
    private final JButton export = new JButton("Ekspor CSV");
    private DateRangeDialog.Range range = new DateRangeDialog.Range(null, null);
    private final LinkedHashMap<SourceKey, String> sourceCache = new LinkedHashMap<>();
    private SwingTask<Map<SourceKey, String>> sourceTask;
    private final ProductComboBox productFilter = new ProductComboBox("Semua barang");
    private final JComboBox<CategoryOption> categoryFilter = new JComboBox<>();
    private final JComboBox<TypeOption> typeFilter = new JComboBox<>(new TypeOption[]{
        new TypeOption("Semua jenis", null), new TypeOption("Pembelian", "PURCHASE_IN"),
        new TypeOption("Penjualan", "SALE_OUT"), new TypeOption("Penyesuaian masuk", "ADJUSTMENT_IN"),
        new TypeOption("Penyesuaian keluar", "ADJUSTMENT_OUT")});
    private final JPanel states = new JPanel(new CardLayout());
    private final LoadingDelay loadingDelay = new LoadingDelay(300);
    private int page;
    private int size = 20;
    private int requestSequence;
    private ProductDto initialProduct;
    private boolean filtersLoaded;
    private List<ProductDto> products = List.of();
    private String sort = "tanggal,desc";

    public StockMovementPanel(StockApi stockApi, ProductApi productApi, CategoryApi categoryApi) {
        super("Mutasi Stok", "Riwayat keluar-masuk setiap barang.");
        this.stockApi = stockApi; this.productApi = productApi; this.categoryApi = categoryApi;
        buildPage();
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0
                    && !isShowing() && sourceTask != null) sourceTask.cancel(true);
        });
    }

    public void showProduct(ProductDto product) {
        initialProduct = product;
        if (filtersLoaded) {
            if (initialProduct != null && products.stream().noneMatch(item -> item.id().equals(initialProduct.id()))) {
                products = new java.util.ArrayList<>(products);
                products.add(initialProduct);
                productFilter.setProducts(products);
            }
            if (initialProduct != null) productFilter.setSelectedItem(initialProduct);
            initialProduct = null;
            load(0);
        }
    }

    @Override public void onPageShown() {
        consumeDataStale();
        if (!filtersLoaded) loadFilters(); else load(page);
    }

    @Override protected boolean isAffected(AppEventBus.DataChanged event) {
        return event.jenis() == AppEventBus.Kind.STOCK || event.jenis() == AppEventBus.Kind.PRODUCT
                || event.jenis() == AppEventBus.Kind.CATEGORY;
    }

    @Override public boolean onDataChanged(AppEventBus.DataChanged event) {
        boolean affected = super.onDataChanged(event);
        if (event.jenis() == AppEventBus.Kind.PRODUCT || event.jenis() == AppEventBus.Kind.CATEGORY) filtersLoaded = false;
        if (event.jenis() == AppEventBus.Kind.STOCK) sourceCache.clear();
        return affected;
    }

    private void buildPage() {
        categoryFilter.setRenderer(new NamedItemRenderer<>(CategoryOption::name, "Semua kategori"));
        typeFilter.setRenderer(new NamedItemRenderer<>(TypeOption::label, "Semua jenis"));
        categoryFilter.addItem(new CategoryOption(null, "Semua kategori"));
        categoryFilter.setPreferredSize(new Dimension(UIScale.scale(UiSpacing.STOCK_CATEGORY_FILTER_WIDTH), UIScale.scale(UiSpacing.INPUT_HEIGHT)));
        productFilter.setPreferredSize(new Dimension(UIScale.scale(UiSpacing.STOCK_PRODUCT_FILTER_WIDTH), UIScale.scale(UiSpacing.INPUT_HEIGHT)));
        JPanel filters = new JPanel(new WrappingFlowLayout()); filters.setOpaque(false);
        PillButton.style(period, "secondary");
        period.setIcon(PillButton.outlineIcon("calendar.svg", UiColors.PRIMARY));
        updatePeriod();
        period.addActionListener(event -> {
            DateRangeDialog.Range next = DateRangeDialog.choose(this, range, true);
            if (next != null) {
                range = next;
                updatePeriod();
            }
        });
        filters.add(period);
        filters.add(productFilter); filters.add(categoryFilter); filters.add(typeFilter);
        JButton apply = new JButton("Tampilkan"); apply.addActionListener(event -> load(0)); filters.add(apply);
        export.addActionListener(event -> exportCsv()); filters.add(export);
        setFilter(filters);

        table.setRowHeight(UiSpacing.NAVIGATION_ITEM_HEIGHT); table.setFillsViewportHeight(true);
        TableStyle.apply(table);
        table.setFont(UiTypography.BODY); table.getTableHeader().setFont(UiTypography.TABLE_HEADER);
        table.getTableHeader().setReorderingAllowed(false);
        int[] widths = {146, 70, 126, 105, 151, 58, 58, 82, 82};
        for (int index = 0; index < widths.length; index++) {
            table.getColumnModel().getColumn(index).setPreferredWidth(UIScale.scale(widths[index]));
        }
        table.getTableHeader().addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                if (table.getTableHeader().columnAtPoint(event.getPoint()) == 0) {
                    sort = "tanggal," + (sort.endsWith(",desc") ? "asc" : "desc");
                    load(0);
                }
            }
        });
        for (int column = 5; column <= 7; column++) TableStyle.align(table, column, SwingConstants.RIGHT);
        PillButton.style(apply, "primary");
        table.getColumnModel().getColumn(3).setCellRenderer(new com.bengkel.inventory.desktop.ui.component.BadgeCellRenderer());
        for (int column : new int[]{1, 2, 4, 7}) {
            table.getColumnModel().getColumn(column).setCellRenderer(new TableStyle.CellRenderer() {
                @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                                          boolean focused, int row, int viewColumn) {
                    super.getTableCellRendererComponent(source, value, selected, focused, row, viewColumn);
                    setFont(column == 1 || column == 4 && !"Penyesuaian".equals(typeLabel(model.rows.get(source.convertRowIndexToModel(row)).tipe()))
                            ? UiTypography.CODE : UiTypography.BUTTON_SMALL);
                    setToolTipText(TableStyle.tooltip(source, this, viewColumn));
                    return this;
                }
            });
        }
        table.getColumnModel().getColumn(5).setCellRenderer(new MovementQuantityRenderer(true));
        table.getColumnModel().getColumn(6).setCellRenderer(new MovementQuantityRenderer(false));
        JScrollPane scroll = new JScrollPane(table); scroll.setBorder(null);
        states.add(new LoadingOverlay("Memuat mutasi stok…"), "loading"); states.add(TableStyle.surface(scroll), "table");
        states.add(new EmptyStatePanel("Belum ada mutasi stok", "Mutasi pembelian, penjualan, dan penyesuaian akan tampil di sini.", null, null), "empty");
        setContent(states);
        pagination.setOnPageChanged((nextPage, nextSize) -> { page = nextPage; size = nextSize; load(nextPage); });
        setFooter(pagination);
    }

    private void loadFilters() {
        new SwingTask<>(() -> new FilterData(productApi.findAll(null, null, null, null, "ALL", 0, 100, "namaBarang,asc").content(),
                categoryApi.findAll("", "ALL", 0, 100, "namaKategori,asc").content()), result -> {
            filtersLoaded = true;
            products = result.products();
            productFilter.setProducts(products);
            categoryFilter.removeAllItems(); categoryFilter.addItem(new CategoryOption(null, "Semua kategori"));
            result.categories().forEach(category -> categoryFilter.addItem(new CategoryOption(category.id(), category.namaKategori())));
            if (initialProduct != null && products.stream().noneMatch(product -> product.id().equals(initialProduct.id()))) {
                products = new java.util.ArrayList<>(products);
                products.add(initialProduct);
                productFilter.setProducts(products);
            }
            if (initialProduct != null) productFilter.setSelectedItem(initialProduct);
            initialProduct = null; load(0);
        }, this::showError, () -> { }).execute();
    }

    private void updatePeriod() {
        LocalDate from = range.from(), to = range.to();
        String label = from == null && to == null ? "Semua tanggal"
                : from == null ? "Sampai " + DateFormatter.display(to)
                : to == null ? "Dari " + DateFormatter.display(from)
                : DateFormatter.display(from) + " – " + DateFormatter.display(to);
        period.setText("Periode: " + label);
    }

    private void load(int requestedPage) {
        if (sourceTask != null) sourceTask.cancel(true);
        page = requestedPage; int sequence = ++requestSequence;
        long token = loadingDelay.begin(() -> { if (sequence == requestSequence) ((CardLayout) states.getLayout()).show(states, "loading"); });
        ProductDto product = productFilter.getSelectedProduct();
        CategoryOption category = (CategoryOption) categoryFilter.getSelectedItem();
        TypeOption type = (TypeOption) typeFilter.getSelectedItem();
        LocalDate from = range.from(), to = range.to(); int requestedSize = size;
        new SwingTask<>(() -> stockApi.findMovements(product == null ? null : product.id(), category == null ? null : category.id(),
                type == null ? null : type.value(), from == null ? null : from.toString(), to == null ? null : to.toString(),
                requestedPage, requestedSize, sort), result -> {
            loadingDelay.cancel(token); if (sequence == requestSequence) showResults(result);
        }, error -> { loadingDelay.cancel(token); if (sequence == requestSequence) showError(error); }, () -> { }).execute();
    }

    private void exportCsv() {
        ProductDto product = productFilter.getSelectedProduct();
        CategoryOption category = (CategoryOption) categoryFilter.getSelectedItem();
        TypeOption type = (TypeOption) typeFilter.getSelectedItem();
        LocalDate from = range.from(), to = range.to();
        if (from != null && to != null && to.isBefore(from)) {
            JOptionPane.showMessageDialog(this, "Tanggal akhir tidak boleh lebih awal dari tanggal mulai.",
                    "Periode tidak valid", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(Path.of("laporan-mutasi-stok-" + LocalDate.now() + ".csv").toFile());
        chooser.setFileFilter(new FileNameExtensionFilter("CSV (*.csv)", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path selected = chooser.getSelectedFile().toPath();
        if (!selected.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".csv"))
            selected = selected.resolveSibling(selected.getFileName() + ".csv");
        Path target = selected;
        export.setEnabled(false);
        new SwingTask<>(() -> {
            String csv = stockApi.exportMovements(product == null ? null : product.id(),
                    category == null ? null : category.id(), type == null ? null : type.value(),
                    from == null ? null : from.toString(), to == null ? null : to.toString());
            Files.writeString(target, csv, StandardCharsets.UTF_8);
            return target;
        }, saved -> {
            PillButton.complete(export, "CSV Diekspor", true);
            Toast.show(getRootPane().getLayeredPane(), "File CSV tersimpan! Siap dibuka di Excel untuk rekap bulanan pemilik.", Toast.Type.SUCCESS);
            javax.swing.Timer reset = new javax.swing.Timer(2000, event -> {
                PillButton.style(export, "secondary");
                export.setText("Ekspor CSV");
                export.setEnabled(true);
            });
            reset.setRepeats(false);
            reset.start();
        }, error -> {
            export.setEnabled(true);
            Toast.show(getRootPane().getLayeredPane(), "Ekspor mutasi stok gagal.", Toast.Type.ERROR);
        }, () -> { }).execute();
    }

    private void showResults(PageDto<StockMovementDto> result) {
        model.setRows(result.content(), sourceCache);
        if (isShowing()) resolveSources(result.content(), requestSequence);
        ((CardLayout) states.getLayout()).show(states, result.content().isEmpty() ? "empty" : "table");
        pagination.setPage(result.page(), result.size(), result.totalElements(), result.totalPages());
        setFooter(result.totalElements() == 0 ? null : pagination);
    }

    private record SourceKey(String type, Long id) {
        static SourceKey of(StockMovementDto row) { return new SourceKey(row.tipe(), row.sumberId()); }
    }

    private void resolveSources(List<StockMovementDto> rows, int sequence) {
        var pending = new LinkedHashMap<SourceKey, StockMovementDto>();
        for (StockMovementDto row : rows) {
            SourceKey key = SourceKey.of(row);
            if (row.sumberId() != null && !sourceCache.containsKey(key)) pending.putIfAbsent(key, row);
        }
        if (pending.isEmpty()) return;
        sourceTask = new SwingTask<>(() -> {
            Map<SourceKey, String> resolved = new LinkedHashMap<>();
            for (var entry : pending.entrySet()) {
                if (Thread.currentThread().isInterrupted()) break;
                try {
                    String source = stockApi.findMovementSource(entry.getValue());
                    if (source != null && !source.isBlank()) resolved.put(entry.getKey(), source);
                } catch (ApiException error) {
                    if (error.status() != 404) break;
                }
            }
            return resolved;
        }, resolved -> {
            if (sequence != requestSequence || !isShowing()) return;
            sourceCache.putAll(resolved);
            while (sourceCache.size() > 300) sourceCache.pollFirstEntry();
            model.applySources(sourceCache);
        }, error -> System.getLogger(getClass().getName()).log(System.Logger.Level.DEBUG,
                "Referensi mutasi belum dapat dimuat"), () -> { });
        sourceTask.execute();
    }

    private void showError(Throwable throwable) {
        String message = throwable instanceof ApiException error ? error.getMessage() : "Periksa koneksi server lalu coba lagi.";
        states.add(new ErrorStatePanel(message, () -> { filtersLoaded = false; loadFilters(); }), "error");
        ((CardLayout) states.getLayout()).show(states, "error");
    }

    private static String typeLabel(String value) {
        return switch (value == null ? "" : value) {
            case "PURCHASE_IN" -> "Pembelian"; case "SALE_OUT" -> "Penjualan";
            case "ADJUSTMENT_IN", "ADJUSTMENT_OUT" -> "Penyesuaian";
            case "CANCELLATION_IN", "CANCELLATION_OUT" -> "Pembatalan"; default -> "Lainnya";
        };
    }
    private static String sourceLabel(StockMovementDto item) {
        if (item.sumberId() == null) return "—";
        String prefix = switch (item.tipe()) {
            case "PURCHASE_IN" -> "Pembelian #"; case "SALE_OUT" -> "Penjualan #";
            case "ADJUSTMENT_IN", "ADJUSTMENT_OUT" -> "Penyesuaian #"; default -> "Sumber #";
        };
        return prefix + item.sumberId();
    }
    private record FilterData(List<ProductDto> products, List<CategoryDto> categories) { }
    private record CategoryOption(Long id, String name) { }
    private record TypeOption(String label, String value) { }

    private final class MovementQuantityRenderer extends TableStyle.CellRenderer {
        private final boolean incoming;
        private MovementQuantityRenderer(boolean incoming) { this.incoming = incoming; }
        @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                boolean focused, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focused, row, column);
            setHorizontalAlignment(SwingConstants.RIGHT);
            setFont(UiTypography.BUTTON_SMALL);
            setForeground(selected ? source.getSelectionForeground() : incoming ? UiColors.SUCCESS : UiColors.DANGER);
            if (value instanceof Integer amount && amount != 0) setText((incoming ? "+" : "−") + amount);
            else setText("");
            return this;
        }
    }

    private static final class MovementTableModel extends AbstractTableModel {
        private List<StockMovementDto> rows = List.of();
        private Map<SourceKey, String> sources = Map.of();
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int column) { return COLUMNS[column]; }
        @Override public Object getValueAt(int row, int column) {
            StockMovementDto item = rows.get(row);
            return switch (column) {
                case 0 -> DateFormatter.display(item.tanggal()); case 1 -> item.kodeBarang(); case 2 -> item.namaBarang();
                case 3 -> typeLabel(item.tipe()); case 4 -> sources.getOrDefault(SourceKey.of(item), sourceLabel(item));
                case 5 -> item.masuk(); case 6 -> item.keluar(); case 7 -> item.stokSebelum() + " → " + item.stokSesudah();
                case 8 -> item.username(); default -> "";
            };
        }
        @Override public Class<?> getColumnClass(int column) { return column == 5 || column == 6 ? Integer.class : String.class; }
        void setRows(List<StockMovementDto> rows, Map<SourceKey, String> sources) {
            this.rows = List.copyOf(rows);
            this.sources = Map.copyOf(sources);
            fireTableDataChanged();
        }

        void applySources(Map<SourceKey, String> sources) {
            this.sources = Map.copyOf(sources);
            if (!rows.isEmpty()) fireTableRowsUpdated(0, rows.size() - 1);
        }
    }
}
