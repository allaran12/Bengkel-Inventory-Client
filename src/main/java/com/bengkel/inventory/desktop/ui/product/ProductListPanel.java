package com.bengkel.inventory.desktop.ui.product;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.CategoryApi;
import com.bengkel.inventory.desktop.api.ProductApi;
import com.bengkel.inventory.desktop.api.SupplierApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.ui.component.MotionTable;
import com.bengkel.inventory.desktop.ui.component.ScrimDialog;
import com.bengkel.inventory.desktop.ui.component.WrappingFlowLayout;
import com.formdev.flatlaf.util.UIScale;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.CategoryDto;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.bengkel.inventory.desktop.dto.ProductUpdateRequest;
import com.bengkel.inventory.desktop.dto.SupplierDto;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.ErrorStatePanel;
import com.bengkel.inventory.desktop.ui.component.LoadingOverlay;
import com.bengkel.inventory.desktop.ui.component.LoadingDelay;
import com.bengkel.inventory.desktop.ui.component.NamedItemRenderer;
import com.bengkel.inventory.desktop.ui.component.MoneyField;
import com.bengkel.inventory.desktop.ui.component.PaginationBar;
import com.bengkel.inventory.desktop.ui.component.StockBadgeRenderer;
import com.bengkel.inventory.desktop.ui.component.Toast;
import com.bengkel.inventory.desktop.util.MoneyFormatter;
import com.bengkel.inventory.desktop.util.SwingTask;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellEditor;

public class ProductListPanel extends BasePagePanel {

    private static final String[] COLUMNS = {"Kode Barang", "Nama Barang", "Kategori", "Supplier",
        "Harga Beli", "Harga Jual", "Stok", "Stok Min.", "Status", "Aksi"};
    private static final String[] SORT_FIELDS = {"kodeBarang", "namaBarang", "namaKategori", null,
        "hargaBeli", "hargaJual", "stok", "stokMinimum", null, null};
    private final ProductApi productApi;
    private final CategoryApi categoryApi;
    private final SupplierApi supplierApi;
    private final Runnable showCategories;
    private final Runnable showSuppliers;
    private final JButton categoryCount = new JButton();
    private final JButton supplierCount = new JButton();
    private final Consumer<ProductDto> onPurchase;
    private final Consumer<ProductDto> onAdjustment;
    private final Consumer<ProductDto> onMovements;
    private final ProductTableModel tableModel = new ProductTableModel();
    private final JTable table = new MotionTable(tableModel);
    private final PaginationBar pagination = new PaginationBar();
    private final LoadingDelay loadingDelay = new LoadingDelay(300);
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<FilterOption> categoryFilter = new JComboBox<>();
    private final JComboBox<FilterOption> supplierFilter = new JComboBox<>();
    private final JComboBox<FilterOption> stockFilter = new JComboBox<>(new FilterOption[]{
        new FilterOption("Semua stok", null), new FilterOption("Aman", "SAFE"),
        new FilterOption("Stok Rendah", "LOW"), new FilterOption("Habis", "OUT")});
    private final JComboBox<FilterOption> statusFilter = new JComboBox<>(new FilterOption[]{
        new FilterOption("Aktif", "ACTIVE"), new FilterOption("Nonaktif", "INACTIVE"),
        new FilterOption("Semua", "ALL")});
    private final JPanel states = new JPanel(new CardLayout());
    private final JPanel emptyState;
    private final JPanel errorState;
    private final Timer searchTimer;
    private final JScrollPane tableScroll;
    private int page;
    private int size = 20;
    private String sort = "namaBarang,asc";
    private String sortField = "namaBarang";
    private boolean ascending = true;
    private int requestSequence;
    private boolean updatingFilters;
    private final boolean canEdit;
    private final boolean owner;

    public ProductListPanel(ProductApi productApi, CategoryApi categoryApi, SupplierApi supplierApi) {
        this(productApi, categoryApi, supplierApi, null);
    }

    public ProductListPanel(ProductApi productApi, CategoryApi categoryApi, SupplierApi supplierApi,
            Consumer<ProductDto> onPurchase) {
        this(productApi, categoryApi, supplierApi, onPurchase, null, null);
    }

    public ProductListPanel(ProductApi productApi, CategoryApi categoryApi, SupplierApi supplierApi,
            Consumer<ProductDto> onPurchase, Consumer<ProductDto> onAdjustment, Consumer<ProductDto> onMovements) {
        this(productApi, categoryApi, supplierApi, onPurchase, onAdjustment, onMovements, true);
    }

    public ProductListPanel(ProductApi productApi, CategoryApi categoryApi, SupplierApi supplierApi,
            Consumer<ProductDto> onPurchase, Consumer<ProductDto> onAdjustment, Consumer<ProductDto> onMovements,
            boolean canEdit) {
        this(productApi, categoryApi, supplierApi, onPurchase, onAdjustment, onMovements, canEdit, null, null, false);
    }

    public ProductListPanel(ProductApi productApi, CategoryApi categoryApi, SupplierApi supplierApi,
            Consumer<ProductDto> onPurchase, Consumer<ProductDto> onAdjustment, Consumer<ProductDto> onMovements,
            boolean canEdit, Runnable showCategories, Runnable showSuppliers, boolean owner) {
        super("Data Barang", "Kelola barang, harga, dan stok minimum.");
        this.canEdit = canEdit;
        this.owner = owner;
        this.showCategories = showCategories;
        this.showSuppliers = showSuppliers;
        this.productApi = productApi;
        this.categoryApi = categoryApi;
        this.supplierApi = supplierApi;
        this.onPurchase = onPurchase;
        this.onAdjustment = onAdjustment;
        this.onMovements = onMovements;
        emptyState = new EmptyStatePanel("Barang belum ditemukan",
                canEdit ? "Gunakan Pembelian untuk menerima barang dari supplier." : "Coba ubah pencarian atau filter.",
                null, null);
        errorState = new JPanel(new BorderLayout());
        searchTimer = new Timer(350, event -> load(0));
        searchTimer.setRepeats(false);
        tableScroll = new JScrollPane(table);
        buildPage();
    }

    @Override public void onPageShown() {
        consumeDataStale();
        load(page);
        loadFilterOptions();
    }

    @Override protected boolean isAffected(AppEventBus.DataChanged event) { return true; }

    private void buildPage() {
        searchField.setToolTipText("Cari kode atau nama barang");
        searchField.getAccessibleContext().setAccessibleName("Cari kode atau nama barang");
        searchField.putClientProperty("JTextField.placeholderText", "Cari kode atau nama barang");
        searchField.addActionListener(event -> { searchTimer.stop(); load(0); });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { searchTimer.restart(); }
            @Override public void removeUpdate(DocumentEvent event) { searchTimer.restart(); }
            @Override public void changedUpdate(DocumentEvent event) { searchTimer.restart(); }
        });
        configureFilter(categoryFilter, "Kategori barang");
        configureFilter(supplierFilter, "Supplier pembelian terakhir");
        configureFilter(stockFilter, "Filter status stok");
        configureFilter(statusFilter, "Filter status barang");
        categoryFilter.setRenderer(new NamedItemRenderer<>(FilterOption::label, "Semua kategori"));
        supplierFilter.setRenderer(new NamedItemRenderer<>(FilterOption::label, "Semua supplier"));
        stockFilter.setRenderer(new NamedItemRenderer<>(FilterOption::label, "Semua stok"));
        statusFilter.setRenderer(new NamedItemRenderer<>(FilterOption::label, "Semua status"));
        categoryFilter.addItem(new FilterOption("Semua kategori", null));
        supplierFilter.addItem(new FilterOption("Semua supplier", null));
        for (JComboBox<FilterOption> filter : List.of(categoryFilter, supplierFilter, stockFilter, statusFilter)) {
            filter.addActionListener(event -> {
                if (!updatingFilters) load(0);
            });
        }

        JButton reset = new JButton("Reset");
        reset.setToolTipText("Bersihkan semua filter");
        reset.addActionListener(event -> resetFilters());
        JPanel filters = new JPanel(new WrappingFlowLayout());
        filters.setOpaque(false);
        filters.add(searchField);
        filters.add(categoryFilter);
        if (canEdit) filters.add(supplierFilter);
        filters.add(stockFilter);
        filters.add(statusFilter);
        filters.add(reset);
        if (canEdit) {
            configureCount(categoryCount, showCategories, filters);
            configureCount(supplierCount, showSuppliers, filters);
        }
        setFilter(filters);


        TableStyle.apply(table);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setFont(UiTypography.BODY);
        table.getTableHeader().setFont(UiTypography.TABLE_HEADER);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                int viewColumn = table.getTableHeader().columnAtPoint(event.getPoint());
                int column = viewColumn < 0 ? -1 : table.convertColumnIndexToModel(viewColumn);
                if (column >= 0 && column < SORT_FIELDS.length && SORT_FIELDS[column] != null) {
                    String field = SORT_FIELDS[column];
                    ascending = field.equals(sortField) ? !ascending : true;
                    sortField = field;
                    sort = field + "," + (ascending ? "asc" : "desc");
                    updateSortLabels();
                    load(0);
                }
            }
        });
        int[] widths = {UiSpacing.PRODUCT_CODE_COLUMN_WIDTH, UiSpacing.PRODUCT_NAME_COLUMN_WIDTH,
            UiSpacing.PRODUCT_CATEGORY_COLUMN_WIDTH, UiSpacing.PRODUCT_SUPPLIER_COLUMN_WIDTH,
            UiSpacing.PRODUCT_PRICE_COLUMN_WIDTH, UiSpacing.PRODUCT_PRICE_COLUMN_WIDTH,
            UiSpacing.PRODUCT_STOCK_COLUMN_WIDTH, UiSpacing.PRODUCT_MINIMUM_COLUMN_WIDTH,
            UiSpacing.PRODUCT_STATUS_COLUMN_WIDTH, UiSpacing.PRODUCT_ACTION_COLUMN_WIDTH};
        for (int column = 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(UIScale.scale(widths[column]));
        }
        for (int column = 4; column <= 7; column++) TableStyle.align(table, column, SwingConstants.RIGHT);
        TableStyle.align(table, 8, SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setMinWidth(UIScale.scale(96));
        table.getColumnModel().getColumn(7).setMinWidth(UIScale.scale(79));
        table.getColumnModel().getColumn(8).setMinWidth(UIScale.scale(101));
        table.getColumnModel().getColumn(9).setMinWidth(UIScale.scale(90));
        table.getColumnModel().getColumn(8).setCellRenderer(new StockBadgeRenderer());
        table.getColumnModel().getColumn(9).setCellRenderer(new ActionRenderer());
        table.getColumnModel().getColumn(9).setCellEditor(new ActionEditor());
        ProductCellRenderer cellRenderer = new ProductCellRenderer();
        for (int column : new int[]{0, 1, 2, 3, 4, 5, 6, 7}) {
            table.getColumnModel().getColumn(column).setCellRenderer(cellRenderer);
        }
        if (!canEdit) {
            for (int column : new int[]{9, 4, 3}) table.removeColumn(table.getColumnModel().getColumn(column));
        }
        tableScroll.setBorder(null);
        states.add(new LoadingOverlay("Memuat barang…"), "loading");
        states.add(TableStyle.surface(tableScroll), "table");
        states.add(emptyState, "empty");
        states.add(errorState, "error");
        setContent(states);
        ((CardLayout) states.getLayout()).show(states, "table");

        pagination.setOnPageChanged((nextPage, nextSize) -> {
            size = nextSize;
            load(nextPage);
        });
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(pagination, BorderLayout.EAST);
        setFooter(footer);
        updateSortLabels();
    }

    private void configureFilter(JComboBox<FilterOption> filter, String accessibleName) {
        filter.setFocusable(true);
        filter.setToolTipText(accessibleName);
        filter.getAccessibleContext().setAccessibleName(accessibleName);
    }

    private void configureCount(JButton chip, Runnable navigate, JPanel filters) {
        if (navigate == null) return;
        PillButton.small(chip, "soft");
        chip.setIcon(PillButton.outlineIcon(chip == categoryCount ? "category.svg" : "supplier.svg", UiColors.PRIMARY));
        chip.setPreferredSize(null);
        chip.setVisible(false);
        chip.addActionListener(event -> navigate.run());
        filters.add(chip);
    }

    private void showCount(JButton chip, long count, String noun, Runnable navigate) {
        if (navigate == null) return;
        chip.setText(count + " " + noun);
        chip.setVisible(true);
    }

    private void loadFilterOptions() {
        Long selectedCategory = selectedId(categoryFilter);
        Long selectedSupplier = selectedId(supplierFilter);
        new SwingTask<>(() -> new FilterData(
                categoryApi.findAll("", "ACTIVE", 0, 100, "namaKategori,asc"),
                canEdit ? supplierApi.findAll("", "ALL", 0, 100, "namaSupplier,asc") : null), result -> {
            updatingFilters = true;
            try {
                categoryFilter.removeAllItems();
                categoryFilter.addItem(new FilterOption("Semua kategori", null));
                result.categories().content().forEach(category -> categoryFilter.addItem(
                        new FilterOption(category.namaKategori(), category.id())));
                restoreFilter(categoryFilter, selectedCategory);
                supplierFilter.removeAllItems();
                supplierFilter.addItem(new FilterOption("Semua supplier", null));
                if (result.suppliers() != null) {
                    result.suppliers().content().forEach(supplier -> supplierFilter.addItem(
                            new FilterOption(supplier.namaSupplier(), supplier.id())));
                    showCount(supplierCount, result.suppliers().totalElements(), "Supplier", showSuppliers);
                }
                showCount(categoryCount, result.categories().totalElements(), "Kategori", showCategories);
                restoreFilter(supplierFilter, selectedSupplier);
            } finally {
                updatingFilters = false;
            }
        }, throwable -> Toast.show(getRootPane().getLayeredPane(),
                "Filter kategori atau supplier gagal dimuat.", Toast.Type.WARNING), () -> { }).execute();
    }

    private void resetFilters() {
        updatingFilters = true;
        searchField.setText("");
        categoryFilter.setSelectedIndex(0);
        supplierFilter.setSelectedIndex(0);
        stockFilter.setSelectedIndex(0);
        statusFilter.setSelectedIndex(0);
        updatingFilters = false;
        load(0);
    }

    private void load(int requestedPage) {
        page = requestedPage;
        int sequence = ++requestSequence;
        long loadingToken = loadingDelay.begin(() -> {
            if (sequence == requestSequence) {
                ((CardLayout) states.getLayout()).show(states, "loading");
                setFooter(null);
            }
        });
        new SwingTask<>(() -> productApi.findAll(searchField.getText().trim(), selectedId(categoryFilter),
                selectedId(supplierFilter), selectedValue(stockFilter), selectedValue(statusFilter),
                requestedPage, size, sort), result -> {
            loadingDelay.cancel(loadingToken);
            if (sequence == requestSequence) showResults(result);
        }, throwable -> {
            loadingDelay.cancel(loadingToken);
            if (sequence == requestSequence) showError(throwable);
        }, () -> { }).execute();
    }

    private void restoreFilter(JComboBox<FilterOption> filter, Long selectedId) {
        if (selectedId == null) {
            filter.setSelectedIndex(0);
            return;
        }
        for (int index = 1; index < filter.getItemCount(); index++) {
            if (selectedId.equals(filter.getItemAt(index).value())) {
                filter.setSelectedIndex(index);
                return;
            }
        }
        filter.setSelectedIndex(0);
    }

    private Long selectedId(JComboBox<FilterOption> combo) {
        Object selected = combo.getSelectedItem();
        return selected instanceof FilterOption option && option.value() instanceof Long id ? id : null;
    }

    private String selectedValue(JComboBox<FilterOption> combo) {
        Object selected = combo.getSelectedItem();
        return selected instanceof FilterOption option && option.value() instanceof String value ? value : null;
    }

    private void showResults(PageDto<ProductDto> result) {
        tableModel.setRows(result.content());
        if (result.content().isEmpty()) {
            ((CardLayout) states.getLayout()).show(states, "empty");
        } else {
            ((CardLayout) states.getLayout()).show(states, "table");
        }
        pagination.setPage(result.page(), result.size(), result.totalElements(), result.totalPages());
        setFooter(result.totalElements() > 0 ? pagination : null);
    }

    private void showError(Throwable throwable) {
        String message = throwable instanceof ApiException exception
                ? exception.getMessage() : "Periksa koneksi server lalu coba lagi.";
        errorState.removeAll();
        errorState.setLayout(new BorderLayout());
        errorState.add(new ErrorStatePanel(message, () -> load(page)), BorderLayout.CENTER);
        errorState.revalidate();
        errorState.repaint();
        ((CardLayout) states.getLayout()).show(states, "error");
        setFooter(null);
    }

    private void updateSortLabels() {
        for (int column = 0; column < SORT_FIELDS.length; column++) {
            String field = SORT_FIELDS[column];
            if (field == null) continue;
            String title = COLUMNS[column];
            if (field.equals(sortField)) title += ascending ? " (A-Z)" : " (Z-A)";
            int view = table.convertColumnIndexToView(column);
            if (view >= 0) table.getColumnModel().getColumn(view).setHeaderValue(title);
        }
        table.getTableHeader().repaint();
    }

    private void editProduct(ProductDto product) {
        if (!canEdit) return;
        ScrimDialog.show(new ProductFormDialog(product, () -> {
            AppEventBus.publish(AppEventBus.Kind.PRODUCT);
            Toast.show(getRootPane().getLayeredPane(),
                    "Barang berhasil diperbarui.", Toast.Type.SUCCESS);
        }));
    }

    private void changeStatus(ProductDto product) {
        boolean activate = "INACTIVE".equals(product.status());
        String action = activate ? "Aktifkan" : "Nonaktifkan";
        String nextStatus = activate ? "ACTIVE" : "INACTIVE";
        if (!ConfirmDialog.confirm(this, action + " barang?",
                "Barang '" + product.namaBarang() + "' akan " + (activate ? "diaktifkan" : "dinonaktifkan") + ".",
                action, !activate)) return;
        new SwingTask<>(() -> productApi.changeStatus(product.id(), nextStatus), result -> {
            AppEventBus.publish(AppEventBus.Kind.PRODUCT);
            Toast.show(getRootPane().getLayeredPane(), "Status barang berhasil diperbarui.", Toast.Type.SUCCESS);
        }, this::showError, () -> { }).execute();
    }

    private final class ProductFormDialog extends JDialog {
        private final ProductDto initialProduct;
        private final Runnable onSaved;
        private final JTextField code = new JTextField(24);
        private final JTextField name = new JTextField(24);
        private final JComboBox<CategoryOption> category = new JComboBox<>();
        private final JComboBox<String> unit = new JComboBox<>(new String[]{"pcs", "botol", "unit", "set", "liter"});
        private final MoneyField purchasePrice = new MoneyField();
        private final MoneyField salePrice = new MoneyField();
        private final JSpinner minimumStock = new JSpinner(new SpinnerNumberModel(0, 0, Integer.MAX_VALUE, 1));
        private final JLabel currentStock = new JLabel();
        private final JLabel priceWarning = new JLabel("Harga jual lebih rendah dari harga beli");
        private final JLabel historyInfo = new JLabel("Harga terkunci per barcode. Modal berbeda perlu barcode baru.");
        private final JLabel error = new JLabel(" ");
        private final JButton save = new JButton("Simpan");
        private boolean categoriesReady;
        private boolean productReady;

        private ProductFormDialog(ProductDto initialProduct, Runnable onSaved) {
            super((Window) SwingUtilities.getWindowAncestor(ProductListPanel.this),
                    "Ubah Barang", ModalityType.APPLICATION_MODAL);
            this.initialProduct = initialProduct;
            this.onSaved = onSaved;
            category.setRenderer(new NamedItemRenderer<>(CategoryOption::name, "Pilih kategori…"));
            buildDialog();
            loadFormData();
        }

        private void buildDialog() {
            JPanel form = new JPanel(new GridBagLayout());
            form.setBackground(UiColors.BG_SURFACE);
            form.setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.MD, UiSpacing.LG));
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.gridy = 0;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.anchor = GridBagConstraints.LINE_START;
            constraints.insets = new Insets(0, 0, UiSpacing.XS, 0);
            addField(form, constraints, "Kode Barang *", code);
            addField(form, constraints, "Nama Barang *", name);
            addField(form, constraints, "Kategori *", category);
            unit.setEditable(true);
            addField(form, constraints, "Satuan *", unit);
            purchasePrice.textField().setEditable(false);
            salePrice.textField().setEditable(false);
            addField(form, constraints, "Harga beli", purchasePrice);
            addField(form, constraints, "Harga eceran", salePrice);
            addField(form, constraints, "Harga berlaku", new JLabel(!initialProduct.hargaDisetujui()
                    ? "Menunggu Owner" : MoneyFormatter.format(initialProduct.effectivePrice())));
            priceWarning.setForeground(UiColors.LOW_STOCK);
            priceWarning.setBackground(UiColors.LOW_STOCK_BG);
            priceWarning.setOpaque(true);
            priceWarning.setBorder(BorderFactory.createEmptyBorder(UiSpacing.XS, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM));
            addField(form, constraints, "", priceWarning);
            addField(form, constraints, "Stok Minimum *", minimumStock);
            JLabel minInfo = new JLabel("Peringatan muncul saat stok sama atau di bawah angka ini.");
            minInfo.setFont(UiTypography.SMALL);
            minInfo.setForeground(UiColors.TEXT_SECONDARY);
            addField(form, constraints, "", minInfo);
            if (initialProduct != null) {
                addField(form, constraints, "Stok saat ini", currentStock);
            }
            historyInfo.setForeground(UiColors.INFO);
            historyInfo.setBackground(UiColors.INFO_BG);
            historyInfo.setOpaque(true);
            historyInfo.setBorder(BorderFactory.createEmptyBorder(UiSpacing.XS, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM));
            addField(form, constraints, "", historyInfo);
            error.setForeground(UiColors.DANGER);
            error.setFont(UiTypography.SMALL);
            addField(form, constraints, "", error);

            code.setToolTipText("Kode unik, maksimal 30 karakter");
            code.setDocument(new UppercaseDocument(30));
            code.getAccessibleContext().setAccessibleName("Kode barang wajib diisi");
            name.getAccessibleContext().setAccessibleName("Nama barang wajib diisi");
            category.getAccessibleContext().setAccessibleName("Kategori aktif wajib dipilih");
            unit.getAccessibleContext().setAccessibleName("Satuan wajib diisi");
            purchasePrice.textField().getAccessibleContext().setAccessibleName("Harga beli wajib diisi");
            salePrice.textField().getAccessibleContext().setAccessibleName("Harga jual wajib diisi");
            minimumStock.getAccessibleContext().setAccessibleName("Stok minimum, angka nol atau lebih");
            priceWarning.setVisible(false);
            purchasePrice.textField().getDocument().addDocumentListener(priceListener());
            salePrice.textField().getDocument().addDocumentListener(priceListener());

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiSpacing.SM, 0));
            actions.setOpaque(false);
            PillButton.style(save, "primary");
            JButton cancel = new JButton("Batal");
            cancel.addActionListener(event -> ScrimDialog.close(this));
            save.setEnabled(false);
            save.addActionListener(event -> submit());
            actions.add(cancel);
            actions.add(save);

            JPanel content = new JPanel(new BorderLayout());
            content.setBackground(UiColors.BG_SURFACE);
            content.add(new JScrollPane(form), BorderLayout.CENTER);
            content.add(actions, BorderLayout.SOUTH);
            setContentPane(content);
            setPreferredSize(new Dimension(UiSpacing.PRODUCT_DIALOG_WIDTH, UiSpacing.PRODUCT_DIALOG_HEIGHT));
            setMinimumSize(new Dimension(UiSpacing.PRODUCT_DIALOG_WIDTH, UiSpacing.PRODUCT_DIALOG_HEIGHT));
            getRootPane().setDefaultButton(save);
            getRootPane().registerKeyboardAction(event -> ScrimDialog.close(this), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);
            pack();
            setLocationRelativeTo(ProductListPanel.this);
        }

        private void addField(JPanel form, GridBagConstraints constraints, String label, Component field) {
            if (!label.isBlank()) {
                JLabel title = new JLabel(label);
                title.setFont(UiTypography.BODY);
                constraints.gridy++;
                constraints.insets = new Insets(UiSpacing.XS, 0, UiSpacing.XS, 0);
                form.add(title, constraints);
            }
            constraints.gridy++;
            constraints.insets = new Insets(0, 0, UiSpacing.SM, 0);
            if (field instanceof JComponent component) {
                component.setPreferredSize(new Dimension(0, UiSpacing.INPUT_HEIGHT));
            }
            form.add(field, constraints);
        }

        private DocumentListener priceListener() {
            return new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent event) { updatePriceWarning(); }
                @Override public void removeUpdate(DocumentEvent event) { updatePriceWarning(); }
                @Override public void changedUpdate(DocumentEvent event) { updatePriceWarning(); }
            };
        }

        private void updatePriceWarning() {
            try {
                priceWarning.setVisible(!purchasePrice.getText().isBlank() && !salePrice.getText().isBlank()
                        && salePrice.getValue().compareTo(purchasePrice.getValue()) < 0);
            } catch (NumberFormatException exception) {
                priceWarning.setVisible(false);
            }
            pack();
        }

        private void loadFormData() {
            new SwingTask<>(() -> categoryApi.findAll("", "ACTIVE", 0, 100, "namaKategori,asc").content(), result -> {
                category.removeAllItems();
                category.addItem(null);
                result.forEach(item -> category.addItem(new CategoryOption(item.id(), item.namaKategori())));
                categoriesReady = true;
                enableWhenReady();
            }, throwable -> {
                error.setText("Kategori gagal dimuat: " + readableError(throwable));
            }, () -> { }).execute();
            new SwingTask<>(() -> productApi.findById(initialProduct.id()), result -> {
                current = result;
                productReady = true;
                enableWhenReady();
            }, throwable -> error.setText("Detail barang gagal dimuat: " + readableError(throwable)), () -> { }).execute();
        }

        private ProductDto current;

        private String readableError(Throwable throwable) {
            return throwable instanceof ApiException apiException ? apiException.getMessage()
                    : "Periksa koneksi server lalu coba lagi.";
        }

        private void enableWhenReady() {
            if (categoriesReady && productReady) {
                populate(current);
                save.setEnabled(true);
            }
        }

        private void populate(ProductDto product) {
            code.setText(product.kodeBarang());
            code.setEnabled(false);
            name.setText(product.namaBarang());
            for (int index = 0; index < category.getItemCount(); index++) {
                CategoryOption option = category.getItemAt(index);
                if (option != null && option.id().equals(product.categoryId())) {
                    category.setSelectedIndex(index);
                    break;
                }
            }
            unit.setSelectedItem(product.satuan());
            purchasePrice.setValue(product.hargaBeli());
            salePrice.setValue(product.hargaJual());
            minimumStock.setValue(product.stokMinimum());
            currentStock.setText(product.stok() + " " + product.satuan() + " · Stok masuk melalui Pembelian");
            updatePriceWarning();
        }

        private void submit() {
            String codeValue = code.getText().trim();
            String nameValue = name.getText().trim();
            String unitValue = String.valueOf(unit.getEditor().getItem()).trim();
            if (nameValue.isBlank()) {
                error.setText("Nama barang wajib diisi.");
                name.requestFocusInWindow();
                return;
            }
            if (category.getSelectedItem() == null || !categoriesReady) {
                error.setText("Pilih kategori aktif terlebih dahulu.");
                category.requestFocusInWindow();
                return;
            }
            if (unitValue.isBlank()) {
                error.setText("Satuan wajib diisi.");
                unit.requestFocusInWindow();
                return;
            }
            BigDecimal buy;
            BigDecimal sell;
            try {
                buy = purchasePrice.getValue();
                sell = salePrice.getValue();
                if (buy.signum() < 0 || sell.signum() < 0) throw new NumberFormatException();
            } catch (NumberFormatException exception) {
                error.setText("Harga harus berupa angka dan tidak boleh negatif.");
                purchasePrice.requestFocusInWindow();
                return;
            }
            CategoryOption selectedCategory = (CategoryOption) category.getSelectedItem();
            if (selectedCategory == null) {
                error.setText("Pilih kategori barang.");
                category.requestFocusInWindow();
                return;
            }
            Long categoryId = selectedCategory.id();
            int min = (Integer) minimumStock.getValue();
            save.setEnabled(false);
            error.setText(" ");
            new SwingTask<>(() -> productApi.update(initialProduct.id(), new ProductUpdateRequest(nameValue, categoryId, unitValue, buy, sell, min)),
                    result -> {
                        ScrimDialog.close(this);
                        AppEventBus.publish(AppEventBus.Kind.PRODUCT);
                        onSaved.run();
                    }, throwable -> {
                        save.setEnabled(true);
                        if (throwable instanceof ApiException exception && "DUPLICATE_DATA".equals(exception.code())) {
                            error.setText("Kode barang " + codeValue + " sudah digunakan.");
                            code.requestFocusInWindow();
                        } else if (throwable instanceof ApiException exception && !exception.errors().isEmpty()) {
                            error.setText(exception.errors().get(0).message());
                        } else if (throwable instanceof ApiException exception
                                && "INVALID_TRANSACTION".equals(exception.code())) {
                            error.setText(exception.getMessage());
                        } else {
                            error.setText("Barang gagal disimpan. Periksa koneksi lalu coba lagi.");
                        }
                    }, () -> { }).execute();
        }
    }

    private final class ActionRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        private final JButton edit = new JButton("Ubah");
        private final JButton more = new JButton("⋯");

        private ActionRenderer() {
            super(new FlowLayout(FlowLayout.CENTER, UIScale.scale(UiSpacing.XS), UIScale.scale(UiSpacing.XS)));
            setOpaque(true);
            PillButton.small(edit, "outline");
            PillButton.small(more, "outline");
            more.setToolTipText("Aksi lain");
            add(edit);
            add(more);
        }

        @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                boolean focused, int row, int column) {
            ProductDto product = tableModel.rowAt(source.convertRowIndexToModel(row));
            edit.setText(actionLabel(product));
            edit.setToolTipText(actionLabel(product) + " · " + product.namaBarang());
            setBackground(rowColor(product, selected));
            return this;
        }
    }

    private final class ActionEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, UIScale.scale(UiSpacing.XS), UIScale.scale(UiSpacing.XS)));
        private final JButton edit = new JButton("Ubah");
        private final JButton more = new JButton("⋯");
        private ProductDto product;

        private ActionEditor() {
            PillButton.small(edit, "outline");
            PillButton.small(more, "outline");
            panel.add(edit);
            panel.add(more);
            edit.addActionListener(event -> {
                fireEditingStopped();
                if (owner) ScrimDialog.show(new PriceDialog(ProductListPanel.this, productApi, product));
                else editProduct(product);
            });
            more.addActionListener(event -> {
                showActions(product, more);
                fireEditingStopped();
            });
        }

        @Override public Component getTableCellEditorComponent(JTable source, Object value, boolean selected,
                int row, int column) {
            product = tableModel.rowAt(source.convertRowIndexToModel(row));
            edit.setText(actionLabel(product));
            return panel;
        }

        @Override public Object getCellEditorValue() { return null; }
    }

    private String actionLabel(ProductDto product) {
        if (!owner) return "Ubah";
        return product.hargaDisetujui() ? "Harga" : "Setujui";
    }

    private void showActions(ProductDto product, Component anchor) {
        JPopupMenu menu = new JPopupMenu();
        if (owner) {
            JMenuItem editData = new JMenuItem("Ubah data barang");
            editData.addActionListener(event -> editProduct(product));
            menu.add(editData);
        }
        JMenuItem movements = new JMenuItem("Lihat mutasi stok");
        movements.setEnabled(onMovements != null);
        movements.setToolTipText(onMovements == null ? "Segera tersedia" : "Lihat mutasi untuk " + product.namaBarang());
        movements.addActionListener(event -> onMovements.accept(product));
        menu.add(movements);
        JMenuItem history = new JMenuItem("Lihat riwayat harga");
        history.setEnabled(false);
        history.setToolTipText("Segera tersedia");
        menu.add(history);
        JMenuItem adjustment = new JMenuItem("Sesuaikan stok");
        adjustment.setEnabled(onAdjustment != null);
        adjustment.setToolTipText(onAdjustment == null ? "Segera tersedia" : "Sesuaikan " + product.namaBarang());
        adjustment.addActionListener(event -> onAdjustment.accept(product));
        menu.add(adjustment);
        JMenuItem purchase = new JMenuItem("Catat Pembelian");
        purchase.setEnabled(onPurchase != null && "ACTIVE".equals(product.status()));
        purchase.addActionListener(event -> onPurchase.accept(product));
        menu.add(purchase);
        menu.addSeparator();
        JMenuItem status = new JMenuItem("INACTIVE".equals(product.status()) ? "Aktifkan" : "Nonaktifkan");
        status.addActionListener(event -> changeStatus(product));
        menu.add(status);
        var position = SwingUtilities.convertPoint(anchor, 0, anchor.getHeight(), table);
        menu.show(table, position.x, position.y);
    }

    private Color rowColor(ProductDto product, boolean selected) {
        if (selected) return table.getSelectionBackground();
        if ("INACTIVE".equals(product.status())) return UiColors.INACTIVE_BG;
        if (product.stok() == 0) return UiColors.DANGER_BG;
        if (product.lowStock()) return UiColors.LOW_STOCK_BG;
        return table.getBackground();
    }

    private final class ProductCellRenderer extends TableStyle.CellRenderer {
        private ProductCellRenderer() {
            setHorizontalAlignment(SwingConstants.LEADING);
        }

        @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                boolean focused, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focused, row, column);
            setHorizontalAlignment(SwingConstants.LEADING);
            ProductDto product = tableModel.rowAt(source.convertRowIndexToModel(row));
            setBackground(rowColor(product, selected));
            setForeground(selected ? source.getSelectionForeground()
                    : "INACTIVE".equals(product.status()) ? UiColors.TEXT_SECONDARY : UiColors.TEXT_PRIMARY);
            int modelColumn = source.convertColumnIndexToModel(column);
            setFont(switch (modelColumn) {
                case 0 -> UiTypography.CODE;
                case 1, 5, 6 -> UiTypography.BODY.deriveFont(java.awt.Font.BOLD);
                default -> UiTypography.BODY;
            });
            setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SM, 0, UiSpacing.SM));
            switch (modelColumn) {
                case 0 -> setText(product.kodeBarang());
                case 1 -> setText(product.namaBarang());
                case 2 -> setText(product.namaKategori());
                case 3 -> setText(product.namaSupplierTerakhir() == null ? "—" : product.namaSupplierTerakhir());
                case 4 -> {
                    setText(MoneyFormatter.format(product.hargaBeli()));
                    setHorizontalAlignment(SwingConstants.RIGHT);
                }
                case 5 -> {
                    setText(product.hargaDisetujui() ? MoneyFormatter.format(product.effectivePrice()) : "Menunggu Owner");
                    if (!product.hargaDisetujui()) setForeground(UiColors.LOW_STOCK);
                    else if (product.hargaDiskon() != null) setForeground(UiColors.SUCCESS);
                    setHorizontalAlignment(SwingConstants.RIGHT);
                }
                case 6 -> {
                    setText(product.stok() + " " + product.satuan());
                    setHorizontalAlignment(SwingConstants.RIGHT);
                }
                case 7 -> {
                    setText(Integer.toString(product.stokMinimum()));
                    setHorizontalAlignment(SwingConstants.RIGHT);
                }
                default -> { }
            }
            setToolTipText(TableStyle.tooltip(source, this, column));
            return this;
        }
    }

    private static final class ProductTableModel extends AbstractTableModel {
        private List<ProductDto> rows = List.of();
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int column) { return COLUMNS[column]; }
        @Override public Object getValueAt(int row, int column) {
            ProductDto product = rows.get(row);
            if (column == 8) {
                return new StockBadgeRenderer.StockStatus(product.stok(), product.stokMinimum(),
                        product.lowStock(), "ACTIVE".equals(product.status()));
            }
            return product;
        }
        @Override public Class<?> getColumnClass(int column) {
            return column == 8 ? StockBadgeRenderer.StockStatus.class : column == 9 ? ProductDto.class : String.class;
        }
        @Override public boolean isCellEditable(int row, int column) { return column == 9; }
        private ProductDto rowAt(int row) { return rows.get(row); }
        private void setRows(List<ProductDto> rows) { this.rows = List.copyOf(rows); fireTableDataChanged(); }
    }

    private static final class UppercaseDocument extends javax.swing.text.PlainDocument {
        private final int maxLength;
        private UppercaseDocument(int maxLength) { this.maxLength = maxLength; }
        @Override public void insertString(int offset, String value, javax.swing.text.AttributeSet attributes)
                throws javax.swing.text.BadLocationException {
            if (value == null) return;
            String upper = value.toUpperCase(java.util.Locale.ROOT);
            if (getLength() + upper.length() <= maxLength) super.insertString(offset, upper, attributes);
        }
    }

    private record FilterOption(String label, Object value) {
        @Override public String toString() { return label; }
    }

    private record CategoryOption(Long id, String name) {
        @Override public String toString() { return name; }
    }

    private record FilterData(PageDto<CategoryDto> categories, PageDto<SupplierDto> suppliers) { }
}
