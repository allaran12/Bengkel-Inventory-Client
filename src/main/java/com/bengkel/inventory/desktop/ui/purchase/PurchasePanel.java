package com.bengkel.inventory.desktop.ui.purchase;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.CategoryApi;
import com.bengkel.inventory.desktop.dto.ProductCreateRequest;
import com.bengkel.inventory.desktop.api.ProductApi;
import com.bengkel.inventory.desktop.api.PurchaseApi;
import com.bengkel.inventory.desktop.api.SupplierApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.Badge;
import com.bengkel.inventory.desktop.ui.component.StockChip;
import com.bengkel.inventory.desktop.ui.component.FormStack;
import com.bengkel.inventory.desktop.ui.component.RoundedPanel;
import com.bengkel.inventory.desktop.ui.component.ValidationField;
import com.bengkel.inventory.desktop.ui.component.TransactionLayout;
import com.bengkel.inventory.desktop.ui.component.ScrimDialog;
import com.bengkel.inventory.desktop.ui.component.DateRangeDialog;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.ui.component.MotionTable;
import com.bengkel.inventory.desktop.ui.component.PlainText;
import com.bengkel.inventory.desktop.ui.component.WrappingFlowLayout;
import com.formdev.flatlaf.util.UIScale;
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
import com.bengkel.inventory.desktop.util.TransactionReference;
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
    private final CategoryApi categoryApi;
    private final boolean owner;
    private final JButton newBarcode = new JButton("Barcode baru");
    private final SupplierApi supplierApi;
    private final ProductApi productApi;
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pages = new JPanel(pageLayout);
    private final JPanel states = new JPanel(new CardLayout());
    private final PurchaseTableModel tableModel = new PurchaseTableModel();
    private final JTable table = new MotionTable(tableModel);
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
    private final JLabel kindCount = new JLabel("TOTAL PEMBELIAN (0 jenis barang)");
    private final JLabel totalLabel = new JLabel(MoneyFormatter.format(BigDecimal.ZERO));
    private final JButton saveButton = new JButton("Simpan Pembelian");
    private final JButton addItemButton = new JButton("+ Tambah ke Daftar");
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
    private static final String AUTO_NUMBER = "Dibuat otomatis setelah disimpan";
    private final JLabel transactionNumber = new JLabel(AUTO_NUMBER);
    private final StockChip stockChip = new StockChip();
    private JPanel transactionFooter;
    private boolean savedFeedback;
    private javax.swing.Timer savedTimer;
    private boolean saving;
    private String reference;
    private Runnable onCloseForm = () -> { };
    private boolean timeoutUncertain;
    private String pendingSupplier;
    private boolean updatingSupplierFilter;
    private int formVersion;
    private boolean draftActive;
    private boolean formOpen;
    private boolean productsStale = true;
    private boolean suppliersStale = true;

    public PurchasePanel(PurchaseApi purchaseApi, SupplierApi supplierApi, ProductApi productApi) {
        this(purchaseApi, supplierApi, productApi, null, false);
    }

    public PurchasePanel(PurchaseApi purchaseApi, SupplierApi supplierApi, ProductApi productApi,
            CategoryApi categoryApi, boolean owner) {
        super("Pembelian", "Catat dan telusuri pembelian barang.");
        this.categoryApi = categoryApi;
        this.owner = owner;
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
                formOpen = true;
                createButton.setText("Pembelian Baru");
                setFilterAreaVisible(false);
                setHeaderAction(null);
                setFooter(null);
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
        JPanel filters = new JPanel(new WrappingFlowLayout());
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


        TableStyle.apply(table);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setFont(UiTypography.BODY);
        table.getTableHeader().setFont(UiTypography.TABLE_HEADER);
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
        table.getColumnModel().getColumn(0).setPreferredWidth(UIScale.scale(190));
        table.getColumnModel().getColumn(1).setPreferredWidth(UIScale.scale(150));
        table.getColumnModel().getColumn(2).setPreferredWidth(UIScale.scale(220));
        table.getColumnModel().getColumn(3).setPreferredWidth(UIScale.scale(120));
        table.getColumnModel().getColumn(4).setPreferredWidth(UIScale.scale(150));
        table.getColumnModel().getColumn(5).setPreferredWidth(UIScale.scale(100));
        table.getColumnModel().getColumn(6).setPreferredWidth(UIScale.scale(100));
        TableStyle.align(table, 3, SwingConstants.RIGHT);
        table.getColumnModel().getColumn(4).setCellRenderer(new TableStyle.CellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                    boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SM, 0, UiSpacing.SM));
                setText(MoneyFormatter.format((BigDecimal) value));
                return this;
            }
        });
        table.getColumnModel().getColumn(6).setCellRenderer(new TableStyle.ActionCell("Lihat"));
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
        states.add(TableStyle.surface(scroll), "table");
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
        supplier.setToolTipText("Cari nama atau ID supplier aktif");
        supplier.setEditable(true);
        supplier.setEditor(new javax.swing.plaf.basic.BasicComboBoxEditor() {
            @Override public void setItem(Object item) {
                super.setItem(item instanceof SupplierOption option ? option.label() : "");
            }

            @Override public Object getItem() {
                return resolveSupplier(editor.getText());
            }
        });
        var supplierInput = (JTextField) supplier.getEditor().getEditorComponent();
        supplierInput.putClientProperty("JTextField.placeholderText", "Cari supplier");
        ValidationField.clearOnEdit(supplierInput, supplier);
        supplier.addActionListener(event -> ValidationField.clear(supplier));
        supplier.setRenderer(new NamedItemRenderer<>(SupplierOption::label, "Pilih supplier…"));
        supplier.getAccessibleContext().setAccessibleName("Supplier pembelian wajib dipilih");
        product.setMaximumRowCount(12);
        product.getAccessibleContext().setAccessibleName("Cari barang berdasarkan kode atau nama");
        purchasePrice.textField().setToolTipText("Total tagihan supplier untuk barang ini");
        purchasePrice.textField().getAccessibleContext().setAccessibleName("Total harga grosir");
        var change = new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updatePriceNotice(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updatePriceNotice(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updatePriceNotice(); }
        };
        purchasePrice.textField().getDocument().addDocumentListener(change);
        quantity.getDocument().addDocumentListener(change);
        product.addPropertyChangeListener("resolvedProduct", event -> updateSelectedProductPrice());
        PillButton.style(addItemButton, "soft");
        addItemButton.addActionListener(event -> addSelectedProduct());
        ValidationField.clearOnEdit(quantity, quantity);
        ValidationField.clearOnEdit(purchasePrice.textField(), purchasePrice);
        product.addPropertyChangeListener("resolvedProduct", event -> ValidationField.clear(product));
        purchaseDate.addDateChangeListener(event -> ValidationField.clear(purchaseDate));
        quantity.addActionListener(event -> addSelectedProduct());
        purchasePrice.textField().addActionListener(event -> addSelectedProduct());
        PillButton.style(saveButton, "primary");
        saveButton.addActionListener(event -> savePurchase());
        cancelButton.addActionListener(event -> closeForm());


        TableStyle.apply(itemsTable);
        itemsTable.setFillsViewportHeight(true);
        itemsTable.setFont(UiTypography.BODY);
        itemsTable.getTableHeader().setFont(UiTypography.TABLE_HEADER);
        itemsTable.getTableHeader().setReorderingAllowed(false);
        TableStyle.align(itemsTable, 3, SwingConstants.RIGHT);
        itemsTable.getColumnModel().getColumn(5).setCellRenderer(new TableStyle.CellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                    boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SM, 0, UiSpacing.SM));
                setText(MoneyFormatter.format((BigDecimal) value));
                return this;
            }
        });
        itemsTable.getColumnModel().getColumn(4).setCellRenderer(moneyCellRenderer());
        itemsTable.getColumnModel().getColumn(6).setCellRenderer(new TableStyle.ActionCell("Hapus"));
        itemsTable.getColumnModel().getColumn(6).setCellEditor(new RemoveItemEditor());
        itemsTable.getColumnModel().getColumn(0).setCellRenderer(new TableStyle.CellRenderer() {
            @Override protected void setValue(Object value) { super.setValue(value); setFont(UiTypography.CODE); }
        });
        itemsTable.getColumnModel().getColumn(3).setCellRenderer(new TableStyle.CellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                    boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                var item = itemsModel.rows.get(source.convertRowIndexToModel(row));
                setText("+" + item.quantity + " " + item.product.satuan());
                setFont(UiTypography.BUTTON_SMALL);
                setForeground(UiColors.SUCCESS);
                setToolTipText(TableStyle.tooltip(source, this, column));
                return this;
            }
        });
        itemsTable.getColumnModel().getColumn(4).setPreferredWidth(UIScale.scale(135));
        itemsTable.getColumnModel().getColumn(5).setPreferredWidth(UIScale.scale(145));
        itemsTable.getColumnModel().getColumn(6).setPreferredWidth(UIScale.scale(85));
        itemsTable.removeColumn(itemsTable.getColumnModel().getColumn(2));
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
        JPanel formTitle = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.SM), 0));
        formTitle.setOpaque(false);
        formTitle.add(title);
        formTitle.add(new Badge("Shortcut F3", UiColors.INFO_BG, UiColors.INFO));
        heading.add(formTitle, BorderLayout.WEST);
        heading.add(back, BorderLayout.EAST);
        page.add(heading, BorderLayout.NORTH);

        JPanel body = new FormStack();
        JPanel meta = cardPanel();
        meta.setLayout(new GridBagLayout());
        GridBagConstraints c = constraints();
        addField(meta, c, 0, 0, "Nama supplier / ID *", ValidationField.wrap(supplier));
        addField(meta, c, 1, 0, "Tanggal *", ValidationField.wrap(purchaseDate));
        transactionNumber.setFont(UiTypography.BODY);
        transactionNumber.setForeground(UiColors.TEXT_SECONDARY);
        addField(meta, c, 0, 1, "No. Transaksi", transactionNumber);
        PillButton.style(newBarcode, "soft");
        newBarcode.addActionListener(event -> addBarcode());
        addField(meta, c, 1, 1, owner ? "Barang atau modal baru" : "Harga baru perlu persetujuan Owner", newBarcode);
        body.add(meta);
        body.add(Box.createVerticalStrut(UiSpacing.SM));

        JPanel itemEntry = cardPanel();
        itemEntry.setLayout(new GridBagLayout());
        c = constraints();
        addField(itemEntry, c, 0, 0, "Barang *", ValidationField.wrap(product));
        addField(itemEntry, c, 1, 0, "Jumlah *", ValidationField.wrap(quantity));
        addField(itemEntry, c, 2, 0, "Harga grosir total *", ValidationField.wrap(purchasePrice));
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
        c.gridy++; itemEntry.add(stockChip, c);
        body.add(itemEntry);
        body.add(Box.createVerticalStrut(UiSpacing.SM));

        JPanel details = cardPanel();
        details.setLayout(new BorderLayout(UiSpacing.SM, UiSpacing.SM));
        JLabel detailsTitle = new JLabel("Daftar Barang Masuk");
        detailsTitle.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        details.add(detailsTitle, BorderLayout.NORTH);
        details.add(TransactionLayout.items(itemsTable), BorderLayout.CENTER);
        body.add(details);
        JScrollPane bodyScroll = new JScrollPane(body);
        bodyScroll.setBorder(null);
        bodyScroll.setOpaque(false);
        bodyScroll.getViewport().setOpaque(false);
        bodyScroll.getVerticalScrollBar().setUnitIncrement(UiSpacing.MD);
        page.add(bodyScroll, BorderLayout.CENTER);

        transactionFooter = TransactionLayout.footer(kindCount, totalLabel, null, null, cancelButton, saveButton);
        page.add(transactionFooter, BorderLayout.SOUTH);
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
        caption.setLabelFor(field instanceof javax.swing.JLayer<?> layer ? layer.getView() : field);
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
        RoundedPanel card = new RoundedPanel();
        card.setShadow(false);
        int padding = UIScale.scale(UiSpacing.SM);
        card.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        return card;
    }

    private static DatePicker datePicker() {
        DatePickerSettings settings = new DatePickerSettings();
        DateRangeDialog.format(settings);
        DatePicker picker = new DatePicker(settings); PillButton.styleCalendar(picker); return picker;
    }

    private void loadSuppliers() {
        new SwingTask<>(() -> {
            List<SupplierDto> all = new ArrayList<>();
            int current = 0;
            PageDto<SupplierDto> result;
            do {
                result = supplierApi.findAll("", "ACTIVE", current++, 100, "namaSupplier,asc");
                all.addAll(result.content());
            } while (current < result.totalPages());
            return List.copyOf(all);
        }, result -> {
            suppliers = result;
            updatingSupplierFilter = true;
            try {
                supplierFilter.removeAllItems();
                supplierFilter.addItem(new SupplierOption(null, "Semua supplier"));
                suppliers.forEach(value -> supplierFilter.addItem(new SupplierOption(value.id(), supplierLabel(value.namaSupplier(), value.id()))));
            } finally {
                updatingSupplierFilter = false;
            }
            SupplierOption previous = selectedSupplier();
            supplier.removeAllItems();
            supplier.addItem(null);
            suppliers.forEach(value -> supplier.addItem(new SupplierOption(value.id(), supplierLabel(value.namaSupplier(), value.id()))));
            if (previous != null) {
                for (int index = 1; index < supplier.getItemCount(); index++) {
                    if (previous.id().equals(supplier.getItemAt(index).id())) supplier.setSelectedIndex(index);
                }
            }
            suppliersStale = false;
            selectLastSupplier();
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
            if (version != formVersion) return;
            product.setProducts(result);
            productsStale = false;
        }, throwable -> Toast.show(getRootPane().getLayeredPane(), "Daftar barang gagal dimuat.", Toast.Type.WARNING), () -> { }).execute();
    }

    public void openNewPurchase(ProductDto initialProduct) {
        reference = TransactionReference.next();
        formVersion++;
        draftActive = true;
        formOpen = true;
        pendingSupplier = initialProduct == null ? null : initialProduct.namaSupplierTerakhir();
        resetSavedFeedback();
        product.setSelectedItem(null);
        quantity.setText(initialProduct == null ? "1" : "");
        createButton.setText("Pembelian Baru");
        loadProducts();
        if (supplier.getItemCount() > 0) supplier.setSelectedIndex(0);
        selectLastSupplier();
        purchaseDate.setDate(LocalDate.now());
        itemsModel.clear();
        setFormEnabled(true);
        setHeaderAction(null);
        setFilterAreaVisible(false);
        setFooter(null);
        pageLayout.show(pages, FORM);
        if (initialProduct != null) {
            product.setSelectedItem(initialProduct);
            purchasePrice.setText("");
        }
        if (initialProduct != null) quantity.requestFocusInWindow();
        else product.requestFocusInWindow();
    }

    private static String supplierLabel(String name, Long id) {
        return name + " · #" + id;
    }

    private SupplierOption selectedSupplier() {
        return supplier.getEditor().getItem() instanceof SupplierOption option ? option : null;
    }

    private SupplierOption resolveSupplier(String text) {
        String query = text.strip().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) return null;
        if (supplier.getSelectedItem() instanceof SupplierOption current && current.label().equalsIgnoreCase(query)) return current;
        SupplierOption match = null;
        boolean ambiguous = false;
        for (int index = 1; index < supplier.getItemCount(); index++) {
            SupplierOption item = supplier.getItemAt(index);
            String name = item.label().toLowerCase(Locale.ROOT);
            if (name.equals(query) || query.equals("#" + item.id())) return item;
            if (name.contains(query)) {
                ambiguous |= match != null;
                match = item;
            }
        }
        return ambiguous ? null : match;
    }

    private void selectLastSupplier() {
        if (pendingSupplier == null || suppliersStale || !formOpen) return;
        if (selectedSupplier() == null && suppliers.stream()
                .filter(value -> value.namaSupplier().equalsIgnoreCase(pendingSupplier)).count() == 1) {
            for (int index = 1; index < supplier.getItemCount(); index++) {
                if (pendingSupplier.equalsIgnoreCase(suppliers.get(index - 1).namaSupplier())) {
                    supplier.setSelectedIndex(index);
                    break;
                }
            }
        }
        pendingSupplier = null;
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
        if (formOpen && productsStale && !saving) loadProducts();
        if (!formOpen) load(page);
    }

    private void updateSelectedProductPrice() {
        ProductDto selected = selectedProduct();
        if (!savedFeedback) stockChip.showStock(selected, selected == null ? 0 : selected.stok(), true);
        purchasePrice.setText("");
        updatePriceNotice();
    }

    private void updatePriceNotice() {
        priceNotice.setForeground(UiColors.INFO);
        ProductDto selected = selectedProduct();
        if (selected == null) {
            priceNotice.setText("Masukkan total tagihan per jenis barang.");
            return;
        }
        String current = "Modal barcode " + MoneyFormatter.format(selected.hargaBeli());
        try {
            BigDecimal unit = BarcodeDialog.unitCost(purchasePrice.getValue(), Integer.parseInt(quantity.getText().strip()));
            boolean changed = unit.compareTo(selected.hargaBeli()) != 0;
            if (changed) priceNotice.setForeground(UiColors.LOW_STOCK);
            priceNotice.setText(current + " · Modal per unit " + MoneyFormatter.format(unit)
                    + (changed ? " · Gunakan Barcode baru." : ""));
        } catch (NumberFormatException invalid) {
            priceNotice.setText(current + " · Isi jumlah dan total grosir.");
        }
    }

    private void addBarcode() {
        if (saving || !formOpen) return;
        if (selectedSupplier() == null) {
            priceNotice.setForeground(UiColors.DANGER);
            ValidationField.reject(supplier);
            priceNotice.setText("Pilih supplier sebelum memasukkan barcode baru.");
            return;
        }
        var entry = BarcodeDialog.open(this, categoryApi, selectedProduct());
        if (entry == null) return;
        ProductDto draft = entry.product();
        if (products.stream().anyMatch(p -> p.kodeBarang().equalsIgnoreCase(draft.kodeBarang()))
                || itemsModel.rows.stream().anyMatch(row -> row.product.kodeBarang().equalsIgnoreCase(draft.kodeBarang()))) {
            priceNotice.setForeground(UiColors.DANGER);
            priceNotice.setText("Barcode sudah digunakan. Pilih barang lama atau masukkan kode lain.");
            return;
        }
        itemsModel.add(draft, entry.quantity(), entry.total());
        draftActive = true;
        priceNotice.setForeground(UiColors.INFO);
        priceNotice.setText(draft.kodeBarang() + " · " + (owner ? "Harga disetujui saat disimpan." : "Harga menunggu persetujuan Owner."));
    }

    private ProductDto selectedProduct() {
        return product.getSelectedProduct();
    }

    private void addSelectedProduct() {
        ProductDto selected = selectedProduct();
        if (selected == null) {
            priceNotice.setForeground(UiColors.DANGER);
            priceNotice.setText("Pilih barang dari daftar terlebih dahulu.");
            ValidationField.reject(product);
            product.requestFocusInWindow();
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(quantity.getText().trim());
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException exception) {
            priceNotice.setForeground(UiColors.DANGER);
            priceNotice.setText("Jumlah harus berupa bilangan bulat lebih dari 0.");
            ValidationField.reject(quantity);
            quantity.requestFocusInWindow();
            return;
        }
        try {
            BigDecimal total = purchasePrice.getValue();
            if (BarcodeDialog.unitCost(total, amount).compareTo(selected.hargaBeli()) != 0) {
                priceNotice.setForeground(UiColors.DANGER);
                priceNotice.setText("Modal berubah. Gunakan Barcode baru untuk memisahkan stok lama.");
                return;
            }
            itemsModel.add(selected, amount, total);
        } catch (NumberFormatException invalid) {
            ValidationField.reject(purchasePrice);
            priceNotice.setForeground(UiColors.DANGER);
            priceNotice.setText("Isi total grosir positif, misalnya 125.000,50.");
            return;
        }
        purchasePrice.setText("");
        draftActive = true;
        updatePriceNotice();
        quantity.setText("1");
        itemsTable.revalidate();
        product.requestFocusInWindow();
    }

    private void resetSavedFeedback() {
        if (savedTimer != null) {
            savedTimer.stop();
            savedTimer = null;
        }
        if (savedFeedback) saving = false;
        savedFeedback = false;
        transactionNumber.setText(AUTO_NUMBER);
        transactionNumber.setForeground(UiColors.TEXT_SECONDARY);
        PillButton.style(saveButton, "primary");
        saveButton.setText("Simpan Pembelian");
    }

    private void closeForm() {
        if (saving && !savedFeedback) return;
        if (savedFeedback) resetSavedFeedback();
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

    public void saveActiveForm() { savePurchase(); }

    private void savePurchase() {
        if (saving || !formOpen) return;
        SupplierOption selectedSupplier = selectedSupplier();
        if (selectedSupplier == null) {
            Toast.show(getRootPane().getLayeredPane(), "Pilih supplier terlebih dahulu.", Toast.Type.WARNING);
            ValidationField.reject(supplier);
            supplier.requestFocusInWindow();
            return;
        }
        if (purchaseDate.getDate() == null) {
            Toast.show(getRootPane().getLayeredPane(), "Tanggal pembelian wajib diisi.", Toast.Type.WARNING);
            ValidationField.reject(purchaseDate);
            purchaseDate.requestFocusInWindow();
            return;
        }
        if (itemsModel.rows.isEmpty()) {
            Toast.show(getRootPane().getLayeredPane(), "Tambahkan minimal satu barang.", Toast.Type.WARNING);
            product.requestFocusInWindow();
            return;
        }
        if (itemsTable.isEditing() && !itemsTable.getCellEditor().stopCellEditing()) return;
        BigDecimal estimate = itemsModel.total();
        if (!ConfirmDialog.confirm(this, "Simpan pembelian?",
                selectedSupplier.label() + " · " + itemsModel.rows.size() + " barang · " + MoneyFormatter.format(estimate) + ". Stok akan bertambah.",
                "Simpan", false)) return;
        PurchaseCreateRequest request = new PurchaseCreateRequest(selectedSupplier.id(),
                purchaseDate.getDate().atTime(LocalDateTime.now().toLocalTime()), itemsModel.requests(), reference);
        setFormEnabled(false);
        saving = true;
        PillButton.saving(saveButton, "Menyimpan…");
        ProductDto selectedAtSave = product.getSelectedProduct();
        PurchaseItemRequest changed = selectedAtSave == null ? null : request.items().stream()
                .filter(item -> selectedAtSave.id().equals(item.productId())).findFirst().orElse(null);
        new SwingTask<>(() -> purchaseApi.create(request), result -> {
            reference = TransactionReference.next();
            savedFeedback = true;
            draftActive = false;
            transactionNumber.setText(result.nomorTransaksi() + " (Tersimpan)");
            transactionNumber.setForeground(UiColors.SUCCESS);
            PillButton.complete(saveButton, "Tersimpan");
            AppEventBus.publish(AppEventBus.Kind.STOCK);
            productsStale = true;
            AppEventBus.publish(AppEventBus.Kind.PURCHASE);
            if (request.items().stream().anyMatch(i -> i.barangBaru() != null)) AppEventBus.publish(AppEventBus.Kind.PRODUCT);
            Toast.show(getRootPane().getLayeredPane(), "Pembelian " + result.nomorTransaksi()
                    + " tersimpan! " + (selectedAtSave != null && changed != null && request.items().size() == 1
                    ? "Stok gudang bertambah +" + changed.jumlah() + " " + selectedAtSave.satuan() + "."
                    : "Stok gudang bertambah."), Toast.Type.SUCCESS, transactionFooter);
            if (changed != null) {
                new SwingTask<>(() -> productApi.findById(changed.productId()), latest -> {
                    if (savedFeedback) stockChip.showSaved(latest, changed.jumlah(), true);
                }, error -> {
                    if (savedFeedback) stockChip.showStock(null, 0, true);
                }, () -> { }).execute();
            }
            savedTimer = new javax.swing.Timer(2000, event -> {
                resetSavedFeedback();
                itemsModel.clear();
                product.setSelectedItem(null);
                quantity.setText("1");
                saving = false;
                setFormEnabled(true);
                if (productsStale) loadProducts();
                product.requestFocusInWindow();
            });
            savedTimer.setRepeats(false);
            savedTimer.start();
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
                load(0);
            } else {
                String message = throwable instanceof ApiException exception ? exception.getMessage()
                        : "Pembelian gagal disimpan. Periksa koneksi server lalu coba lagi.";
                Toast.show(getRootPane().getLayeredPane(), message, Toast.Type.ERROR);
            }
        }, () -> {
            if (savedFeedback) return;
            saving = false;
            resetSavedFeedback();
            setFormEnabled(true);
        }).execute();
    }

    private void setFormEnabled(boolean enabled) {
        supplier.setEnabled(enabled);
        newBarcode.setEnabled(enabled);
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
        new SwingTask<>(() -> purchaseApi.findById(purchase.id()), result -> ScrimDialog.show(detailDialog(result)),
                throwable -> Toast.show(getRootPane().getLayeredPane(), "Detail pembelian gagal dimuat.", Toast.Type.ERROR),
                () -> { }).execute();
    }

    public boolean confirmNavigationAway() {
        if (saving && !savedFeedback) return false;
        if (savedFeedback) resetSavedFeedback();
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
        addField(meta, c, 0, 1, "Supplier", PlainText.label(supplierLabel(detail.namaSupplier(), detail.supplierId())));
        addField(meta, c, 1, 1, "Dicatat oleh · Status", PlainText.label(detail.username() + " · "
                + ("COMPLETED".equals(detail.status()) ? "Selesai" : detail.status())));
        String[] columns = {"Kode", "Nama Barang", "Satuan", "Jumlah", "Modal / unit", "Total grosir"};
        Object[][] rows = detail.details().stream().map(item -> new Object[]{item.kodeBarang(), item.namaBarang(),
            item.satuan(), item.jumlah(), item.hargaBeli(), item.subtotal()}).toArray(Object[][]::new);
        JTable detailTable = new JTable(rows, columns);

        TableStyle.apply(detailTable);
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
        close.addActionListener(event -> ScrimDialog.close(dialog));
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
            PillButton.small(button, "outline");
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
            PillButton.small(button, "remove");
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
                case 2 -> supplierLabel(purchase.namaSupplier(), purchase.supplierId());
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
        private final String[] columns = {"Kode", "Nama Barang", "Satuan", "Jumlah", "Modal / unit", "Total grosir", "Aksi"};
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
                case 4 -> item.product.hargaBeli();
                case 5 -> item.total;
                default -> "Hapus";
            };
        }
        @Override public Class<?> getColumnClass(int column) { return column == 4 || column == 5 ? BigDecimal.class : Object.class; }
        @Override public boolean isCellEditable(int row, int column) { return column == 6; }
        private void add(ProductDto product, int amount, BigDecimal total) {
            for (CartItem item : rows) {
                if (item.product.id() != null && item.product.id().equals(product.id())) {
                    try {
                        item.quantity = Math.addExact(item.quantity, amount);
                        item.total = item.total.add(total);
                    } catch (ArithmeticException overflow) {
                        Toast.show(getRootPane().getLayeredPane(), "Jumlah melebihi batas.", Toast.Type.WARNING);
                    }
                    fireTableDataChanged();
                    updateSummary();
                    return;
                }
            }
            rows.add(new CartItem(product, amount, total));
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
            return rows.stream().map(item -> item.total)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        private List<PurchaseItemRequest> requests() {
            return rows.stream().map(item -> {
                ProductDto p = item.product;
                ProductCreateRequest draft = p.id() == null ? new ProductCreateRequest(p.kodeBarang(), p.namaBarang(),
                        p.categoryId(), p.satuan(), p.hargaBeli(), p.hargaJual(), p.stokMinimum()) : null;
                return new PurchaseItemRequest(p.id(), item.quantity, p.hargaBeli(), draft, item.total);
            }).toList();
        }
        private void updateSummary() {
            kindCount.setText("TOTAL PEMBELIAN (" + rows.size() + " jenis barang)");
            totalLabel.setText(MoneyFormatter.format(total()));
            saveButton.setEnabled(!rows.isEmpty() && !saving);
        }
    }

    private DefaultTableCellRenderer moneyCellRenderer() {
        return new TableStyle.CellRenderer() {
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
        private BigDecimal total;
        private CartItem(ProductDto product, int quantity, BigDecimal total) {
            this.product = product;
            this.quantity = quantity;
            this.total = total;
        }
    }
}
