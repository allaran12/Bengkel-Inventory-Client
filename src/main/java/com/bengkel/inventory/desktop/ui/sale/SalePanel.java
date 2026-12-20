package com.bengkel.inventory.desktop.ui.sale;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.ProductApi;
import com.bengkel.inventory.desktop.api.SaleApi;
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
import com.bengkel.inventory.desktop.ui.component.WrappingFlowLayout;
import com.formdev.flatlaf.util.UIScale;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.bengkel.inventory.desktop.dto.SaleCreateRequest;
import com.bengkel.inventory.desktop.dto.SaleDetailDto;
import com.bengkel.inventory.desktop.dto.SaleDto;
import com.bengkel.inventory.desktop.dto.SaleItemRequest;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.ErrorStatePanel;
import com.bengkel.inventory.desktop.ui.component.LoadingDelay;
import com.bengkel.inventory.desktop.ui.component.LoadingOverlay;
import com.bengkel.inventory.desktop.ui.component.MoneyField;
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
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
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

public final class SalePanel extends BasePagePanel {
    private static final String LIST = "list";
    private static final String FORM = "form";
    private static final String[] COLUMNS = {"No. Transaksi", "Tanggal", "Jumlah Barang", "Total", "Keuntungan", "Status", "Aksi"};
    private static final String[] SORT_FIELDS = {"nomorTransaksi", "tanggal", null, "total", "totalKeuntungan", null, null};
    private final SaleApi saleApi;
    private final boolean admin;
    private final ProductApi productApi;
    private final JPanel pages = new JPanel(new CardLayout());
    private final JPanel states = new JPanel(new CardLayout());
    private final JComponent emptyState = new EmptyStatePanel("Penjualan belum ditemukan",
            "Transaksi penjualan yang tersimpan akan tampil di sini.", "Penjualan Baru", this::openNewSale);
    private final SaleTableModel tableModel = new SaleTableModel();
    private final JTable table = new MotionTable(tableModel);
    private final PaginationBar pagination = new PaginationBar();
    private final JTextField keyword = new JTextField(18);
    private final DatePicker startFilter = datePicker();
    private final DatePicker endFilter = datePicker();
    private final DatePicker saleDate = datePicker();
    private final ProductComboBox product = new ProductComboBox();
    private final JTextField quantity = new JTextField("1", 7);
    private final MoneyField salePrice = new MoneyField();
    private final JLabel entryError = new JLabel(" ");
    private final JLabel statusMessage = new JLabel(" ");
    private final JLabel totalLabel = new JLabel(MoneyFormatter.format(BigDecimal.ZERO));
    private final JLabel profitLabel = new JLabel(MoneyFormatter.format(BigDecimal.ZERO));
    private final SaleItemsModel itemsModel = new SaleItemsModel();
    private final JTable itemsTable = new JTable(itemsModel);
    private final JButton saveButton = new JButton("Simpan Penjualan");
    private final JButton addItemButton = new JButton("+ Tambah ke Daftar");
    private final JButton cancelButton = new JButton("Batal");
    private final JButton createButton = new JButton("Penjualan Baru");
    private final LoadingDelay loadingDelay = new LoadingDelay(300);
    private List<ProductDto> products = List.of();
    private int page;
    private int size = 20;
    private String sort = "tanggal,desc";
    private String sortField = "tanggal";
    private boolean ascending;
    private int requestSequence;
    private int formVersion;
    private static final String AUTO_NUMBER = "Dibuat otomatis setelah disimpan";
    private final JLabel transactionNumber = new JLabel(AUTO_NUMBER);
    private final StockChip stockChip = new StockChip();
    private JPanel transactionFooter;
    private boolean savedFeedback;
    private javax.swing.Timer savedTimer;
    private boolean saving;
    private String reference;
    private boolean formOpen;
    private boolean draftActive;
    private boolean productsStale = true;
    private boolean updatingSummary;
    private boolean timeoutUncertain;
    private Long pendingProductId;

    public SalePanel(SaleApi saleApi, ProductApi productApi) {
        this(saleApi, productApi, true);
    }

    public SalePanel(SaleApi saleApi, ProductApi productApi, boolean admin) {
        super("Penjualan", "Catat penjualan dan pantau barang keluar.");
        this.admin = admin;
        this.saleApi = saleApi;
        this.productApi = productApi;
        buildList();
        buildForm();
        pages.add(states, LIST);
        pages.add(buildSaleForm(), FORM);
        setContent(pages);
    }

    private void buildList() {
        createButton.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        createButton.addActionListener(event -> {
            if (timeoutUncertain) {
                timeoutUncertain = false; formOpen = true; createButton.setText("Penjualan Baru");
                setHeaderAction(null); setFilterAreaVisible(false); setFooter(null);
                ((CardLayout) pages.getLayout()).show(pages, FORM);
            } else openNewSale();
        });
        setHeaderAction(createButton);
        keyword.putClientProperty("JTextField.placeholderText", "Cari nomor transaksi");
        keyword.getAccessibleContext().setAccessibleName("Cari nomor transaksi penjualan");
        keyword.addActionListener(event -> load(0));
        startFilter.setDate(LocalDate.now().withDayOfMonth(1));
        endFilter.setDate(LocalDate.now());
        JPanel filters = new JPanel(new WrappingFlowLayout());
        filters.setOpaque(false);
        filters.add(new JLabel("Periode")); filters.add(startFilter);
        filters.add(new JLabel("sampai")); filters.add(endFilter); filters.add(keyword);
        JButton apply = new JButton("Tampilkan");
        apply.addActionListener(event -> load(0)); filters.add(apply);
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
                if (column >= 0 && SORT_FIELDS[column] != null) {
                    String field = SORT_FIELDS[column];
                    ascending = field.equals(sortField) ? !ascending : true;
                    sortField = field; sort = field + "," + (ascending ? "asc" : "desc");
                    updateSortLabels(); load(0);
                }
            }
        });
        TableStyle.align(table, 2, SwingConstants.RIGHT);
        table.getColumnModel().getColumn(3).setCellRenderer(moneyRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(moneyRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new TableStyle.ActionCell("Lihat"));
        table.getColumnModel().getColumn(6).setCellEditor(new DetailEditor());
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getClickCount() == 2 && table.getSelectedRow() >= 0)
                    showDetail(tableModel.rowAt(table.convertRowIndexToModel(table.getSelectedRow())));
            }
        });
        table.getColumnModel().getColumn(0).setPreferredWidth(UIScale.scale(190));
        table.getColumnModel().getColumn(1).setPreferredWidth(UIScale.scale(145));
        table.getColumnModel().getColumn(2).setPreferredWidth(UIScale.scale(130));
        table.getColumnModel().getColumn(3).setPreferredWidth(UIScale.scale(150));
        table.getColumnModel().getColumn(4).setPreferredWidth(UIScale.scale(150));
        table.getColumnModel().getColumn(5).setPreferredWidth(UIScale.scale(100));
        table.getColumnModel().getColumn(6).setPreferredWidth(UIScale.scale(90));
        if (!admin) table.removeColumn(table.getColumnModel().getColumn(4));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        states.add(new LoadingOverlay("Memuat penjualan…"), "loading");
        states.add(TableStyle.surface(scroll), "table");
        states.add(emptyState, "empty");
        states.add(new JPanel(new BorderLayout()), "error");
        ((CardLayout) states.getLayout()).show(states, "table");
        pagination.setOnPageChanged((nextPage, nextSize) -> { size = nextSize; load(nextPage); });
        JPanel footer = new JPanel(new BorderLayout()); footer.setOpaque(false); footer.add(pagination, BorderLayout.EAST);
        setFooter(footer); updateSortLabels();
    }

    private void buildForm() {
        saleDate.setDate(LocalDate.now());
        product.setMaximumRowCount(12);
        product.getAccessibleContext().setAccessibleName("Cari barang berdasarkan kode atau nama");
        product.addPropertyChangeListener("resolvedProduct", event -> updateSelectedProduct());
        quantity.addActionListener(event -> addSelectedProduct());
        saleDate.setEnabled(false);
        salePrice.textField().setEditable(false);
        salePrice.textField().setBackground(UiColors.READ_ONLY);
        PillButton.style(addItemButton, "soft");
        addItemButton.addActionListener(event -> addSelectedProduct());
        ValidationField.clearOnEdit(quantity, quantity);
        ValidationField.clearOnEdit(salePrice.textField(), salePrice);
        product.addPropertyChangeListener("resolvedProduct", event -> ValidationField.clear(product));
        saleDate.addDateChangeListener(event -> ValidationField.clear(saleDate));
        PillButton.style(saveButton, "primary");
        saveButton.addActionListener(event -> saveSale());
        cancelButton.addActionListener(event -> closeForm());

        TableStyle.apply(itemsTable);
        itemsTable.setFillsViewportHeight(true);
        itemsTable.setFont(UiTypography.BODY);
        itemsTable.getTableHeader().setFont(UiTypography.TABLE_HEADER);
        itemsTable.getTableHeader().setReorderingAllowed(false);
        itemsTable.getColumnModel().getColumn(4).setCellEditor(new com.bengkel.inventory.desktop.ui.component.QuantityEditor());
        for (int column = 3; column <= 6; column++) TableStyle.align(itemsTable, column, SwingConstants.RIGHT);
        itemsTable.getColumnModel().getColumn(6).setCellRenderer(moneyRenderer());
        itemsTable.getColumnModel().getColumn(7).setCellEditor(new RemoveItemEditor());
        for (int column = 0; column < 7; column++) itemsTable.getColumnModel().getColumn(column).setCellRenderer(new SaleItemRenderer(column));
        itemsTable.getColumnModel().getColumn(7).setCellRenderer(new TableStyle.ActionCell("Hapus"));
        itemsTable.removeColumn(itemsTable.getColumnModel().getColumn(3));
        itemsTable.removeColumn(itemsTable.getColumnModel().getColumn(0));
    }

    private JComponent buildSaleForm() {
        JPanel form = new JPanel(new BorderLayout(UiSpacing.MD, UiSpacing.MD));
        form.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout()); heading.setOpaque(false);
        JLabel title = new JLabel("Penjualan Baru"); title.setFont(UiTypography.SECTION_TITLE); title.setForeground(UiColors.TEXT_PRIMARY);
        JButton back = new JButton("Kembali ke daftar"); back.addActionListener(event -> closeForm());
        JPanel formTitle = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.SM), 0));
        formTitle.setOpaque(false);
        formTitle.add(title);
        formTitle.add(new Badge("Shortcut F2", UiColors.INFO_BG, UiColors.INFO));
        heading.add(formTitle, BorderLayout.WEST); heading.add(back, BorderLayout.EAST); form.add(heading, BorderLayout.NORTH);

        JPanel body = new FormStack();
        JPanel transaction = cardPanel(); transaction.setLayout(new GridBagLayout());
        GridBagConstraints c = constraints();
        addField(transaction, c, 0, 0, "Tanggal server", ValidationField.wrap(saleDate));
        transactionNumber.setForeground(UiColors.TEXT_SECONDARY);
        addField(transaction, c, 1, 0, "No. Transaksi", transactionNumber);
        body.add(transaction); body.add(Box.createVerticalStrut(UiSpacing.SM));

        JPanel entry = cardPanel(); entry.setLayout(new GridBagLayout()); c = constraints();
        addField(entry, c, 0, 0, "Barang *", ValidationField.wrap(product));
        addField(entry, c, 1, 0, "Jumlah *", ValidationField.wrap(quantity));
        addField(entry, c, 2, 0, "Harga otomatis", ValidationField.wrap(salePrice));
        c.gridx = 3; c.gridy = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE; c.anchor = GridBagConstraints.LINE_END;
        entry.add(addItemButton, c);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 4; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        entryError.setFont(UiTypography.SMALL); entryError.setForeground(UiColors.DANGER); entry.add(entryError, c);
        c.gridy++; entry.add(stockChip, c);
        body.add(entry); body.add(Box.createVerticalStrut(UiSpacing.SM));

        JPanel details = cardPanel(); details.setLayout(new BorderLayout(UiSpacing.SM, UiSpacing.SM));
        JLabel detailsTitle = new JLabel("Daftar Barang"); detailsTitle.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        details.add(detailsTitle, BorderLayout.NORTH);
        details.add(TransactionLayout.items(itemsTable), BorderLayout.CENTER);
        body.add(details);
        JScrollPane scroll = new JScrollPane(body); scroll.setBorder(null); scroll.setOpaque(false); scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(UiSpacing.MD); form.add(scroll, BorderLayout.CENTER);
        statusMessage.setFont(UiTypography.SMALL); statusMessage.setForeground(UiColors.DANGER);
        transactionFooter = TransactionLayout.footer(new JLabel("TOTAL PENJUALAN (OTOMATIS)"), totalLabel,
                admin ? profitLabel : null, statusMessage, cancelButton, saveButton);
        form.add(transactionFooter, BorderLayout.SOUTH);
        return form;
    }

    private void addSelectedProduct() {
        ProductDto selected = product.getSelectedProduct();
        if (selected == null) {
            entryError.setForeground(UiColors.DANGER);
            entryError.setText("Pilih barang dari daftar terlebih dahulu.");
            ValidationField.reject(product);
            product.requestFocusInWindow();
            return;
        }
        int available = availableStock(selected);
        int amount;
        try {
            amount = Integer.parseInt(quantity.getText().trim());
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException exception) {
            entryError.setForeground(UiColors.DANGER);
            entryError.setText("Jumlah harus berupa bilangan bulat lebih dari 0.");
            ValidationField.reject(quantity);
            quantity.requestFocusInWindow();
            return;
        }
        if (amount > available) {
            entryError.setForeground(UiColors.DANGER);
            entryError.setText("Sisa stok " + selected.namaBarang() + " hanya " + available + " " + selected.satuan() + ".");
            ValidationField.reject(quantity);
            quantity.requestFocusInWindow();
            return;
        }
        itemsModel.add(selected, amount);
        draftActive = true;
        updateProductDisplay(false);
        quantity.setText("1"); statusMessage.setText(" "); product.requestFocusInWindow();
    }

    private int availableStock(ProductDto selected) {
        return itemsModel.rows.stream().filter(line -> line.product.id().equals(selected.id()))
                .findFirst().map(line -> Math.max(0, selected.stok() - line.quantity)).orElse(selected.stok());
    }

    private void updateSelectedProduct() {
        updateProductDisplay(true);
    }

    private void updateProductDisplay(boolean resetPrice) {
        ProductDto selected = product.getSelectedProduct();
        if (selected == null) {
            stockChip.showStock(null, 0, false);
            if (resetPrice) salePrice.setValue(BigDecimal.ZERO);
            addItemButton.setEnabled(!saving && formOpen); return;
        }
        int available = availableStock(selected);
        if (!savedFeedback) stockChip.showStock(selected, available, false);
        salePrice.setValue(selected.effectivePrice());
        entryError.setForeground(available <= 0 ? UiColors.DANGER : UiColors.INFO);
        entryError.setText(available <= 0 ? "Stok yang bisa ditambahkan sudah habis."
                : selected.hargaDiskon() == null ? "Harga manual dari Owner"
                : "Diskon aktif · Harga manual " + MoneyFormatter.format(selected.hargaJual()));
        addItemButton.setEnabled(!saving && formOpen && available > 0);
    }

    public void openNewSale() {
        reference = TransactionReference.next();
        formVersion++; formOpen = true; draftActive = true; pendingProductId = null;
        timeoutUncertain = false; createButton.setText("Penjualan Baru");
        saleDate.setDate(LocalDate.now()); itemsModel.clear(); statusMessage.setText(" "); entryError.setText(" ");
        product.setSelectedItem(null); quantity.setText("1"); salePrice.setValue(BigDecimal.ZERO);
        resetSavedFeedback();
        updateSelectedProduct();
        saveButton.setText("Simpan Penjualan"); saveButton.setEnabled(false); setFormEnabled(true);
        setHeaderAction(null); setFilterAreaVisible(false); setFooter(null);
        ((CardLayout) pages.getLayout()).show(pages, FORM);
        loadProducts(null);
        product.requestFocusInWindow();
    }

    @Override protected boolean isAffected(AppEventBus.DataChanged event) {
        return event.jenis() == AppEventBus.Kind.PRODUCT || event.jenis() == AppEventBus.Kind.STOCK
                || event.jenis() == AppEventBus.Kind.SALE;
    }

    @Override public boolean onDataChanged(AppEventBus.DataChanged event) {
        boolean affected = super.onDataChanged(event);
        if (event.jenis() == AppEventBus.Kind.PRODUCT || event.jenis() == AppEventBus.Kind.STOCK) productsStale = true;
        return affected;
    }

    @Override protected void refreshData() {
        if (formOpen) { if (productsStale && !saving) loadProducts(null); }
        else load(page);
    }

    private void loadProducts(Runnable afterLoad) {
        int version = formVersion;
        new SwingTask<>(() -> {
            List<ProductDto> result = new ArrayList<>(); int current = 0; int pages;
            do {
                PageDto<ProductDto> batch = productApi.findAll("", null, null, null, "ACTIVE", current, 100, "namaBarang,asc");
                result.addAll(batch.content().stream().filter(ProductDto::hargaDisetujui).toList()); pages = batch.totalPages(); current++;
            } while (current < pages);
            return List.copyOf(result);
        }, result -> {
            products = result; productsStale = false;
            if (version == formVersion) {
                product.setProducts(result);
                if (pendingProductId != null) {
                    result.stream().filter(item -> item.id().equals(pendingProductId)).findFirst().ifPresent(product::setSelectedItem);
                    pendingProductId = null;
                }
                updateProductDisplay(false); itemsModel.refreshProducts(result);
            }
            if (afterLoad != null) afterLoad.run();
        }, throwable -> {
            if (version == formVersion) Toast.show(getRootPane().getLayeredPane(), "Daftar barang gagal dimuat. Periksa koneksi server.", Toast.Type.ERROR);
        }, () -> { }).execute();
    }

    public void saveActiveForm() { saveSale(); }

    private void saveSale() {
        if (saving || !formOpen) return;
        if (saleDate.getDate() == null) {
            statusMessage.setText("Tanggal penjualan wajib diisi.");
            ValidationField.reject(saleDate);
            saleDate.getComponentDateTextField().requestFocusInWindow();
            return;
        }
        if (itemsTable.isEditing() && !itemsTable.getCellEditor().stopCellEditing()) return;
        if (itemsModel.rows.isEmpty()) { Toast.show(getRootPane().getLayeredPane(), "Tambahkan minimal satu barang.", Toast.Type.WARNING); return; }
        if (!itemsModel.validStock()) { statusMessage.setText(itemsModel.stockError()); saveButton.setEnabled(false); return; }
        if (admin && itemsModel.hasLoss() && !ConfirmDialog.confirm(this, "Ada barang dijual rugi. Lanjutkan?",
                "Harga jual lebih rendah daripada harga beli untuk salah satu barang.", "Lanjutkan", true)) return;
        SaleCreateRequest request = new SaleCreateRequest(saleDate.getDate().atTime(LocalDateTime.now().toLocalTime()),
                itemsModel.requests(), reference);
        BigDecimal estimate = itemsModel.total();
        if (!ConfirmDialog.confirm(this, "Simpan penjualan?", request.items().size() + " barang · "
                + MoneyFormatter.format(estimate) + ". Stok akan berkurang.", "Simpan", false)) return;
        saving = true; setFormEnabled(false); PillButton.saving(saveButton, "Menyimpan…");
        ProductDto selectedAtSave = product.getSelectedProduct();
        SaleItemRequest changed = selectedAtSave == null ? null : request.items().stream()
                .filter(item -> selectedAtSave.id().equals(item.productId())).findFirst().orElse(null);
        new SwingTask<>(() -> saleApi.create(request), result -> {
            reference = TransactionReference.next();
            savedFeedback = true;
            draftActive = false;
            transactionNumber.setText(result.nomorTransaksi() + " (Tersimpan)");
            transactionNumber.setForeground(UiColors.SUCCESS);
            PillButton.complete(saveButton, "Tersimpan");
            AppEventBus.publish(AppEventBus.Kind.STOCK);
            AppEventBus.publish(AppEventBus.Kind.SALE);
            Toast.show(getRootPane().getLayeredPane(), "Penjualan " + result.nomorTransaksi()
                    + " tersimpan! Stok otomatis berkurang secara real-time.", Toast.Type.SUCCESS, transactionFooter);
            if (changed != null) {
                new SwingTask<>(() -> productApi.findById(changed.productId()), latest -> {
                    if (savedFeedback) stockChip.showSaved(latest, changed.jumlah(), false);
                }, error -> {
                    if (savedFeedback) stockChip.showStock(null, 0, false);
                }, () -> { }).execute();
            }
            savedTimer = new javax.swing.Timer(2000, event -> {
                resetSavedFeedback();
                itemsModel.clear();
                product.setSelectedItem(null);
                quantity.setText("1");
                saving = false;
                setFormEnabled(true);
                loadProducts(null);
                product.requestFocusInWindow();
            });
            savedTimer.setRepeats(false);
            savedTimer.start();
        }, throwable -> {
            if (throwable instanceof ApiException exception && "INSUFFICIENT_STOCK".equals(exception.code())) {
                statusMessage.setText(exception.getMessage());
                itemsModel.markStockError(exception.getMessage());
                productsStale = true;
                loadProducts(() -> { itemsModel.fireTableDataChanged(); updateSummary(); });
                javax.swing.JOptionPane.showMessageDialog(this, exception.getMessage() + ". Stok terbaru dimuat; sesuaikan jumlah lalu simpan kembali.",
                        "Penjualan belum tersimpan", javax.swing.JOptionPane.ERROR_MESSAGE);
            } else if (throwable instanceof ApiException exception && "INVALID_TRANSACTION".equals(exception.code())) {
                productsStale = true;
                loadProducts(null);
                javax.swing.JOptionPane.showMessageDialog(this, exception.getMessage()
                        + " Periksa kembali harga dan total sebelum menyimpan.", "Penjualan belum tersimpan",
                        javax.swing.JOptionPane.WARNING_MESSAGE);
            } else if (throwable instanceof ApiException exception && "TIMEOUT".equals(exception.code())) {
                javax.swing.JOptionPane.showMessageDialog(this,
                        "Waktu respons habis. Penjualan mungkin sudah tersimpan. Periksa daftar penjualan sebelum mencoba lagi.",
                        "Periksa daftar penjualan", javax.swing.JOptionPane.WARNING_MESSAGE);
                timeoutUncertain = true; formOpen = false; createButton.setText("Kembali ke draft");
                ((CardLayout) pages.getLayout()).show(pages, LIST); restoreListChrome(); load(page);
            } else {
                String message = throwable instanceof ApiException exception ? exception.getMessage()
                        : "Penjualan gagal disimpan. Periksa koneksi server lalu coba lagi.";
                Toast.show(getRootPane().getLayeredPane(), message, Toast.Type.ERROR);
            }
        }, () -> { if (!savedFeedback) { saving = false; resetSavedFeedback(); setFormEnabled(true); } }).execute();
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
        saveButton.setText("Simpan Penjualan");
    }

    private void closeForm() {
        if (saving && !savedFeedback) return;
        if (savedFeedback) resetSavedFeedback();
        if (draftActive && !ConfirmDialog.confirm(this, "Tinggalkan penjualan?", "Data penjualan yang belum disimpan akan dihapus.", "Tinggalkan", true)) return;
        itemsModel.clear(); formVersion++; formOpen = false; draftActive = false;
        ((CardLayout) pages.getLayout()).show(pages, LIST); restoreListChrome();
    }

    private void restoreListChrome() { setHeaderAction(createButton); setFilterAreaVisible(true); }
    private void setFormEnabled(boolean enabled) {
        saleDate.setEnabled(false); product.setEnabled(enabled); quantity.setEnabled(enabled);
        salePrice.textField().setEnabled(enabled);
        cancelButton.setEnabled(enabled);
        ProductDto selected = product.getSelectedProduct();
        addItemButton.setEnabled(enabled && selected != null && selected.stok() > 0);
        itemsTable.setEnabled(enabled); updateSummary();
    }

    private void updateSummary() {
        if (updatingSummary) return;
        if (!savedFeedback) updateProductDisplay(false);
        updatingSummary = true;
        try {
            totalLabel.setText(MoneyFormatter.format(itemsModel.total()));
            if (admin) {
                BigDecimal profit = itemsModel.totalProfit();
                profitLabel.setText("Estimasi Keuntungan: " + MoneyFormatter.format(profit));
                profitLabel.setForeground(profit.signum() < 0 ? UiColors.DANGER : UiColors.SUCCESS);
            }
            statusMessage.setText(itemsModel.validStock() ? " " : itemsModel.stockError());
            saveButton.setEnabled(!saving && !itemsModel.rows.isEmpty() && itemsModel.validStock());
        } finally { updatingSummary = false; }
    }

    private void load(int requestedPage) {
        page = requestedPage; int sequence = ++requestSequence;
        long token = loadingDelay.begin(() -> { if (sequence == requestSequence) { ((CardLayout) states.getLayout()).show(states, "loading"); setFooter(null); } });
        LocalDate start = startFilter.getDate(), end = endFilter.getDate();
        String query = keyword.getText().trim(), requestedSort = sort; int requestedSize = size;
        new SwingTask<>(() -> saleApi.findAll(query, start == null ? null : start.toString(), end == null ? null : end.toString(),
                requestedPage, requestedSize, requestedSort), result -> {
            loadingDelay.cancel(token); if (sequence == requestSequence) showResults(result);
        }, throwable -> { loadingDelay.cancel(token); if (sequence == requestSequence) showError(throwable); }, () -> { }).execute();
    }

    private void showResults(PageDto<SaleDto> result) {
        tableModel.setRows(result.content());
        if (result.content().isEmpty()) {
            ((CardLayout) states.getLayout()).show(states, "empty");
        } else ((CardLayout) states.getLayout()).show(states, "table");
        pagination.setPage(result.page(), result.size(), result.totalElements(), result.totalPages());
        setFooter(result.totalElements() > 0 ? pagination : null);
    }

    private void showError(Throwable throwable) {
        String message = throwable instanceof ApiException exception ? exception.getMessage() : "Periksa koneksi server lalu coba lagi.";
        states.add(new ErrorStatePanel(message, () -> load(page)), "error");
        ((CardLayout) states.getLayout()).show(states, "error"); setFooter(null);
    }

    public boolean confirmNavigationAway() {
        if (saving && !savedFeedback) return false;
        if (savedFeedback) resetSavedFeedback();
        if (draftActive && !ConfirmDialog.confirm(this, "Tinggalkan penjualan?",
                "Data penjualan yang belum disimpan akan dihapus.", "Tinggalkan", true)) return false;
        itemsModel.clear(); formVersion++; draftActive = false; formOpen = false; timeoutUncertain = false;
        ((CardLayout) pages.getLayout()).show(pages, LIST); restoreListChrome();
        return true;
    }

    private void showDetail(SaleDto sale) {
        new SwingTask<>(() -> saleApi.findById(sale.id()), result -> ScrimDialog.show(detailDialog(result)),
                throwable -> Toast.show(getRootPane().getLayeredPane(), "Detail penjualan gagal dimuat.", Toast.Type.ERROR), () -> { }).execute();
    }

    private JDialog detailDialog(SaleDetailDto detail) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Detail Penjualan", JDialog.ModalityType.APPLICATION_MODAL);
        JPanel content = new JPanel(new BorderLayout(UiSpacing.MD, UiSpacing.MD)); content.setBackground(UiColors.BG_APP);
        content.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.MD, UiSpacing.MD, UiSpacing.MD));
        JPanel meta = cardPanel(); meta.setLayout(new GridBagLayout()); GridBagConstraints c = constraints();
        addField(meta, c, 0, 0, "No. Transaksi", new JLabel(detail.nomorTransaksi()));
        addField(meta, c, 1, 0, "Tanggal", new JLabel(DateFormatter.format(detail.tanggal())));
        addField(meta, c, 0, 1, "Dicatat oleh",
                com.bengkel.inventory.desktop.ui.component.PlainText.label(detail.username()));
        String[] columns = {"Kode", "Nama Barang", "Satuan", "Jumlah", "Harga Jual", "Total Modal", "Subtotal", "Keuntungan"};
        Object[][] rows = detail.details().stream().map(item -> new Object[]{item.kodeBarang(), item.namaBarang(), item.satuan(),
            item.jumlah(), item.hargaJual(), item.totalModal(), item.subtotal(), item.keuntungan()}).toArray(Object[][]::new);
        JTable details = new JTable(rows, columns); details.setRowHeight(UiSpacing.NAVIGATION_ITEM_HEIGHT); TableStyle.apply(details); details.setEnabled(false);
        for (int column = 4; column < 8; column++) details.getColumnModel().getColumn(column).setCellRenderer(moneyRenderer());
        if (!admin) {
            details.removeColumn(details.getColumnModel().getColumn(7));
            details.removeColumn(details.getColumnModel().getColumn(5));
        }
        JPanel bottom = new JPanel(new GridBagLayout()); bottom.setOpaque(false); GridBagConstraints bc = constraints();
        bc.gridx = 0; bc.gridy = 0; bc.weightx = 1; bc.anchor = GridBagConstraints.LINE_END;
        bottom.add(new JLabel("Total Penjualan"), bc);
        bc.gridx = 1; bc.weightx = 0; bc.insets = new Insets(0, UiSpacing.MD, 0, 0);
        bottom.add(new JLabel(MoneyFormatter.format(detail.total())), bc);
        if (admin) {
            bc.gridx = 0; bc.gridy = 1;
            bottom.add(new JLabel("Total Modal"), bc); bc.gridy++;
            bottom.add(new JLabel("Keuntungan"), bc);
            bc.gridx = 1; bc.gridy = 1;
            bottom.add(new JLabel(MoneyFormatter.format(detail.totalModal())), bc); bc.gridy++;
            bottom.add(new JLabel(MoneyFormatter.format(detail.totalKeuntungan())), bc);
        }
        content.add(meta, BorderLayout.NORTH); content.add(new JScrollPane(details), BorderLayout.CENTER); content.add(bottom, BorderLayout.SOUTH);
        JButton close = new JButton("Tutup"); close.addActionListener(event -> ScrimDialog.close(dialog));
        JPanel outer = new JPanel(new BorderLayout()); outer.setBackground(UiColors.BG_APP); outer.add(content, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT)); actions.setOpaque(false); actions.add(close); outer.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(outer); dialog.setSize(new Dimension(UiSpacing.PURCHASE_DIALOG_WIDTH, UiSpacing.PURCHASE_DIALOG_HEIGHT));
        dialog.setLocationRelativeTo(this); return dialog;
    }

    private void updateSortLabels() {
        for (int column = 0; column < SORT_FIELDS.length; column++) {
            if (SORT_FIELDS[column] == null) continue;
            String base = COLUMNS[column].replaceAll(" [↑↓]$", "");
            table.getColumnModel().getColumn(column).setHeaderValue(base + (SORT_FIELDS[column].equals(sortField) ? ascending ? " ↑" : " ↓" : ""));
        }
        table.getTableHeader().repaint();
    }

    private JPanel cardPanel() {
        JPanel panel = new JPanel(); panel.setBackground(UiColors.BG_SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM)));
        return panel;
    }

    private static GridBagConstraints constraints() {
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(UiSpacing.XS, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM);
        c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; return c;
    }

    private void addField(JPanel panel, GridBagConstraints c, int col, int row, String label, Component field) {
        c.gridx = col; c.gridy = row * 2; c.weightx = 1;
        if (!label.isBlank()) {
            JLabel title = new JLabel(label); title.setFont(UiTypography.SMALL);
            title.setLabelFor(field instanceof javax.swing.JLayer<?> layer ? layer.getView() : field);
            panel.add(title, c);
        }
        c.gridy++; if (field instanceof JComponent component) component.setPreferredSize(new Dimension(0, UIScale.scale(UiSpacing.INPUT_HEIGHT)));
        panel.add(field, c);
    }

    private static DatePicker datePicker() {
        DatePickerSettings settings = new DatePickerSettings(); DateRangeDialog.format(settings); DatePicker picker = new DatePicker(settings); PillButton.styleCalendar(picker); return picker;
    }

    private DefaultTableCellRenderer moneyRenderer() {
        return new TableStyle.CellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                    boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT); setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SM, 0, UiSpacing.SM));
                if (value instanceof BigDecimal amount) setText(MoneyFormatter.format(amount)); return this;
            }
        };
    }

    private final class DetailEditor extends AbstractCellEditor implements TableCellEditor {
        private final JButton button = new JButton("Lihat"); private SaleDto selected;
        private DetailEditor() {
            PillButton.small(button, "outline"); button.addActionListener(event -> { fireEditingStopped(); showDetail(selected); }); }
        @Override public Component getTableCellEditorComponent(JTable source, Object value, boolean selectedRow, int row, int column) {
            selected = tableModel.rowAt(source.convertRowIndexToModel(row)); return button;
        }
        @Override public Object getCellEditorValue() { return null; }
    }

    private final class RemoveItemEditor extends AbstractCellEditor implements TableCellEditor {
        private final JButton button = new JButton("Hapus"); private int row;
        private RemoveItemEditor() {
            PillButton.small(button, "remove"); button.addActionListener(event -> { fireEditingStopped(); itemsModel.remove(row); }); }
        @Override public Component getTableCellEditorComponent(JTable source, Object value, boolean selected, int row, int column) {
            this.row = source.convertRowIndexToModel(row); return button;
        }
        @Override public Object getCellEditorValue() { return null; }
    }

    private final class SaleItemRenderer extends TableStyle.CellRenderer {
        private final int renderedColumn;
        private SaleItemRenderer(int column) { renderedColumn = column; }
        @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focused, row, column);
            setForeground(selected ? source.getSelectionForeground() : source.getForeground());
            int modelRow = source.convertRowIndexToModel(row); SaleLine line = itemsModel.rows.get(modelRow);
            setBackground(selected ? source.getSelectionBackground() : admin && line.isLoss() ? UiColors.LOW_STOCK_BG : source.getBackground());
            if (!selected && (line.stockError || line.quantity > line.product.stok())) setBackground(UiColors.DANGER_BG);
            if (!selected && renderedColumn == 4 && line.quantity > line.product.stok()) setForeground(UiColors.DANGER);
            if (renderedColumn == 1) setFont(UiTypography.CODE);
            if (renderedColumn == 2 || renderedColumn == 4 || renderedColumn == 6) setFont(UiTypography.BUTTON_SMALL);
            if (renderedColumn == 4) setText(line.quantity + " " + line.product.satuan());
            if (renderedColumn == 5 && line.product.hargaDiskon() != null && !selected) setForeground(UiColors.SUCCESS);
            if (value instanceof BigDecimal money) { setHorizontalAlignment(SwingConstants.RIGHT); setText(MoneyFormatter.format(money)); }
            setToolTipText(line.quantity > line.product.stok() ? "Stok hanya " + line.product.stok() + " " + line.product.satuan()
                    : TableStyle.tooltip(source, this, column));
            return this;
        }
    }

    private final class SaleItemsModel extends AbstractTableModel {
        private final List<SaleLine> rows = new ArrayList<>();
        private final String[] columns = {"No", "Kode", "Nama Barang", "Stok Tersedia", "Jumlah", "Harga Jual", "Subtotal", "Aksi"};
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public Object getValueAt(int row, int column) {
            SaleLine item = rows.get(row);
            return switch (column) { case 0 -> row + 1; case 1 -> item.product.kodeBarang(); case 2 -> item.product.namaBarang();
                case 3 -> item.product.stok() + " " + item.product.satuan(); case 4 -> item.quantity; case 5 -> item.price();
                case 6 -> item.price().multiply(BigDecimal.valueOf(item.quantity)); default -> "Hapus"; };
        }
        @Override public Class<?> getColumnClass(int column) { return column == 5 || column == 6 ? BigDecimal.class : Object.class; }
        @Override public boolean isCellEditable(int row, int column) { return column == 4 || column == 7; }
        @Override public void setValueAt(Object value, int row, int column) {
            SaleLine item = rows.get(row);
            try {
                if (column == 4) { int amount = Integer.parseInt(value.toString().trim()); if (amount < 1) throw new NumberFormatException(); item.quantity = amount; }
                item.stockError = false;
            } catch (NumberFormatException ex) { Toast.show(getRootPane().getLayeredPane(), "Jumlah tidak valid.", Toast.Type.WARNING); }
            fireTableRowsUpdated(row, row); updateSummary();
        }
        private void add(ProductDto selected, int amount) {
            for (SaleLine line : rows) if (line.product.id().equals(selected.id())) {
                try { line.quantity = Math.addExact(line.quantity, amount); }
                catch (ArithmeticException ex) { Toast.show(getRootPane().getLayeredPane(), "Jumlah barang melebihi batas.", Toast.Type.WARNING); return; }
                fireTableDataChanged(); updateSummary(); return;
            }
            rows.add(new SaleLine(selected, amount)); fireTableDataChanged(); updateSummary();
        }
        private void remove(int row) { if (row >= 0 && row < rows.size()) rows.remove(row); fireTableDataChanged(); updateSummary(); }
        private void clear() { rows.clear(); fireTableDataChanged(); updateSummary(); }
        private BigDecimal total() { return rows.stream().map(line -> line.price().multiply(BigDecimal.valueOf(line.quantity))).reduce(BigDecimal.ZERO, BigDecimal::add); }
        private BigDecimal totalProfit() { return rows.stream().map(line -> line.price().subtract(line.product.hargaBeli()).multiply(BigDecimal.valueOf(line.quantity))).reduce(BigDecimal.ZERO, BigDecimal::add); }
        private boolean hasLoss() { return rows.stream().anyMatch(SaleLine::isLoss); }
        private boolean validStock() { return rows.stream().allMatch(line -> line.available && line.quantity <= line.product.stok()); }
        private String stockError() {
            return rows.stream().filter(line -> !line.available || line.quantity > line.product.stok()).findFirst()
                    .map(line -> line.available
                            ? "Stok " + line.product.namaBarang() + " hanya " + line.product.stok() + " " + line.product.satuan() + "."
                            : "Barcode " + line.product.kodeBarang() + " sudah tidak tersedia. Hapus dari daftar.")
                    .orElse(" ");
        }
        private void markStockError(String message) {
            statusMessage.setText(message);
            rows.stream().filter(line -> message.toLowerCase(Locale.ROOT)
                    .contains(line.product.namaBarang().toLowerCase(Locale.ROOT)))
                    .forEach(line -> line.stockError = true);
            fireTableDataChanged(); updateSummary();
        }
        private void refreshProducts(List<ProductDto> latest) {
            var currentProducts = new java.util.HashMap<Long, ProductDto>();
            for (ProductDto item : latest) currentProducts.put(item.id(), item);
            for (SaleLine line : rows) {
                ProductDto current = currentProducts.get(line.product.id());
                line.available = current != null;
                if (line.available) {
                    line.product = current;
                    line.stockError = false;
                }
            }
            fireTableDataChanged(); updateSummary();
        }
        private List<SaleItemRequest> requests() { return rows.stream().map(line -> new SaleItemRequest(line.product.id(), line.quantity, line.price())).toList(); }
    }

    private static final class SaleLine {
        private ProductDto product;
        private int quantity;
        private boolean stockError;
        private boolean available = true;
        private SaleLine(ProductDto product, int quantity) {
            this.product = product;
            this.quantity = quantity;
        }
        private BigDecimal price() { return product.effectivePrice(); }
        private boolean isLoss() { return price().compareTo(product.hargaBeli()) < 0; }
    }

    private static final class SaleTableModel extends AbstractTableModel {
        private List<SaleDto> rows = List.of();
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int column) { return COLUMNS[column]; }
        @Override public Object getValueAt(int row, int column) {
            SaleDto sale = rows.get(row);
            return switch (column) { case 0 -> sale.nomorTransaksi(); case 1 -> DateFormatter.format(sale.tanggal());
                case 2 -> sale.jumlahBarang(); case 3 -> sale.total(); case 4 -> sale.totalKeuntungan();
                case 5 -> "COMPLETED".equals(sale.status()) ? "Selesai" : sale.status(); default -> "Lihat"; };
        }
        @Override public Class<?> getColumnClass(int column) { return column == 3 || column == 4 ? BigDecimal.class : Object.class; }
        @Override public boolean isCellEditable(int row, int column) { return column == 6; }
        private SaleDto rowAt(int row) { return rows.get(row); }
        private void setRows(List<SaleDto> values) { rows = List.copyOf(values); fireTableDataChanged(); }
    }
}
