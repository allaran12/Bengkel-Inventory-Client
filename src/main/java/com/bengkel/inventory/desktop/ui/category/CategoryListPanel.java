package com.bengkel.inventory.desktop.ui.category;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.CategoryApi;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.LoadingDelay;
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
import javax.swing.AbstractAction;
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
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;

public class CategoryListPanel extends BasePagePanel {

    private static final String[] COLUMNS = {"Nama Kategori", "Status", "Aksi"};
    private static final String[] SORT_FIELDS = {"namaKategori", "status"};
    private final CategoryApi categoryApi;
    private final CategoryTableModel tableModel = new CategoryTableModel();
    private final JTable table = new MotionTable(tableModel);
    private final PaginationBar pagination = new PaginationBar();
    private final LoadingDelay loadingDelay = new LoadingDelay(300);
    private final JComboBox<StatusOption> statusFilter = new JComboBox<>(new StatusOption[]{
        new StatusOption("Aktif", "ACTIVE"), new StatusOption("Nonaktif", "INACTIVE"), new StatusOption("Semua", "ALL")});
    private final JTextField searchField = new JTextField(25);
    private final JPanel states = new JPanel(new CardLayout());
    private final Timer searchTimer;
    private final JPanel tableScroll = new JPanel(new BorderLayout());
    private int page;
    private int size = 20;
    private String sort = "namaKategori,asc";
    private String sortField = "namaKategori";
    private boolean ascending = true;
    private int requestSequence;

    public CategoryListPanel(CategoryApi categoryApi) {
        super("Kategori Barang", "Kelola pengelompokan barang bengkel.");
        this.categoryApi = categoryApi;
        setName("categoryListPanel");
        searchTimer = new Timer(350, event -> load(0));
        searchTimer.setRepeats(false);
        buildPage();
    }

    @Override protected boolean isAffected(AppEventBus.DataChanged event) {
        return event.jenis() == AppEventBus.Kind.CATEGORY;
    }

    @Override public void onPageShown() {
        consumeDataStale();
        load(page);
    }

    private void buildPage() {
        JButton addButton = new JButton("+ Tambah Kategori");
        addButton.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        addButton.getAccessibleContext().setAccessibleName("Tambah kategori baru");
        addButton.addActionListener(event -> editCategory(null));
        setHeaderAction(addButton);

        searchField.setToolTipText("Cari berdasarkan nama kategori");
        searchField.getAccessibleContext().setAccessibleName("Cari kategori berdasarkan nama");
        searchField.putClientProperty("JTextField.placeholderText", "Cari kategori");
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent event) { scheduleSearch(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent event) { scheduleSearch(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent event) { scheduleSearch(); }
        });
        statusFilter.setToolTipText("Filter status kategori");
        statusFilter.getAccessibleContext().setAccessibleName("Filter status kategori");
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
                if (column >= 0 && column < 2) {
                    String field = SORT_FIELDS[column];
                    ascending = field.equals(sortField) ? !ascending : true;
                    sortField = field;
                    sort = field + "," + (ascending ? "asc" : "desc");
                    updateSortLabels();
                    load(0);
                }
            }
        });
        TableColumnModel columns = table.getColumnModel();
        columns.getColumn(0).setPreferredWidth(UIScale.scale(380));
        columns.getColumn(1).setPreferredWidth(UIScale.scale(130));
        columns.getColumn(2).setPreferredWidth(UIScale.scale(230));
        columns.getColumn(1).setCellRenderer(new com.bengkel.inventory.desktop.ui.component.BadgeCellRenderer());
        columns.getColumn(2).setCellRenderer(new ActionRenderer());
        columns.getColumn(2).setCellEditor(new ActionEditor());

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(null);
        tableScroll.setOpaque(false);
        tableScroll.add(scrollPane, BorderLayout.CENTER);
        states.add(new LoadingOverlay("Memuat kategori…"), "loading");
        states.add(TableStyle.surface(tableScroll), "table");
        states.add(new EmptyStatePanel("Kategori belum ditemukan",
                "Periksa pencarian dan filter, atau tambahkan kategori baru.", "Tambah Kategori", () -> editCategory(null)), "empty");
        ((CardLayout) states.getLayout()).show(states, "table");
        setContent(states);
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

    private void scheduleSearch() {
        searchTimer.restart();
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
        StatusOption selectedStatus = (StatusOption) statusFilter.getSelectedItem();
        String status = selectedStatus == null ? "ACTIVE" : selectedStatus.value();
        String nama = searchField.getText().trim();
        int requestedSize = size;
        String requestedSort = sort;
        new SwingTask<>(() -> categoryApi.findAll(nama, status, requestedPage, requestedSize, requestedSort), result -> {
            loadingDelay.cancel(loadingToken);
            if (sequence == requestSequence) showResults(result);
        }, throwable -> {
            loadingDelay.cancel(loadingToken);
            if (sequence == requestSequence) showError(throwable);
        }, () -> { }).execute();
    }

    private void showResults(PageDto<CategoryDto> result) {
        tableModel.setRows(result.content());
        if (result.content().isEmpty()) {
            StatusOption selectedStatus = (StatusOption) statusFilter.getSelectedItem();
            boolean noFilters = searchField.getText().isBlank() && selectedStatus != null && "ALL".equals(selectedStatus.value());
            EmptyStatePanel empty = new EmptyStatePanel("Kategori belum ditemukan",
                    noFilters ? "Tambahkan kategori agar barang dapat dikelompokkan."
                            : "Coba kata pencarian lain atau tampilkan semua kategori.",
                    noFilters ? "Tambah Kategori" : "Bersihkan Filter",
                    noFilters ? () -> editCategory(null) : () -> {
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
        JPanel error = new ErrorStatePanel(message, () -> load(page));
        states.add(error, "error");
        ((CardLayout) states.getLayout()).show(states, "error");
        setFooter(null);
    }

    private void updateSortLabels() {
        table.getColumnModel().getColumn(0).setHeaderValue("Nama Kategori" + arrow("namaKategori"));
        table.getColumnModel().getColumn(1).setHeaderValue("Status" + arrow("status"));
        table.getTableHeader().repaint();
    }

    private String arrow(String field) {
        return field.equals(sortField) ? (ascending ? " ▲" : " ▼") : "";
    }

    private void editCategory(CategoryDto category) {
        ScrimDialog.show(new CategoryDialog(category, saved -> {
            AppEventBus.publish(AppEventBus.Kind.CATEGORY);
            Toast.show(SwingUtilities.getWindowAncestor(this) instanceof javax.swing.JFrame frame
                    ? frame.getLayeredPane() : getRootPane().getLayeredPane(),
                    category == null ? "Kategori berhasil ditambahkan." : "Kategori berhasil diperbarui.", Toast.Type.SUCCESS);
        }));
    }

    private void changeStatus(CategoryDto category) {
        boolean activate = "INACTIVE".equals(category.status());
        String nextStatus = activate ? "ACTIVE" : "INACTIVE";
        String action = activate ? "Aktifkan" : "Nonaktifkan";
        if (!ConfirmDialog.confirm(this, action + " kategori?",
                "Kategori '" + category.namaKategori() + "' akan " + action.toLowerCase(java.util.Locale.forLanguageTag("id-ID")) + ".",
                action, !activate)) {
            return;
        }
        new SwingTask<>(() -> categoryApi.update(category.id(), category.namaKategori(), nextStatus), result -> {
            AppEventBus.publish(AppEventBus.Kind.CATEGORY);
            Toast.show(getRootPane().getLayeredPane(), activate ? "Kategori diaktifkan." : "Kategori dinonaktifkan.", Toast.Type.SUCCESS);
        }, throwable -> showError(throwable), () -> { }).execute();
    }

    private final class CategoryDialog extends JDialog {

        private final CategoryDto category;
        private final java.util.function.Consumer<CategoryDto> onSaved;
        private final JTextField name = new JTextField(25);
        private final JComboBox<StatusOption> status = new JComboBox<>(new StatusOption[]{
            new StatusOption("Aktif", "ACTIVE"), new StatusOption("Nonaktif", "INACTIVE")});
        private final JLabel error = new JLabel(" ");
        private final JButton save = new JButton("Simpan");

        private CategoryDialog(CategoryDto category, java.util.function.Consumer<CategoryDto> onSaved) {
            super(javax.swing.JOptionPane.getFrameForComponent(CategoryListPanel.this),
                    category == null ? "Tambah Kategori" : "Ubah Kategori", true);
            this.category = category;
            this.onSaved = onSaved;
            buildDialog();
        }

        private void buildDialog() {
            JPanel form = new JPanel(new GridBagLayout());
            form.setBackground(UiColors.BG_SURFACE);
            form.setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.MD, UiSpacing.LG));
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.gridy = 0;
            constraints.anchor = GridBagConstraints.LINE_START;
            constraints.insets = new Insets(0, 0, UiSpacing.XS, 0);
            form.add(new JLabel("Nama Kategori *"), constraints);
            constraints.gridy++;
            constraints.insets = new Insets(0, 0, UiSpacing.MD, 0);
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.weightx = 1;
            name.setToolTipText("Nama kategori, maksimal 100 karakter");
            name.getAccessibleContext().setAccessibleName("Nama kategori wajib diisi");
            form.add(name, constraints);
            if (category != null) {
                constraints.gridy++;
                constraints.insets = new Insets(0, 0, UiSpacing.XS, 0);
                constraints.fill = GridBagConstraints.NONE;
                form.add(new JLabel("Status"), constraints);
                constraints.gridy++;
                constraints.insets = new Insets(0, 0, UiSpacing.SM, 0);
                constraints.fill = GridBagConstraints.HORIZONTAL;
                status.setSelectedIndex("ACTIVE".equals(category.status()) ? 0 : 1);
                status.getAccessibleContext().setAccessibleName("Status kategori");
                form.add(status, constraints);
            }
            constraints.gridy++;
            constraints.insets = new Insets(0, 0, UiSpacing.SM, 0);
            error.setForeground(UiColors.DANGER);
            error.setFont(UiTypography.SMALL);
            error.getAccessibleContext().setAccessibleName("Pesan validasi kategori");
            form.add(error, constraints);
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiSpacing.SM, 0));
            actions.setOpaque(false);
            PillButton.style(save, "primary");
            JButton cancel = new JButton("Batal");
            cancel.addActionListener(event -> ScrimDialog.close(this));
            save.addActionListener(event -> submit());
            actions.add(cancel);
            actions.add(save);
            setContentPane(new JPanel(new BorderLayout()));
            getContentPane().setBackground(UiColors.BG_SURFACE);
            getContentPane().add(form, BorderLayout.CENTER);
            getContentPane().add(actions, BorderLayout.SOUTH);
            getRootPane().setDefaultButton(save);
            getRootPane().registerKeyboardAction(event -> ScrimDialog.close(this), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);
            name.setText(category == null ? "" : category.namaKategori());
            setPreferredSize(new Dimension(400, category == null ? 190 : 250));
            pack();
            setResizable(false);
            setLocationRelativeTo(CategoryListPanel.this);
            SwingUtilities.invokeLater(name::requestFocusInWindow);
        }

        private void submit() {
            String value = name.getText().trim();
            if (value.isEmpty()) {
                error.setText("Nama kategori wajib diisi.");
                name.requestFocusInWindow();
                return;
            }
            if (value.length() > 100) {
                error.setText("Nama kategori maksimal 100 karakter.");
                name.requestFocusInWindow();
                return;
            }
            if (category != null) {
                String nextStatus = ((StatusOption) status.getSelectedItem()).value();
                if (!category.status().equals(nextStatus)) {
                    boolean deactivate = "INACTIVE".equals(nextStatus);
                    if (!ConfirmDialog.confirm(this, deactivate ? "Nonaktifkan kategori?" : "Aktifkan kategori?",
                            "Kategori '" + value + "' akan " + (deactivate ? "dinonaktifkan" : "diaktifkan") + ".",
                            deactivate ? "Nonaktifkan" : "Aktifkan", deactivate)) {
                        return;
                    }
                }
            }
            save.setEnabled(false);
            error.setText(" ");
            new SwingTask<>(() -> category == null ? categoryApi.create(value)
                    : categoryApi.update(category.id(), value, ((StatusOption) status.getSelectedItem()).value()), result -> {
                ScrimDialog.close(this);
                onSaved.accept(result);
            }, throwable -> {
                save.setEnabled(true);
                if (throwable instanceof ApiException exception && "DUPLICATE_DATA".equals(exception.code())) {
                    error.setText("Kategori '" + value + "' sudah ada.");
                } else if (throwable instanceof ApiException exception && !exception.errors().isEmpty()) {
                    error.setText(exception.errors().get(0).message());
                } else {
                    error.setText("Kategori gagal disimpan. Periksa koneksi lalu coba lagi.");
                }
            }, () -> { }).execute();
        }
    }

    private final class ActionRenderer extends JPanel implements TableCellRenderer {
        private final JButton edit = new JButton("Ubah");
        private final JButton status = new JButton("Nonaktifkan");

        private ActionRenderer() {
            super(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.XS), UIScale.scale(UiSpacing.XS)));
            setOpaque(true);
            PillButton.small(edit, "outline");
            PillButton.small(status, "secondary");
            add(edit);
            add(status);
        }

        @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                boolean focus, int row, int column) {
            CategoryDto item = tableModel.rowAt(source.convertRowIndexToModel(row));
            setBackground(selected ? source.getSelectionBackground() : source.getBackground());
            edit.setToolTipText("Ubah " + item.namaKategori());
            status.setText("ACTIVE".equals(item.status()) ? "Nonaktifkan" : "Aktifkan");
            status.setToolTipText(status.getText() + " kategori " + item.namaKategori());
            return this;
        }
    }

    private static final class StatusRenderer extends JLabel implements TableCellRenderer {
        private StatusRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setOpaque(true);
        }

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

    private final class ActionEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.XS), UIScale.scale(UiSpacing.XS)));
        private final JButton edit = new JButton("Ubah");
        private final JButton status = new JButton("Nonaktifkan");
        private CategoryDto item;

        private ActionEditor() {
            PillButton.small(edit, "outline");
            PillButton.small(status, "secondary");
            panel.add(edit);
            panel.add(status);
            edit.addActionListener(event -> { fireEditingStopped(); editCategory(item); });
            status.addActionListener(event -> { fireEditingStopped(); changeStatus(item); });
        }

        @Override public Component getTableCellEditorComponent(JTable source, Object value, boolean selected,
                int row, int column) {
            item = tableModel.rowAt(source.convertRowIndexToModel(row));
            status.setText("ACTIVE".equals(item.status()) ? "Nonaktifkan" : "Aktifkan");
            return panel;
        }

        @Override public Object getCellEditorValue() { return null; }
    }

    private static final class CategoryTableModel extends AbstractTableModel {
        private List<CategoryDto> rows = List.of();
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int column) { return COLUMNS[column]; }
        @Override public Object getValueAt(int row, int column) {
            CategoryDto category = rows.get(row);
            return switch (column) {
                case 0 -> category.namaKategori();
                case 1 -> category.status();
                default -> category;
            };
        }
        @Override public Class<?> getColumnClass(int column) { return column == 2 ? CategoryDto.class : String.class; }
        @Override public boolean isCellEditable(int row, int column) { return column == 2; }
        private CategoryDto rowAt(int row) { return rows.get(row); }
        private void setRows(List<CategoryDto> rows) { this.rows = List.copyOf(rows); fireTableDataChanged(); }
    }

    private record StatusOption(String label, String value) {
        @Override public String toString() { return label; }
    }
}
