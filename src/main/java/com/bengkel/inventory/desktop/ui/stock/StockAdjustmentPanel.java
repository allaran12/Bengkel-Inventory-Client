package com.bengkel.inventory.desktop.ui.stock;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.ProductApi;
import com.bengkel.inventory.desktop.api.StockApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.ui.component.WrappingFlowLayout;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.bengkel.inventory.desktop.dto.StockAdjustmentCreateRequest;
import com.bengkel.inventory.desktop.dto.StockAdjustmentDto;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.ErrorStatePanel;
import com.bengkel.inventory.desktop.ui.component.LoadingDelay;
import com.bengkel.inventory.desktop.ui.component.LoadingOverlay;
import com.bengkel.inventory.desktop.ui.component.PaginationBar;
import com.bengkel.inventory.desktop.ui.component.ProductComboBox;
import com.bengkel.inventory.desktop.ui.component.Toast;
import com.bengkel.inventory.desktop.util.DateFormatter;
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
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;

public class StockAdjustmentPanel extends BasePagePanel {
    private static final String[] COLUMNS = {"Tanggal", "Kode", "Barang", "Stok Sistem", "Stok Fisik", "Selisih", "Alasan", "Oleh"};
    private final StockApi stockApi;
    private final ProductApi productApi;
    private final AdjustmentTableModel model = new AdjustmentTableModel();
    private final JTable table = new JTable(model);
    private final PaginationBar pagination = new PaginationBar();
    private final DatePicker startDate = datePicker();
    private final DatePicker endDate = datePicker();
    private final ProductComboBox productFilter = new ProductComboBox();
    private final JPanel states = new JPanel(new CardLayout());
    private final LoadingDelay loadingDelay = new LoadingDelay(300);
    private int page;
    private int size = 20;
    private int requestSequence;
    private boolean filtersLoaded;
    private ProductDto pendingProduct;

    public StockAdjustmentPanel(StockApi stockApi, ProductApi productApi) {
        super("Penyesuaian Stok", "Samakan stok di aplikasi dengan hitungan fisik di rak.");
        this.stockApi = stockApi;
        this.productApi = productApi;
        buildPage();
    }

    public void openAdjustment(ProductDto product) {
        pendingProduct = product;
        new SwingTask<>(this::loadProducts, products -> showForm(products), this::showError, () -> { }).execute();
    }

    @Override public void onPageShown() {
        consumeDataStale();
        if (!filtersLoaded) loadFilterProducts(); else load(page);
    }

    @Override protected boolean isAffected(AppEventBus.DataChanged event) {
        return event.jenis() == AppEventBus.Kind.STOCK || event.jenis() == AppEventBus.Kind.PRODUCT;
    }

    @Override public boolean onDataChanged(AppEventBus.DataChanged event) {
        boolean affected = super.onDataChanged(event);
        if (affected) filtersLoaded = false;
        return affected;
    }

    private void buildPage() {
        JButton create = new JButton("Penyesuaian Baru");
        create.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        create.addActionListener(event -> openAdjustment(null));
        setHeaderAction(create);
        startDate.setToolTipText("Tanggal mulai"); endDate.setToolTipText("Tanggal akhir");
        JButton apply = new JButton("Tampilkan");
        apply.addActionListener(event -> load(0));
        productFilter.setPreferredSize(new Dimension(UiSpacing.STOCK_PRODUCT_FILTER_WIDTH, UiSpacing.INPUT_HEIGHT));
        JPanel filters = new JPanel(new WrappingFlowLayout());
        filters.setOpaque(false);
        filters.add(new JLabel("Periode")); filters.add(startDate); filters.add(new JLabel("–")); filters.add(endDate);
        filters.add(productFilter); filters.add(apply);
        setFilter(filters);


        TableStyle.apply(table);
        table.setFillsViewportHeight(true);
        table.setFont(UiTypography.BODY);
        table.getTableHeader().setFont(UiTypography.TABLE_HEADER);
        table.getTableHeader().setReorderingAllowed(false);
        for (int column = 3; column <= 5; column++) TableStyle.align(table, column, SwingConstants.RIGHT);
        table.getColumnModel().getColumn(5).setCellRenderer(new DifferenceRenderer());
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        states.add(new LoadingOverlay("Memuat penyesuaian stok…"), "loading");
        states.add(TableStyle.surface(scroll), "table");
        states.add(new EmptyStatePanel("Belum ada penyesuaian", "Penyesuaian stok yang tersimpan akan tampil di sini.", null, null), "empty");
        setContent(states);
        pagination.setOnPageChanged((nextPage, nextSize) -> { page = nextPage; size = nextSize; load(nextPage); });
        setFooter(pagination);
    }

    private List<ProductDto> loadProducts() {
        return productApi.findAll(null, null, null, null, "ALL", 0, 100, "namaBarang,asc").content();
    }

    private void loadFilterProducts() {
        new SwingTask<>(this::loadProducts, products -> {
            filtersLoaded = true;
            productFilter.setProducts(products);
            load(page);
        }, this::showError, () -> { }).execute();
    }

    private void load(int requestedPage) {
        page = requestedPage;
        int sequence = ++requestSequence;
        long token = loadingDelay.begin(() -> { if (sequence == requestSequence) ((CardLayout) states.getLayout()).show(states, "loading"); });
        ProductDto selected = productFilter.getSelectedProduct();
        LocalDate from = startDate.getDate(), to = endDate.getDate();
        int requestedSize = size;
        new SwingTask<>(() -> stockApi.findAdjustments(selected == null ? null : selected.id(),
                from == null ? null : from.toString(), to == null ? null : to.toString(),
                requestedPage, requestedSize, "tanggal,desc"), result -> {
            loadingDelay.cancel(token);
            if (sequence == requestSequence) showResults(result);
        }, error -> { loadingDelay.cancel(token); if (sequence == requestSequence) showError(error); }, () -> { }).execute();
    }

    private void showResults(PageDto<StockAdjustmentDto> result) {
        model.setRows(result.content());
        ((CardLayout) states.getLayout()).show(states, result.content().isEmpty() ? "empty" : "table");
        pagination.setPage(result.page(), result.size(), result.totalElements(), result.totalPages());
        setFooter(result.totalElements() == 0 ? null : pagination);
    }

    private void showForm(List<ProductDto> products) {
        ProductDto selected = pendingProduct;
        if (selected != null && products.stream().noneMatch(item -> item.id().equals(selected.id()))) {
            products = new java.util.ArrayList<>(products);
            products.add(selected);
        }
        AdjustmentDialog dialog = new AdjustmentDialog(products, selected == null ? null : selected.id());
        pendingProduct = null;
        dialog.setVisible(true);
    }

    private void showError(Throwable throwable) {
        String message = throwable instanceof ApiException error ? error.getMessage() : "Periksa koneksi server lalu coba lagi.";
        states.add(new ErrorStatePanel(message, () -> { filtersLoaded = false; loadFilterProducts(); load(page); }), "error");
        ((CardLayout) states.getLayout()).show(states, "error");
    }

    private final class AdjustmentDialog extends JDialog {
        private final ProductComboBox product = new ProductComboBox();
        private final JLabel systemStock = new JLabel("Pilih barang terlebih dahulu");
        private final JSpinner physicalStock = new JSpinner(new SpinnerNumberModel(0, 0, Integer.MAX_VALUE, 1));
        private final JLabel difference = new JLabel("0");
        private final JComboBox<String> reason = new JComboBox<>(new String[]{
            "Stok opname rutin", "Barang rusak", "Barang hilang", "Salah catat"});
        private final JButton save = new JButton("Simpan");
        private final JLabel error = new JLabel(" ");
        private ProductDto selected;
        private boolean saving;

        private AdjustmentDialog(List<ProductDto> products, Long selectedProductId) {
            super((Window) SwingUtilities.getWindowAncestor(StockAdjustmentPanel.this), "Penyesuaian Stok", ModalityType.APPLICATION_MODAL);
            product.setProducts(products);
            reason.setEditable(true);
            product.addActionListener(event -> updateSelection());
            physicalStock.addChangeListener(event -> updateDifference());
            buildDialog();
            if (selectedProductId != null) products.stream().filter(item -> item.id().equals(selectedProductId))
                    .findFirst().ifPresent(item -> product.setSelectedItem(item));
            updateSelection();
        }

        private void buildDialog() {
            JPanel form = new JPanel(new GridBagLayout());
            form.setBackground(UiColors.BG_SURFACE);
            form.setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.MD, UiSpacing.LG));
            GridBagConstraints c = new GridBagConstraints(); c.gridx = 0; c.gridy = 0; c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.LINE_START;
            addField(form, c, "Barang *", product);
            JPanel balances = new JPanel(new java.awt.GridLayout(1, 3, UiSpacing.MD, 0));
            balances.setOpaque(false);
            balances.add(balanceField("Stok di aplikasi", systemStock));
            balances.add(balanceField("Stok fisik *", physicalStock));
            balances.add(balanceField("Selisih", difference));
            addField(form, c, "", balances);
            addField(form, c, "Alasan *", reason);
            error.setForeground(UiColors.DANGER);
            addField(form, c, "", error);
            PillButton.style(save, "primary");
            JButton cancel = new JButton("Batal"); cancel.addActionListener(event -> dispose());
            save.addActionListener(event -> submit());
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiSpacing.SM, 0));
            actions.setOpaque(false); actions.add(cancel); actions.add(save);
            JPanel content = new JPanel(new BorderLayout()); content.setBackground(UiColors.BG_SURFACE);
            content.add(form, BorderLayout.CENTER); content.add(actions, BorderLayout.SOUTH);
            setContentPane(content);
            form.setPreferredSize(new Dimension(com.formdev.flatlaf.util.UIScale.scale(UiSpacing.STOCK_DIALOG_WIDTH),
                    form.getPreferredSize().height));
            getRootPane().setDefaultButton(save);
            getRootPane().registerKeyboardAction(event -> dispose(), javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
            pack(); setLocationRelativeTo(StockAdjustmentPanel.this);
        }

        private JPanel balanceField(String caption, JComponent value) {
            JPanel field = new JPanel(new BorderLayout(0, UiSpacing.XS));
            field.setOpaque(false);
            JLabel label = new JLabel(caption);
            label.setFont(UiTypography.SMALL);
            label.setForeground(UiColors.TEXT_SECONDARY);
            label.setLabelFor(value);
            field.add(label, BorderLayout.NORTH);
            field.add(value, BorderLayout.CENTER);
            return field;
        }

        private void addField(JPanel form, GridBagConstraints c, String label, Component field) {
            if (!label.isBlank()) {
                JLabel title = new JLabel(label); title.setFont(UiTypography.BODY);
                title.setLabelFor(field);
                c.gridy++; c.insets = new Insets(UiSpacing.XS, 0, UiSpacing.XS, 0); form.add(title, c);
            }
            c.gridy++; c.insets = new Insets(0, 0, UiSpacing.SM, 0);
            if (!(field instanceof JPanel) && !(field instanceof JLabel)) {
                field.setPreferredSize(new Dimension(0, com.formdev.flatlaf.util.UIScale.scale(UiSpacing.INPUT_HEIGHT)));
            }
            form.add(field, c);
        }

        private void updateSelection() {
            ProductDto value = product.getSelectedProduct();
            if (value == null && product.getSelectedItem() instanceof ProductDto dto) value = dto;
            selected = value;
            systemStock.setText(selected == null ? "—" : selected.stok() + " " + selected.satuan());
            physicalStock.setValue(selected == null ? 0 : selected.stok());
            physicalStock.setEnabled(selected != null && !saving);
            updateDifference();
        }

        private void updateDifference() {
            int delta = (Integer) physicalStock.getValue() - (selected == null ? 0 : selected.stok());
            difference.setText(selected == null ? "—" : (delta > 0 ? "+" : "") + delta + " " + selected.satuan());
            difference.setForeground(delta > 0 ? UiColors.SUCCESS : delta < 0 ? UiColors.DANGER : UiColors.TEXT_SECONDARY);
            if (delta == 0 && selected != null) {
                error.setForeground(UiColors.TEXT_SECONDARY);
                error.setText("Stok sama. Penyesuaian tetap dicatat sebagai hasil pemeriksaan.");
            } else if (!saving) {
                error.setForeground(UiColors.DANGER);
                error.setText(" ");
            }
        }

        private void submit() {
            if (saving) return;
            if (selected == null) { error.setText("Pilih barang terlebih dahulu."); product.requestFocusInWindow(); return; }
            String reasonText = String.valueOf(reason.getEditor().getItem()).trim();
            if (reasonText.isBlank()) { error.setText("Alasan penyesuaian wajib diisi."); reason.requestFocusInWindow(); return; }
            int next = (Integer) physicalStock.getValue();
            String detail = selected.namaBarang() + ": " + selected.stok() + " → " + next + " " + selected.satuan()
                    + ". Alasan: " + reasonText;
            if (!ConfirmDialog.confirm(this, "Simpan penyesuaian?", detail, "Simpan", false)) return;
            saving = true; save.setEnabled(false); save.setText("Menyimpan…"); product.setEnabled(false); physicalStock.setEnabled(false); reason.setEnabled(false);
            new SwingTask<>(() -> stockApi.createAdjustment(new StockAdjustmentCreateRequest(selected.id(), next, reasonText)), result -> {
                dispose(); AppEventBus.publish(AppEventBus.Kind.STOCK);
                Toast.show(StockAdjustmentPanel.this.getRootPane().getLayeredPane(), "Penyesuaian stok berhasil disimpan.", Toast.Type.SUCCESS);
            }, throwable -> {
                saving = false; save.setEnabled(true); save.setText("Simpan"); product.setEnabled(true); reason.setEnabled(true);
                error.setText(throwable instanceof ApiException apiError ? apiError.getMessage() : "Penyesuaian gagal disimpan. Periksa koneksi lalu coba lagi.");
            }, () -> { }).execute();
        }
    }

    private static DatePicker datePicker() {
        DatePickerSettings settings = new DatePickerSettings();
        settings.setAllowKeyboardEditing(false);
        DatePicker picker = new DatePicker(settings); PillButton.styleCalendar(picker); return picker;
    }

    private static final class DifferenceRenderer extends TableStyle.CellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            if (!selected && value instanceof Integer difference) setForeground(difference > 0 ? UiColors.SUCCESS
                    : difference < 0 ? UiColors.DANGER : UiColors.TEXT_SECONDARY);
            return this;
        }
    }

    private static final class AdjustmentTableModel extends AbstractTableModel {
        private List<StockAdjustmentDto> rows = List.of();
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int column) { return COLUMNS[column]; }
        @Override public Object getValueAt(int row, int column) {
            StockAdjustmentDto item = rows.get(row);
            return switch (column) {
                case 0 -> DateFormatter.format(item.tanggal()); case 1 -> item.kodeBarang(); case 2 -> item.namaBarang();
                case 3 -> item.stokSistem(); case 4 -> item.stokFisik(); case 5 -> item.selisih();
                case 6 -> item.alasan(); case 7 -> item.username(); default -> "";
            };
        }
        @Override public Class<?> getColumnClass(int column) { return column >= 3 && column <= 5 ? Integer.class : String.class; }
        void setRows(List<StockAdjustmentDto> rows) { this.rows = List.copyOf(rows); fireTableDataChanged(); }
    }
}
