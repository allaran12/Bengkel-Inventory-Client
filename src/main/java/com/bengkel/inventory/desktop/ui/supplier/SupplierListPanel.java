package com.bengkel.inventory.desktop.ui.supplier;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.SupplierApi;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.LoadingDelay;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.ui.component.MotionTable;
import com.bengkel.inventory.desktop.ui.component.ScrimDialog;
import com.bengkel.inventory.desktop.ui.component.PlainText;
import com.bengkel.inventory.desktop.ui.component.WrappingFlowLayout;
import com.formdev.flatlaf.util.UIScale;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.SupplierDto;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.ErrorStatePanel;
import com.bengkel.inventory.desktop.ui.component.LoadingOverlay;
import com.bengkel.inventory.desktop.ui.component.PaginationBar;
import com.bengkel.inventory.desktop.ui.component.Toast;
import com.bengkel.inventory.desktop.util.SwingTask;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;

public class SupplierListPanel extends BasePagePanel {

    private static final String[] COLUMNS = {"Nama Supplier", "Telepon", "Alamat", "Status", "Aksi"};
    private static final String[] SORT_FIELDS = {"namaSupplier", "telepon", "alamat", "status"};
    private final SupplierApi supplierApi;
    private final SupplierTableModel tableModel = new SupplierTableModel();
    private final JTable table = new MotionTable(tableModel);
    private final PaginationBar pagination = new PaginationBar();
    private final LoadingDelay loadingDelay = new LoadingDelay(300);
    private final JComboBox<StatusOption> statusFilter = new JComboBox<>(new StatusOption[]{
        new StatusOption("Aktif", "ACTIVE"), new StatusOption("Nonaktif", "INACTIVE"),
        new StatusOption("Semua", "ALL")});
    private final JTextField searchField = new JTextField(25);
    private final JPanel states = new JPanel(new CardLayout());
    private final Timer searchTimer;
    private int page;
    private int size = 20;
    private String sort = "namaSupplier,asc";
    private String sortField = "namaSupplier";
    private boolean ascending = true;
    private int requestSequence;

    public SupplierListPanel(SupplierApi supplierApi) {
        super("Supplier", "Kelola data pemasok barang bengkel.");
        this.supplierApi = supplierApi;
        searchTimer = new Timer(350, event -> load(0));
        searchTimer.setRepeats(false);
        buildPage();
    }

    @Override protected boolean isAffected(AppEventBus.DataChanged event) {
        return event.jenis() == AppEventBus.Kind.SUPPLIER;
    }

    @Override public void onPageShown() {
        consumeDataStale();
        load(page);
    }

    private void buildPage() {
        JButton addButton = new JButton("Tambah Supplier");
        addButton.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        addButton.getAccessibleContext().setAccessibleName("Tambah supplier baru");
        addButton.addActionListener(event -> editSupplier(null));
        setHeaderAction(addButton);

        searchField.setToolTipText("Cari berdasarkan nama atau telepon");
        searchField.getAccessibleContext().setAccessibleName("Cari supplier berdasarkan nama atau telepon");
        searchField.putClientProperty("JTextField.placeholderText", "Cari nama atau telepon");
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent event) { searchTimer.restart(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent event) { searchTimer.restart(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent event) { searchTimer.restart(); }
        });
        statusFilter.setToolTipText("Filter status supplier");
        statusFilter.getAccessibleContext().setAccessibleName("Filter status supplier");
        statusFilter.addActionListener(event -> load(0));
        JPanel filters = new JPanel(new WrappingFlowLayout());
        filters.setOpaque(false);
        filters.add(searchField);
        filters.add(new JLabel("Tampilkan:"));
        filters.add(statusFilter);
        setFilter(filters);


        TableStyle.apply(table);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setFont(UiTypography.BODY);
        table.getTableHeader().setFont(UiTypography.TABLE_HEADER);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                int column = table.getTableHeader().columnAtPoint(event.getPoint());
                if (column >= 0 && column < SORT_FIELDS.length) {
                    String field = SORT_FIELDS[column];
                    ascending = field.equals(sortField) ? !ascending : true;
                    sortField = field;
                    sort = field + "," + (ascending ? "asc" : "desc");
                    updateSortLabels();
                    load(0);
                }
            }
        });
        table.getColumnModel().getColumn(0).setPreferredWidth(UIScale.scale(230));
        table.getColumnModel().getColumn(1).setPreferredWidth(UIScale.scale(150));
        table.getColumnModel().getColumn(2).setPreferredWidth(UIScale.scale(340));
        table.getColumnModel().getColumn(3).setPreferredWidth(UIScale.scale(100));
        table.getColumnModel().getColumn(4).setPreferredWidth(UIScale.scale(190));
        table.getColumnModel().getColumn(2).setCellRenderer(new AddressRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(new com.bengkel.inventory.desktop.ui.component.BadgeCellRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new ActionRenderer());
        table.getColumnModel().getColumn(4).setCellEditor(new ActionEditor());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        states.add(new LoadingOverlay("Memuat supplier…"), "loading");
        states.add(TableStyle.surface(scroll), "table");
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

    private void load(int requestedPage) {
        page = requestedPage;
        int sequence = ++requestSequence;
        long loadingToken = loadingDelay.begin(() -> {
            if (sequence == requestSequence) {
                ((CardLayout) states.getLayout()).show(states, "loading");
                setFooter(null);
            }
        });
        StatusOption selected = (StatusOption) statusFilter.getSelectedItem();
        String status = selected == null ? "ACTIVE" : selected.value();
        String keyword = searchField.getText().trim();
        int requestedSize = size;
        String requestedSort = sort;
        new SwingTask<>(() -> supplierApi.findAll(keyword, status, requestedPage, requestedSize, requestedSort), result -> {
            loadingDelay.cancel(loadingToken);
            if (sequence == requestSequence) showResults(result);
        }, throwable -> {
            loadingDelay.cancel(loadingToken);
            if (sequence == requestSequence) showError(throwable);
        }, () -> { }).execute();
    }

    private void showResults(PageDto<SupplierDto> result) {
        tableModel.setRows(result.content());
        if (result.content().isEmpty()) {
            StatusOption selected = (StatusOption) statusFilter.getSelectedItem();
            boolean unfiltered = searchField.getText().isBlank() && selected != null && "ALL".equals(selected.value());
            EmptyStatePanel empty = new EmptyStatePanel("Supplier belum ditemukan",
                    unfiltered ? "Tambahkan supplier agar sumber pembelian dapat dicatat."
                            : "Coba kata pencarian lain atau tampilkan semua supplier.",
                    unfiltered ? "Tambah Supplier" : "Bersihkan Filter",
                    unfiltered ? () -> editSupplier(null) : () -> {
                        searchField.setText("");
                        statusFilter.setSelectedIndex(2);
                    });
            states.add(empty, "empty");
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
        states.add(new ErrorStatePanel(message, () -> load(page)), "error");
        ((CardLayout) states.getLayout()).show(states, "error");
        setFooter(null);
    }

    private void updateSortLabels() {
        for (int column = 0; column < SORT_FIELDS.length; column++) {
            String title = COLUMNS[column];
            if (SORT_FIELDS[column].equals(sortField)) title += ascending ? " (A-Z)" : " (Z-A)";
            table.getColumnModel().getColumn(column).setHeaderValue(title);
        }
        table.getTableHeader().repaint();
    }

    private void editSupplier(SupplierDto supplier) {
        ScrimDialog.show(new SupplierDialog(supplier));
    }

    private void changeStatus(SupplierDto supplier) {
        boolean activate = "INACTIVE".equals(supplier.status());
        String status = activate ? "ACTIVE" : "INACTIVE";
        String action = activate ? "Aktifkan" : "Nonaktifkan";
        if (!ConfirmDialog.confirm(this, action + " supplier?",
                "Supplier '" + supplier.namaSupplier() + "' akan "
                        + (activate ? "diaktifkan" : "dinonaktifkan") + ".", action, !activate)) return;
        new SwingTask<>(() -> supplierApi.update(supplier.id(), supplier.namaSupplier(), supplier.alamat(),
                supplier.telepon(), status), result -> {
            AppEventBus.publish(AppEventBus.Kind.SUPPLIER);
            Toast.show(getRootPane().getLayeredPane(), activate ? "Supplier diaktifkan." : "Supplier dinonaktifkan.",
                    Toast.Type.SUCCESS);
        }, this::showError, () -> { }).execute();
    }

    private final class SupplierDialog extends JDialog {
        private final SupplierDto supplier;
        private final JTextField name = new JTextField(25);
        private final JTextField phone = new JTextField(25);
        private final JTextArea address = new JTextArea(3, 25);
        private final JComboBox<StatusOption> status = new JComboBox<>(new StatusOption[]{
            new StatusOption("Aktif", "ACTIVE"), new StatusOption("Nonaktif", "INACTIVE")});
        private final JLabel error = new JLabel(" ");
        private final JButton save = new JButton("Simpan");

        private SupplierDialog(SupplierDto supplier) {
            super(javax.swing.JOptionPane.getFrameForComponent(SupplierListPanel.this),
                    supplier == null ? "Tambah Supplier" : "Ubah Supplier", true);
            this.supplier = supplier;
            buildDialog();
        }

        private void buildDialog() {
            JPanel form = new JPanel(new GridBagLayout());
            form.setBackground(UiColors.BG_SURFACE);
            form.setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.MD, UiSpacing.LG));
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0; c.gridy = 0; c.anchor = GridBagConstraints.LINE_START;
            c.insets = new Insets(0, 0, UiSpacing.XS, 0);
            form.add(new JLabel("Nama Supplier *"), c);
            c.gridy++; c.insets = new Insets(0, 0, UiSpacing.MD, 0); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
            form.add(name, c);
            c.gridy++; c.insets = new Insets(0, 0, UiSpacing.XS, 0); c.fill = GridBagConstraints.NONE;
            form.add(new JLabel("Telepon"), c);
            c.gridy++; c.insets = new Insets(0, 0, UiSpacing.MD, 0); c.fill = GridBagConstraints.HORIZONTAL;
            form.add(phone, c);
            c.gridy++; c.insets = new Insets(0, 0, UiSpacing.XS, 0); c.fill = GridBagConstraints.NONE;
            form.add(new JLabel("Alamat"), c);
            c.gridy++; c.insets = new Insets(0, 0, UiSpacing.MD, 0); c.fill = GridBagConstraints.HORIZONTAL;
            address.setLineWrap(true); address.setWrapStyleWord(true);
            form.add(new JScrollPane(address), c);
            if (supplier != null) {
                c.gridy++; c.insets = new Insets(0, 0, UiSpacing.XS, 0); c.fill = GridBagConstraints.NONE;
                form.add(new JLabel("Status"), c);
                c.gridy++; c.insets = new Insets(0, 0, UiSpacing.MD, 0); c.fill = GridBagConstraints.HORIZONTAL;
                status.setSelectedIndex("ACTIVE".equals(supplier.status()) ? 0 : 1);
                form.add(status, c);
            }
            c.gridy++; c.insets = new Insets(0, 0, UiSpacing.SM, 0);
            error.setForeground(UiColors.DANGER); error.setFont(UiTypography.SMALL);
            form.add(error, c);

            PillButton.style(save, "primary");
            JButton cancel = new JButton("Batal");
            cancel.addActionListener(event -> ScrimDialog.close(this));
            save.addActionListener(event -> submit());
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiSpacing.SM, 0));
            actions.setOpaque(false); actions.add(cancel); actions.add(save);
            JPanel content = new JPanel(new BorderLayout());
            content.setBackground(UiColors.BG_SURFACE); content.add(form, BorderLayout.CENTER); content.add(actions, BorderLayout.SOUTH);
            setContentPane(content);
            getRootPane().setDefaultButton(save);
            getRootPane().registerKeyboardAction(event -> ScrimDialog.close(this), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);
            if (supplier != null) {
                name.setText(supplier.namaSupplier()); phone.setText(supplier.telepon() == null ? "" : supplier.telepon());
                address.setText(supplier.alamat() == null ? "" : supplier.alamat());
            }
            setPreferredSize(new Dimension(440, supplier == null ? 360 : 410));
            pack(); setResizable(false); setLocationRelativeTo(SupplierListPanel.this);
            SwingUtilities.invokeLater(name::requestFocusInWindow);
        }

        private void submit() {
            String value = name.getText().trim();
            if (value.isEmpty()) { error.setText("Nama supplier wajib diisi."); name.requestFocusInWindow(); return; }
            if (value.length() > 100 || phone.getText().length() > 30 || address.getText().length() > 255) {
                error.setText("Nama maksimal 100, telepon 30, dan alamat 255 karakter."); return;
            }
            String nextStatus = supplier == null ? "ACTIVE" : ((StatusOption) status.getSelectedItem()).value();
            if (supplier != null && !supplier.status().equals(nextStatus)) {
                boolean deactivate = "INACTIVE".equals(nextStatus);
                if (!ConfirmDialog.confirm(this, deactivate ? "Nonaktifkan supplier?" : "Aktifkan supplier?",
                        "Supplier '" + value + "' akan " + (deactivate ? "dinonaktifkan" : "diaktifkan") + ".",
                        deactivate ? "Nonaktifkan" : "Aktifkan", deactivate)) return;
            }
            save.setEnabled(false); error.setText(" ");
            String addressValue = address.getText();
            String phoneValue = phone.getText();
            var task = new SwingTask<>(() -> supplier == null
                    ? supplierApi.create(value, addressValue, phoneValue)
                    : supplierApi.update(supplier.id(), value, addressValue, phoneValue, nextStatus), result -> {
                ScrimDialog.close(this);
                AppEventBus.publish(AppEventBus.Kind.SUPPLIER);
                Toast.show(SupplierListPanel.this.getRootPane().getLayeredPane(), supplier == null
                        ? "Supplier berhasil ditambahkan." : "Supplier berhasil diperbarui.", Toast.Type.SUCCESS);
            }, throwable -> {
                save.setEnabled(true);
                if (throwable instanceof ApiException exception && !exception.errors().isEmpty())
                    error.setText(exception.errors().get(0).message());
                else error.setText("Supplier gagal disimpan. Periksa koneksi lalu coba lagi.");
            }, () -> { });
            task.execute();
        }
    }

    private static class StatusRenderer extends JLabel implements TableCellRenderer {
        private StatusRenderer() { setHorizontalAlignment(SwingConstants.CENTER); setOpaque(true); }
        @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                boolean focus, int row, int column) {
            boolean active = "ACTIVE".equals(value);
            setText(active ? "Aktif" : "Nonaktif");
            setFont(UiTypography.SMALL.deriveFont(java.awt.Font.BOLD));
            setForeground(active ? UiColors.SUCCESS : UiColors.INACTIVE);
            setBackground(selected ? source.getSelectionBackground() : active ? UiColors.SUCCESS_BG : UiColors.INACTIVE_BG);
            return this;
        }
    }

    private static final class AddressRenderer extends JLabel implements TableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                boolean focus, int row, int column) {
            String address = value == null ? "—" : value.toString();
            PlainText.disableMarkup(this);
            setText(address.length() > 42 ? address.substring(0, 39) + "…" : address);
            setToolTipText(PlainText.tooltip(address));
            setFont(UiTypography.BODY);
            setBackground(selected ? source.getSelectionBackground() : source.getBackground());
            setForeground(selected ? source.getSelectionForeground() : source.getForeground());
            setOpaque(true);
            return this;
        }
    }

    private final class ActionRenderer extends JPanel implements TableCellRenderer {
        private final JButton edit = new JButton("Ubah");
        private final JButton status = new JButton("Nonaktifkan");
        private ActionRenderer() { super(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.XS), UIScale.scale(UiSpacing.XS))); setOpaque(true); PillButton.small(edit, "outline"); PillButton.small(status, "secondary"); add(edit); add(status); }
        @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                boolean focus, int row, int column) {
            SupplierDto item = tableModel.rowAt(source.convertRowIndexToModel(row));
            setBackground(selected ? source.getSelectionBackground() : source.getBackground());
            status.setText("ACTIVE".equals(item.status()) ? "Nonaktifkan" : "Aktifkan");
            return this;
        }
    }

    private final class ActionEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.XS), UIScale.scale(UiSpacing.XS)));
        private final JButton edit = new JButton("Ubah");
        private final JButton status = new JButton("Nonaktifkan");
        private SupplierDto item;
        private ActionEditor() {
            PillButton.small(edit, "outline");
            PillButton.small(status, "secondary");
            panel.add(edit); panel.add(status);
            edit.addActionListener(event -> { fireEditingStopped(); editSupplier(item); });
            status.addActionListener(event -> { fireEditingStopped(); changeStatus(item); });
        }
        @Override public Component getTableCellEditorComponent(JTable source, Object value, boolean selected, int row, int column) {
            item = tableModel.rowAt(source.convertRowIndexToModel(row));
            status.setText("ACTIVE".equals(item.status()) ? "Nonaktifkan" : "Aktifkan");
            return panel;
        }
        @Override public Object getCellEditorValue() { return null; }
    }

    private static final class SupplierTableModel extends AbstractTableModel {
        private List<SupplierDto> rows = List.of();
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int column) { return COLUMNS[column]; }
        @Override public Object getValueAt(int row, int column) {
            SupplierDto item = rows.get(row);
            return switch (column) {
                case 0 -> item.namaSupplier(); case 1 -> item.telepon() == null ? "—" : item.telepon();
                case 2 -> item.alamat(); case 3 -> item.status(); default -> item;
            };
        }
        @Override public Class<?> getColumnClass(int column) { return column == 4 ? SupplierDto.class : String.class; }
        @Override public boolean isCellEditable(int row, int column) { return column == 4; }
        private SupplierDto rowAt(int row) { return rows.get(row); }
        private void setRows(List<SupplierDto> rows) { this.rows = List.copyOf(rows); fireTableDataChanged(); }
    }

    private record StatusOption(String label, String value) {
        @Override public String toString() { return label; }
    }
}
