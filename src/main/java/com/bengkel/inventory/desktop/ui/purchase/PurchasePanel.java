package com.bengkel.inventory.desktop.ui.purchase;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.ProductApi;
import com.bengkel.inventory.desktop.api.PurchaseApi;
import com.bengkel.inventory.desktop.api.SupplierApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.bengkel.inventory.desktop.dto.PurchaseCreateRequest;
import com.bengkel.inventory.desktop.dto.PurchaseDetailDto;
import com.bengkel.inventory.desktop.dto.PurchaseDetailItemDto;
import com.bengkel.inventory.desktop.dto.PurchaseDto;
import com.bengkel.inventory.desktop.dto.PurchaseItemRequest;
import com.bengkel.inventory.desktop.dto.SupplierDto;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.ErrorStatePanel;
import com.bengkel.inventory.desktop.ui.component.LoadingOverlay;
import com.bengkel.inventory.desktop.ui.component.LoadingDelay;
import com.bengkel.inventory.desktop.ui.component.MoneyField;
import com.bengkel.inventory.desktop.ui.component.NamedItemRenderer;
import com.bengkel.inventory.desktop.ui.component.PaginationBar;
import com.bengkel.inventory.desktop.ui.component.ProductComboBox;
import com.bengkel.inventory.desktop.ui.component.Toast;
import com.bengkel.inventory.desktop.util.DateFormatter;
import com.bengkel.inventory.desktop.util.MoneyFormatter;
import com.bengkel.inventory.desktop.util.SwingTask;
import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;

public class PurchasePanel extends BasePagePanel {

    private static final String LIST = "list";
    private static final String FORM = "form";
    private static final String[] COLUMNS = {"No. Transaksi", "Tanggal", "Supplier", "Jumlah Barang", "Total", "Status", "Aksi"};
    private static final String[] SORT_FIELDS = {"nomorTransaksi", "tanggal", "namaSupplier", null, "total", null, null};
    private final PurchaseApi purchaseApi;
    private final SupplierApi supplierApi;
    private final ProductApi productApi;
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pages = new JPanel(pageLayout);
    private final JPanel states = new JPanel(new CardLayout());
    private final PurchaseTableModel tableModel = new PurchaseTableModel();
    private final JTable table = new JTable(tableModel);
    private final PaginationBar pagination = new PaginationBar();
    private final JTextField keyword = new JTextField(18);
    private final JComboBox<SupplierOption> supplierFilter = new JComboBox<>();
    private final DatePicker startFilter = datePicker();
    private final DatePicker endFilter = datePicker();
    private final JComboBox<SupplierOption> supplier = new JComboBox<>();
    private final DatePicker purchaseDate = datePicker();
    private final ProductComboBox product = new ProductComboBox();
    private final JTextField quantity = new JTextField("1", 7);
    private final MoneyField purchasePrice = new MoneyField();
    private final JLabel priceNotice = new JLabel(" ");
    private final PurchaseItemsModel itemsModel = new PurchaseItemsModel();
    private final JTable itemsTable = new JTable(itemsModel);
    private final JLabel kindCount = new JLabel("0 jenis barang");
    private final JLabel totalLabel = new JLabel(MoneyFormatter.format(BigDecimal.ZERO));
    private final JButton saveButton = new JButton("Simpan Pembelian");
    private final JButton addItemButton = new JButton("Tambah ke Daftar");
    private final JButton cancelButton = new JButton("Batal");
    private final JButton createButton = new JButton("Pembelian Baru");
    private final LoadingDelay loadingDelay = new LoadingDelay(300);
    private List<SupplierDto> suppliers = List.of();
    private List<ProductDto> products = List.of();
    private int page;
    private int size = 20;
    private String sort = "tanggal,desc";
    private String sortField = "tanggal";
    private boolean ascending = false;
    private int requestSequence;
    private boolean saving;
    private Runnable onCloseForm = () -> { };
    private boolean timeoutUncertain;
    private Long pendingProductId;
    private boolean updatingSupplierFilter;
    private int formVersion;
    private boolean draftActive;
    private boolean formOpen;
    private boolean productsStale = true;
    private boolean suppliersStale = true;

    public PurchasePanel(PurchaseApi purchaseApi, SupplierApi supplierApi, ProductApi productApi) {
        super("Pembelian", "Catat dan telusuri pembelian barang.");
        this.purchaseApi = purchaseApi;
        this.supplierApi = supplierApi;
        this.productApi = productApi;
        buildList();
        buildForm();
        pages.add(states, LIST);
        pages.add(buildPurchaseForm(), FORM);
        setContent(pages);
    }

    private void buildList() {
        createButton.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        createButton.addActionListener(event -> {
            if (timeoutUncertain) {
                timeoutUncertain = false;
                pageLayout.show(pages, FORM);
            } else {
                openNewPurchase(null);
            }
        });
        setHeaderAction(createButton);

        keyword.putClientProperty("JTextField.placeholderText", "Cari nomor transaksi");
        keyword.getAccessibleContext().setAccessibleName("Cari nomor transaksi pembelian");
        keyword.addActionListener(event -> load(0));
        supplierFilter.addItem(new SupplierOption(null, "Semua supplier"));
        supplierFilter.setRenderer(new NamedItemRenderer<>(SupplierOption::label, "Semua supplier"));
        supplierFilter.addActionListener(event -> {
            if (!updatingSupplierFilter) load(0);
        });
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, UiSpacing.SM, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Periode"));
        filters.add(startFilter);
        filters.add(new JLabel("sampai"));
        filters.add(endFilter);
        filters.add(supplierFilter);
        filters.add(keyword);
        JButton apply = new JButton("Tampilkan");
        apply.addActionListener(event -> load(0));
        filters.add(apply);
        setFilter(filters);
        startFilter.setDate(LocalDate.now().withDayOfMonth(1));
        endFilter.setDate(LocalDate.now());

        table.setRowHeight(UiSpacing.NAVIGATION_ITEM_HEIGHT);
        com.bengkel.inventory.desktop.ui.component.TableStyle.apply(table);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setFont(UiTypography.BODY);
        table.getTableHeader().setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                int column = table.getTableHeader().columnAtPoint(event.getPoint());
                if (column >= 0 && SORT_FIELDS[column] != null) {
                    String field = SORT_FIELDS[column];
                    ascending = field.equals(sortField) ? !ascending : true;
                    sortField = field;
                    sort = field + "," + (ascending ? "asc" : "desc");
                    updateSortLabels();
                    load(0);
                }
            }
        });
        table.getColumnModel().getColumn(0).setPreferredWidth(190);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(220);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);
        table.getColumnModel().getColumn(5).setPreferredWidth(100);
        table.getColumnModel().getColumn(6).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                    boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SM, 0, UiSpacing.SM));
                setText(MoneyFormatter.format((BigDecimal) value));
                return this;
            }
        });
        table.getColumnModel().getColumn(6).setCellRenderer(new JButtonRenderer());
        table.getColumnModel().getColumn(6).setCellEditor(new DetailEditor());
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    showDetail(tableModel.rowAt(table.convertRowIndexToModel(table.getSelectedRow())));
                }
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        states.add(new LoadingOverlay("Memuat pembelian…"), "loading");
        states.add(com.bengkel.inventory.desktop.ui.component.TableStyle.surface(scroll), "table");
        states.add(new JPanel(new BorderLayout()), "empty");
        states.add(new JPanel(new BorderLayout()), "error");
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

    private void buildForm() {
        purchaseDate.setDate(LocalDate.now());
        supplier.setToolTipText("Pilih supplier aktif");
        supplier.setRenderer(new NamedItemRenderer<>(SupplierOption::label, "Pilih supplier…"));
        supplier.getAccessibleContext().setAccessibleName("Supplier pembelian wajib dipilih");
        product.setMaximumRowCount(12);
        product.getAccessibleContext().setAccessibleName("Cari barang berdasarkan kode atau nama");
        purchasePrice.textField().setToolTipText("Harga beli per satuan");
        purchasePrice.textField().getAccessibleContext().setAccessibleName("Harga beli");
        purchasePrice.textField().getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent event) { updatePriceNotice(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent event) { updatePriceNotice(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent event) { updatePriceNotice(); }
        });
        product.addActionListener(event -> updateSelectedProductPrice());
        addItemButton.addActionListener(event -> addSelectedProduct());
        quantity.addActionListener(event -> addSelectedProduct());
        purchasePrice.textField().addActionListener(event -> addSelectedProduct());
        saveButton.addActionListener(event -> savePurchase());
        cancelButton.addActionListener(event -> closeForm());

        itemsTable.setRowHeight(UiSpacing.NAVIGATION_ITEM_HEIGHT);
        com.bengkel.inventory.desktop.ui.component.TableStyle.apply(itemsTable);
        itemsTable.setFillsViewportHeight(true);
        itemsTable.setFont(UiTypography.BODY);
        itemsTable.getTableHeader().setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        itemsTable.getTableHeader().setReorderingAllowed(false);
        itemsTable.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                    boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SM, 0, UiSpacing.SM));
                setText(MoneyFormatter.format((BigDecimal) value));
                return this;
            }
        });
        itemsTable.getColumnModel().getColumn(4).setCellEditor(new DefaultCellEditor(new JTextField()));
        itemsTable.getColumnModel().getColumn(4).setCellRenderer(moneyCellRenderer());
        itemsTable.getColumnModel().getColumn(6).setCellRenderer(new JButtonRenderer("Hapus"));
        itemsTable.getColumnModel().getColumn(6).setCellEditor(new RemoveItemEditor());
        itemsTable.getColumnModel().getColumn(4).setPreferredWidth(135);
        itemsTable.getColumnModel().getColumn(5).setPreferredWidth(145);
        itemsTable.getColumnModel().getColumn(6).setPreferredWidth(85);
    }

    private JComponent buildPurchaseForm() {
        JPanel page = new JPanel(new BorderLayout(UiSpacing.MD, UiSpacing.MD));
        page.setOpaque(false);
        page.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, 0, 0, 0));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel title = new JLabel("Pembelian Baru");
        title.setFont(UiTypography.SECTION_TITLE);
        title.setForeground(UiColors.TEXT_PRIMARY);
        JButton back = new JButton("Kembali ke daftar");
        back.addActionListener(event -> closeForm());
        heading.add(title, BorderLayout.WEST);
        heading.add(back, BorderLayout.EAST);
        page.add(heading, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new javax.swing.BoxLayout(body, javax.swing.BoxLayout.Y_AXIS));
        body.setOpaque(false);
        JPanel meta = cardPanel();
        meta.setLayout(new GridBagLayout());
        GridBagConstraints c = constraints();
        addField(meta, c, 0, 0, "Supplier *", supplier);
        addField(meta, c, 1, 0, "Tanggal *", purchaseDate);
        JLabel autoNumber = new JLabel("Dibuat otomatis setelah disimpan");
        autoNumber.setFont(UiTypography.BODY);
        autoNumber.setForeground(UiColors.TEXT_SECONDARY);
        addField(meta, c, 0, 1, "No. Transaksi", autoNumber);
        body.add(meta);
        body.add(Box.createVerticalStrut(UiSpacing.SM));

        JPanel itemEntry = cardPanel();
        itemEntry.setLayout(new GridBagLayout());
        c = constraints();
        addField(itemEntry, c, 0, 0, "Barang", product);
        addField(itemEntry, c, 1, 0, "Jumlah", quantity);
        addField(itemEntry, c, 2, 0, "Harga Beli", purchasePrice);
        c.gridx = 3;
        c.gridy = 1;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.LINE_END;
        itemEntry.add(addItemButton, c);
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 4;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        priceNotice.setFont(UiTypography.SMALL);
        priceNotice.setForeground(UiColors.LOW_STOCK);
        itemEntry.add(priceNotice, c);
        body.add(itemEntry);
        body.add(Box.createVerticalStrut(UiSpacing.SM));

        JPanel details = cardPanel();
        details.setLayout(new BorderLayout(UiSpacing.SM, UiSpacing.SM));
        JLabel detailsTitle = new JLabel("Daftar Barang");
        detailsTitle.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        details.add(detailsTitle, BorderLayout.NORTH);
        JScrollPane itemScroll = new JScrollPane(itemsTable);
        itemScroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        itemScroll.setPreferredSize(new Dimension(0, UiSpacing.PURCHASE_TABLE_HEIGHT));
        details.add(itemScroll, BorderLayout.CENTER);
        JPanel summary = new JPanel(new GridBagLayout());
        summary.setOpaque(false);
        GridBagConstraints summaryC = constraints();
        summaryC.gridx = 0;
        summaryC.gridy = 0;
        summaryC.weightx = 1;
        summaryC.anchor = GridBagConstraints.LINE_END;
        summary.add(kindCount, summaryC);
        summaryC.gridy++;
        JLabel totalCaption = new JLabel("TOTAL PEMBELIAN");
        totalCaption.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        summary.add(totalCaption, summaryC);
        summaryC.gridx = 1;
        summaryC.gridy = 1;
        summaryC.weightx = 0;
        summaryC.insets = new Insets(0, UiSpacing.MD, 0, 0);
        totalLabel.setFont(UiTypography.SECTION_TITLE.deriveFont(22f));
        totalLabel.setForeground(UiColors.TEXT_PRIMARY);
        summary.add(totalLabel, summaryC);
        summaryC.gridx = 0;
        summaryC.gridy = 2;
        summaryC.gridwidth = 2;
        summaryC.insets = new Insets(UiSpacing.XS, 0, 0, 0);
        JLabel estimate = new JLabel("Perkiraan, dihitung ulang saat disimpan");
        estimate.setFont(UiTypography.SMALL);
        estimate.setForeground(UiColors.TEXT_SECONDARY);
        summary.add(estimate, summaryC);
        details.add(summary, BorderLayout.SOUTH);
        details.setPreferredSize(new Dimension(0, UiSpacing.PURCHASE_DETAILS_HEIGHT));
        body.add(details);
        JScrollPane bodyScroll = new JScrollPane(body);
        bodyScroll.setBorder(null);
        bodyScroll.setOpaque(false);
        bodyScroll.getViewport().setOpaque(false);
        bodyScroll.getVerticalScrollBar().setUnitIncrement(UiSpacing.MD);
        page.add(bodyScroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiSpacing.SM, 0));
        actions.setOpaque(false);
        actions.add(cancelButton);
        actions.add(saveButton);
        JPanel actionRow = new JPanel(new BorderLayout());
        actionRow.setOpaque(false);
        actionRow.add(actions, BorderLayout.EAST);
        page.add(actionRow, BorderLayout.SOUTH);
        page.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke("control S"), "save-purchase");
        page.getActionMap().put("save-purchase", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) { savePurchase(); }
        });
        return page;
    }

    private void addField(JPanel panel, GridBagConstraints c, int column, int row, String label, Component field) {
        c.gridx = column;
        c.gridy = row * 2;
        c.weightx = 1;
        c.gridwidth = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        JLabel caption = new JLabel(label);
        caption.setFont(UiTypography.SMALL);
        caption.setForeground(UiColors.TEXT_SECONDARY);
        c.insets = new Insets(UiSpacing.XS, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM);
        panel.add(caption, c);
        c.gridy++;
        c.insets = new Insets(0, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM);
        panel.add((Component) field, c);
    }

    private GridBagConstraints constraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(UiSpacing.XS, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        return c;
    }

    private JPanel cardPanel() {
        JPanel card = new JPanel();
        card.setBackground(UiColors.BG_SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM)));
        return card;
    }

    private static DatePicker datePicker() {
        DatePickerSettings settings = new DatePickerSettings();
        settings.setLocale(Locale.forLanguageTag("id-ID"));
        return new DatePicker(settings);
    }

    private void loadSuppliers() {
        new SwingTask<>(() -> supplierApi.findAll("", "ACTIVE", 0, 100, "namaSupplier,asc"), result -> {
            suppliers = result.content();
            updatingSupplierFilter = true;
            try {
                supplierFilter.removeAllItems();
                supplierFilter.addItem(new SupplierOption(null, "Semua supplier"));
                suppliers.forEach(value -> supplierFilter.addItem(new SupplierOption(value.id(), value.namaSupplier())));
            } finally {
                updatingSupplierFilter = false;
            }
            supplier.removeAllItems();
            supplier.addItem(null);
            suppliers.forEach(value -> supplier.addItem(new SupplierOption(value.id(), value.namaSupplier())));
            suppliersStale = false;
        }, throwable -> Toast.show(getRootPane().getLayeredPane(), "Daftar supplier gagal dimuat.", Toast.Type.WARNING), () -> { }).execute();
    }

    private void loadProducts() {
        int version = formVersion;
        new SwingTask<>(() -> {
            List<ProductDto> result = new ArrayList<>();
            int current = 0;
            int total;
            do {
                PageDto<ProductDto> batch = productApi.findAll("", null, null, null, "ACTIVE", current, 100, "namaBarang,asc");
                result.addAll(batch.content());
                total = batch.totalPages();
                current++;
            } while (current < total);
            return List.copyOf(result);
        }, result -> {
            products = result;
            product.setProducts(result);
            productsStale = false;
            if (version == formVersion && pendingProductId != null) {
                result.stream().filter(value -> value.id().equals(pendingProductId)).findFirst().ifPresent(value -> {
                    product.setSelectedItem(value);
                    purchasePrice.setValue(value.hargaBeli());
                    itemsModel.add(value, 1, value.hargaBeli());
                });
                pendingProductId = null;
            }
            if (version == formVersion && product.getItemCount() > 0) updateSelectedProductPrice();
        }, throwable -> Toast.show(getRootPane().getLayeredPane(), "Daftar barang gagal dimuat.", Toast.Type.WARNING), () -> { }).execute();
    }

    public void openNewPurchase(ProductDto initialProduct) {
        formVersion++;
        draftActive = true;
        formOpen = true;
        pendingProductId = initialProduct == null ? null : initialProduct.id();
        createButton.setText("Pembelian Baru");
        loadProducts();
        supplier.setSelectedIndex(0);
        purchaseDate.setDate(LocalDate.now());
        itemsModel.clear();
        setFormEnabled(true);
        setHeaderAction(null);
        setFilterAreaVisible(false);
        setFooter(null);
        pageLayout.show(pages, FORM);
        if (initialProduct != null) {
            product.setSelectedItem(initialProduct);
            purchasePrice.setValue(initialProduct.hargaBeli());
        }
        product.requestFocusInWindow();
    }

    public void setOnCloseForm(Runnable onCloseForm) {
        this.onCloseForm = onCloseForm == null ? () -> { } : onCloseForm;
    }

    @Override protected boolean isAffected(AppEventBus.DataChanged event) {
        return switch (event.jenis()) {
            case PRODUCT, STOCK, SUPPLIER, PURCHASE -> true;
            case CATEGORY, SALE -> false;
        };
    }

    @Override public boolean onDataChanged(AppEventBus.DataChanged event) {
        boolean affected = super.onDataChanged(event);
        if (event.jenis() == AppEventBus.Kind.PRODUCT || event.jenis() == AppEventBus.Kind.STOCK) productsStale = true;
        if (event.jenis() == AppEventBus.Kind.SUPPLIER) suppliersStale = true;
        return affected;
    }

    @Override protected void refreshData() {
        if (suppliersStale) loadSuppliers();
        if (formOpen && productsStale) loadProducts();
        if (!formOpen) load(page);
    }

    private void updateSelectedProductPrice() {
        ProductDto selected = selectedProduct();
        if (selected == null) return;
        purchasePrice.setValue(selected.hargaBeli());
        updatePriceNotice();
    }

    private void updatePriceNotice() {
        ProductDto selected = selectedProduct();
        if (selected == null || purchasePrice.getText().isBlank()) {
            priceNotice.setText(" ");
            return;
        }
        try {
            BigDecimal current = purchasePrice.getValue();
            priceNotice.setText(current.compareTo(selected.hargaBeli()) == 0 ? " "
                    : "ⓘ Harga terakhir " + MoneyFormatter.format(selected.hargaBeli())
                    + ". Perubahan akan tercatat di riwayat harga.");
        } catch (NumberFormatException exception) {
            priceNotice.setText("Harga beli harus berupa angka yang valid.");
        }
    }

    private ProductDto selectedProduct() {
        return product.getSelectedProduct();
    }

    private void addSelectedProduct() {
        ProductDto selected = selectedProduct();
        if (selected == null) {
            Toast.show(getRootPane().getLayeredPane(), "Pilih barang dari daftar terlebih dahulu.", Toast.Type.WARNING);
            product.requestFocusInWindow();
            return;
        }
        int amount;
        BigDecimal price;
        try {
            amount = Integer.parseInt(quantity.getText().trim());
            price = purchasePrice.getValue();
            if (amount <= 0 || price.signum() < 0) throw new NumberFormatException();
        } catch (NumberFormatException exception) {
            Toast.show(getRootPane().getLayeredPane(), "Jumlah harus lebih dari 0 dan harga tidak boleh negatif.", Toast.Type.WARNING);
            quantity.requestFocusInWindow();
            return;
        }
        itemsModel.add(selected, amount, price);
        if (price.compareTo(selected.hargaBeli()) != 0) {
            priceNotice.setText("Harga terakhir " + MoneyFormatter.format(selected.hargaBeli())
                    + ". Perubahan akan tercatat di riwayat harga.");
        } else {
            priceNotice.setText(" ");
        }
        quantity.setText("1");
        itemsTable.revalidate();
        product.requestFocusInWindow();
    }

    private void closeForm() {
        if (saving) return;
        if (draftActive && !ConfirmDialog.confirm(this, "Tinggalkan pembelian?",
                "Data pembelian yang belum disimpan akan dihapus.", "Tinggalkan", true)) return;
        itemsModel.clear();
        formVersion++;
        draftActive = false;
        timeoutUncertain = false;
        formOpen = false;
        pageLayout.show(pages, LIST);
        restoreListChrome();
        onCloseForm.run();
    }

    private void restoreListChrome() {
        setHeaderAction(createButton);
        setFilterAreaVisible(true);
    }

    private void savePurchase() {
        if (saving) return;
        if (supplier.getSelectedItem() == null) {
            Toast.show(getRootPane().getLayeredPane(), "Pilih supplier terlebih dahulu.", Toast.Type.WARNING);
            supplier.requestFocusInWindow();
            return;
        }
        if (purchaseDate.getDate() == null) {
            Toast.show(getRootPane().getLayeredPane(), "Tanggal pembelian wajib diisi.", Toast.Type.WARNING);
            purchaseDate.requestFocusInWindow();
            return;
        }
        if (itemsModel.rows.isEmpty()) {
            Toast.show(getRootPane().getLayeredPane(), "Tambahkan minimal satu barang.", Toast.Type.WARNING);
            product.requestFocusInWindow();
            return;
        }
        if (itemsTable.isEditing() && !itemsTable.getCellEditor().stopCellEditing()) return;
        SupplierOption selectedSupplier = (SupplierOption) supplier.getSelectedItem();
        BigDecimal estimate = itemsModel.total();
        if (!ConfirmDialog.confirm(this, "Simpan pembelian?",
                itemsModel.rows.size() + " barang · " + MoneyFormatter.format(estimate) + ". Stok akan bertambah.",
                "Simpan", false)) return;
        PurchaseCreateRequest request = new PurchaseCreateRequest(selectedSupplier.id(),
                purchaseDate.getDate().atTime(LocalDateTime.now().toLocalTime()), itemsModel.requests());
        setFormEnabled(false);
        saving = true;
        saveButton.setText("Menyimpan…");
        new SwingTask<>(() -> purchaseApi.create(request), result -> {
            itemsModel.clear();
            draftActive = false;
            formOpen = false;
            pageLayout.show(pages, LIST);
            AppEventBus.publish(AppEventBus.Kind.STOCK);
            AppEventBus.publish(AppEventBus.Kind.PURCHASE);
            Toast.show(getRootPane().getLayeredPane(), "Pembelian " + result.nomorTransaksi()
                    + " tersimpan · " + MoneyFormatter.format(result.total()), Toast.Type.SUCCESS);
            onCloseForm.run();
        }, throwable -> {
            if (throwable instanceof ApiException exception && "TIMEOUT".equals(exception.code())) {
                javax.swing.JOptionPane.showMessageDialog(this,
                        "Waktu respons habis. Pembelian mungkin sudah tersimpan. Periksa daftar transaksi sebelum mencoba menyimpan lagi.",
                        "Periksa daftar pembelian", javax.swing.JOptionPane.WARNING_MESSAGE);
                timeoutUncertain = true;
                formOpen = false;
                createButton.setText("Kembali ke draft");
                restoreListChrome();
                pageLayout.show(pages, LIST);
            page = 0;
            } else {
                String message = throwable instanceof ApiException exception ? exception.getMessage()
                        : "Pembelian gagal disimpan. Periksa koneksi server lalu coba lagi.";
                Toast.show(getRootPane().getLayeredPane(), message, Toast.Type.ERROR);
            }
        }, () -> {
            saving = false;
            saveButton.setText("Simpan Pembelian");
            setFormEnabled(true);
        }).execute();
    }

    private void setFormEnabled(boolean enabled) {
        supplier.setEnabled(enabled);
        purchaseDate.setEnabled(enabled);
        product.setEnabled(enabled);
        quantity.setEnabled(enabled);
        purchasePrice.textField().setEnabled(enabled);
        addItemButton.setEnabled(enabled);
        cancelButton.setEnabled(enabled);
        itemsTable.setEnabled(enabled);
        saveButton.setEnabled(enabled && !itemsModel.rows.isEmpty());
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
        SupplierOption selected = (SupplierOption) supplierFilter.getSelectedItem();
        LocalDate start = startFilter.getDate();
        LocalDate end = endFilter.getDate();
        String from = start == null ? null : start.toString();
        String through = end == null ? null : end.toString();
        String search = keyword.getText().trim();
        String requestedSort = sort;
        int requestedSize = size;
        new SwingTask<>(() -> purchaseApi.findAll(search, selected == null ? null : selected.id(), from, through,
                requestedPage, requestedSize, requestedSort), result -> {
            loadingDelay.cancel(loadingToken);
            if (sequence == requestSequence) showResults(result);
        }, throwable -> {
            loadingDelay.cancel(loadingToken);
            if (sequence == requestSequence) showError(throwable);
        }, () -> { }).execute();
    }

    private void showResults(PageDto<PurchaseDto> result) {
        tableModel.setRows(result.content());
        if (result.content().isEmpty()) {
            boolean noFilter = keyword.getText().isBlank() && supplierFilter.getSelectedIndex() <= 0;
            states.add(new EmptyStatePanel("Pembelian belum ditemukan",
                    noFilter ? "Transaksi pembelian yang tersimpan akan tampil di sini."
                            : "Ubah filter periode, supplier, atau nomor transaksi.",
                    noFilter ? "Pembelian Baru" : "Reset Filter",
                    noFilter ? () -> openNewPurchase(null) : () -> {
                        keyword.setText("");
                        supplierFilter.setSelectedIndex(0);
                        startFilter.setDate(LocalDate.now().withDayOfMonth(1));
                        endFilter.setDate(LocalDate.now());
                        load(0);
                    }), "empty");
            ((CardLayout) states.getLayout()).show(states, "empty");
        } else {
            ((CardLayout) states.getLayout()).show(states, "table");
        }
        pagination.setPage(result.page(), result.size(), result.totalElements(), result.totalPages());
        setFooter(result.totalElements() > 0 ? pagination : null);
    }

    private void showError(Throwable throwable) {
        String message = throwable instanceof ApiException exception ? exception.getMessage()
                : "Periksa koneksi server lalu coba lagi.";
        states.add(new ErrorStatePanel(message, () -> load(page)), "error");
        ((CardLayout) states.getLayout()).show(states, "error");
        setFooter(null);
    }

    private void updateSortLabels() {
        for (int column = 0; column < SORT_FIELDS.length; column++) {
            String title = COLUMNS[column];
            if (SORT_FIELDS[column] != null && SORT_FIELDS[column].equals(sortField)) title += ascending ? " (A-Z)" : " (Z-A)";
            table.getColumnModel().getColumn(column).setHeaderValue(title);
        }
        table.getTableHeader().repaint();
    }

    private void showDetail(PurchaseDto purchase) {
        new SwingTask<>(() -> purchaseApi.findById(purchase.id()), result -> detailDialog(result).setVisible(true),
                throwable -> Toast.show(getRootPane().getLayeredPane(), "Detail pembelian gagal dimuat.", Toast.Type.ERROR),
                () -> { }).execute();
    }

    public boolean confirmNavigationAway() {
        if (saving) return false;
        if (draftActive && !ConfirmDialog.confirm(this, "Tinggalkan pembelian?",
                "Data pembelian yang belum disimpan akan dihapus.", "Tinggalkan", true)) return false;
        itemsModel.clear();
        formVersion++;
        draftActive = false;
        timeoutUncertain = false;
        pageLayout.show(pages, LIST);
        restoreListChrome();
        return true;
    }

    private JDialog detailDialog(PurchaseDetailDto detail) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Detail Pembelian", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel content = cardPanel();
        content.setLayout(new BorderLayout(UiSpacing.MD, UiSpacing.MD));
        JPanel meta = new JPanel(new GridBagLayout());
        meta.setOpaque(false);
        GridBagConstraints c = constraints();
        addField(meta, c, 0, 0, "No. Transaksi", new JLabel(detail.nomorTransaksi()));
        addField(meta, c, 1, 0, "Tanggal", new JLabel(DateFormatter.format(detail.tanggal())));
        addField(meta, c, 0, 1, "Supplier", new JLabel(detail.namaSupplier()));
        addField(meta, c, 1, 1, "Status", new JLabel("COMPLETED".equals(detail.status()) ? "Selesai" : detail.status()));
        String[] columns = {"Kode", "Nama Barang", "Satuan", "Jumlah", "Harga Beli", "Subtotal"};
        Object[][] rows = detail.details().stream().map(item -> new Object[]{item.kodeBarang(), item.namaBarang(),
            item.satuan(), item.jumlah(), item.hargaBeli(), item.subtotal()}).toArray(Object[][]::new);
        JTable detailTable = new JTable(rows, columns);
        detailTable.setRowHeight(UiSpacing.NAVIGATION_ITEM_HEIGHT);
        com.bengkel.inventory.desktop.ui.component.TableStyle.apply(detailTable);
        detailTable.setEnabled(false);
        DefaultTableCellRenderer detailMoneyRenderer = moneyCellRenderer();
        detailTable.getColumnModel().getColumn(4).setCellRenderer(detailMoneyRenderer);
        detailTable.getColumnModel().getColumn(5).setCellRenderer(detailMoneyRenderer);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        JLabel total = new JLabel("Total Pembelian  " + MoneyFormatter.format(detail.total()));
        total.setFont(UiTypography.SECTION_TITLE);
        bottom.add(total);
        JButton close = new JButton("Tutup");
        close.addActionListener(event -> dialog.dispose());
        content.add(meta, BorderLayout.NORTH);
        content.add(new JScrollPane(detailTable), BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        JPanel outer = new JPanel(new BorderLayout(UiSpacing.MD, UiSpacing.MD));
        outer.setBackground(UiColors.BG_APP);
        outer.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.MD, UiSpacing.MD, UiSpacing.MD));
        outer.add(content, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        actions.add(close);
        outer.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(outer);
        dialog.setSize(new Dimension(UiSpacing.PURCHASE_DIALOG_WIDTH, UiSpacing.PURCHASE_DIALOG_HEIGHT));
        dialog.setLocationRelativeTo(this);
        return dialog;
    }

    private final class DetailEditor extends AbstractCellEditor implements TableCellEditor {
        private final JButton button = new JButton("Lihat");
        private PurchaseDto selected;
        private DetailEditor() {
            button.addActionListener(event -> {
                fireEditingStopped();
                showDetail(selected);
            });
        }
        @Override public Component getTableCellEditorComponent(JTable source, Object value, boolean selectedRow,
                int row, int column) {
            selected = tableModel.rowAt(source.convertRowIndexToModel(row));
            return button;
        }
        @Override public Object getCellEditorValue() { return null; }
    }

    private final class RemoveItemEditor extends AbstractCellEditor implements TableCellEditor {
        private final JButton button = new JButton("Hapus");
        private int selectedRow;
        private RemoveItemEditor() {
            button.addActionListener(event -> {
                fireEditingStopped();
                itemsModel.remove(selectedRow);
            });
        }
        @Override public Component getTableCellEditorComponent(JTable source, Object value, boolean selected,
                int row, int column) {
            selectedRow = source.convertRowIndexToModel(row);
            return button;
        }
        @Override public Object getCellEditorValue() { return null; }
    }

    private static final class JButtonRenderer extends javax.swing.JButton implements javax.swing.table.TableCellRenderer {
        private JButtonRenderer() { this("Lihat"); }
        private JButtonRenderer(String label) {
            setText(label);
            setFocusable(false);
        }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            setText(value instanceof String text ? text : "Lihat");
            return this;
        }
    }

    private record SupplierOption(Long id, String label) {
        @Override public String toString() { return label; }
    }

    private static final class PurchaseTableModel extends AbstractTableModel {
        private List<PurchaseDto> rows = List.of();
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int column) { return COLUMNS[column]; }
        @Override public Object getValueAt(int row, int column) {
            PurchaseDto purchase = rows.get(row);
            return switch (column) {
                case 0 -> purchase.nomorTransaksi();
                case 1 -> DateFormatter.format(purchase.tanggal());
                case 2 -> purchase.namaSupplier();
                case 3 -> purchase.jumlahBarang();
                case 4 -> purchase.total();
                case 5 -> "COMPLETED".equals(purchase.status()) ? "Selesai" : purchase.status();
                default -> "Lihat";
            };
        }
        @Override public Class<?> getColumnClass(int column) { return column == 4 ? BigDecimal.class : Object.class; }
        @Override public boolean isCellEditable(int row, int column) { return column == 6; }
        private PurchaseDto rowAt(int row) { return rows.get(row); }
        private void setRows(List<PurchaseDto> values) { rows = List.copyOf(values); fireTableDataChanged(); }
    }

    private final class PurchaseItemsModel extends AbstractTableModel {
        private final List<CartItem> rows = new ArrayList<>();
        private final String[] columns = {"Kode", "Nama Barang", "Satuan", "Jumlah", "Harga Beli", "Subtotal", "Aksi"};
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public Object getValueAt(int row, int column) {
            CartItem item = rows.get(row);
            return switch (column) {
                case 0 -> item.product.kodeBarang();
                case 1 -> item.product.namaBarang();
                case 2 -> item.product.satuan();
                case 3 -> item.quantity;
                case 4 -> item.price;
                case 5 -> item.price.multiply(BigDecimal.valueOf(item.quantity));
                default -> "Hapus";
            };
        }
        @Override public Class<?> getColumnClass(int column) { return column == 4 || column == 5 ? BigDecimal.class : Object.class; }
        @Override public boolean isCellEditable(int row, int column) { return column == 3 || column == 4 || column == 6; }
        @Override public void setValueAt(Object value, int row, int column) {
            CartItem item = rows.get(row);
            try {
                if (column == 3) {
                    int updated = Integer.parseInt(value.toString().trim());
                    if (updated <= 0) return;
                    item.quantity = updated;
                } else if (column == 4) {
                    BigDecimal updated = parseMoney(value.toString()).setScale(2, java.math.RoundingMode.HALF_UP);
                    if (updated.signum() < 0) return;
                    item.price = updated;
                    priceNotice.setText(rows.stream().anyMatch(cartItem -> cartItem.price.compareTo(
                            cartItem.product.hargaBeli()) != 0)
                            ? "Harga berbeda dari harga terakhir. Perubahan akan tercatat di riwayat harga." : " ");
                }
            } catch (NumberFormatException exception) {
                Toast.show(getRootPane().getLayeredPane(), "Jumlah dan harga harus berupa angka yang valid.", Toast.Type.WARNING);
                return;
            }
            fireTableRowsUpdated(row, row);
            updateSummary();
        }
        private void add(ProductDto product, int amount, BigDecimal price) {
            for (CartItem item : rows) {
                if (item.product.id().equals(product.id())) {
                    try {
                        item.quantity = Math.addExact(item.quantity, amount);
                    } catch (ArithmeticException exception) {
                        Toast.show(getRootPane().getLayeredPane(), "Jumlah barang melebihi batas yang dapat disimpan.", Toast.Type.WARNING);
                        return;
                    }
                    item.price = price.setScale(2, java.math.RoundingMode.HALF_UP);
                    fireTableDataChanged();
                    updateSummary();
                    return;
                }
            }
            rows.add(new CartItem(product, amount, price));
            fireTableDataChanged();
            updateSummary();
        }
        private void remove(int row) {
            if (row >= 0 && row < rows.size()) rows.remove(row);
            fireTableDataChanged();
            updateSummary();
        }
        private void clear() { rows.clear(); fireTableDataChanged(); updateSummary(); }
        private BigDecimal total() {
            return rows.stream().map(item -> item.price.multiply(BigDecimal.valueOf(item.quantity)))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        private List<PurchaseItemRequest> requests() {
            return rows.stream().map(item -> new PurchaseItemRequest(item.product.id(), item.quantity, item.price)).toList();
        }
        private void updateSummary() {
            kindCount.setText(rows.size() + " jenis barang");
            totalLabel.setText(MoneyFormatter.format(total()));
            saveButton.setEnabled(!rows.isEmpty() && !saving);
        }
    }

    private static BigDecimal parseMoney(String value) {
        String normalized = value.trim().replace("Rp", "").replace(" ", "");
        if (normalized.contains(",")) normalized = normalized.replace(".", "").replace(',', '.');
        else if (normalized.matches("\\d{1,3}(\\.\\d{3})+")) normalized = normalized.replace(".", "");
        return new BigDecimal(normalized);
    }

    private DefaultTableCellRenderer moneyCellRenderer() {
        return new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                    boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SM, 0, UiSpacing.SM));
                if (value instanceof BigDecimal amount) setText(MoneyFormatter.format(amount));
                return this;
            }
        };
    }

    private static final class CartItem {
        private final ProductDto product;
        private int quantity;
        private BigDecimal price;
        private CartItem(ProductDto product, int quantity, BigDecimal price) {
            this.product = product;
            this.quantity = quantity;
            this.price = price;
        }
    }
}
