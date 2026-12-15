package com.bengkel.inventory.desktop.ui.report;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.ReportApi;
import com.bengkel.inventory.desktop.api.SaleApi;
import com.bengkel.inventory.desktop.api.ReportApi.Kind;
import com.bengkel.inventory.desktop.api.ProductApi;
import com.bengkel.inventory.desktop.api.CategoryApi;
import com.bengkel.inventory.desktop.api.SupplierApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.ui.component.MotionTable;
import com.bengkel.inventory.desktop.ui.component.ValidationField;
import com.bengkel.inventory.desktop.ui.component.PlainText;
import com.bengkel.inventory.desktop.ui.component.WrappingFlowLayout;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.bengkel.inventory.desktop.dto.CategoryDto;
import com.bengkel.inventory.desktop.dto.SupplierDto;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.util.MoneyFormatter;
import com.bengkel.inventory.desktop.util.DateFormatter;
import com.bengkel.inventory.desktop.ui.component.BadgeCellRenderer;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import com.bengkel.inventory.desktop.util.SwingTask;
import com.fasterxml.jackson.databind.JsonNode;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingConstants;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

public class ReportPanel extends BasePagePanel {
    private final ReportApi api;
    private final ProductApi productApi;
    private final CategoryApi categoryApi;
    private final SupplierApi supplierApi;
    private final SaleApi saleApi;
    private final JTabbedPane tabs = new JTabbedPane();
    private final List<ReportTab> pages = new ArrayList<>();
    private static final int PROFIT_PAGE_SIZE = 100;

    private record ProfitFilter(String start, String end, Long product, Long category, Long supplier) { }

    private BigDecimal[] loadProfitTotals(ProfitFilter filter) {
        BigDecimal[] totals = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
        int page = 0;
        PageDto<JsonNode> result;
        do {
            result = api.find(Kind.PROFIT, filter.start(), filter.end(), filter.product(), filter.category(),
                    filter.supplier(), page++, PROFIT_PAGE_SIZE, null, "tanggal,desc");
            for (JsonNode row : result.content()) {
                totals[0] = totals[0].add(row.path("total").decimalValue());
                totals[1] = totals[1].add(row.path("totalModal").decimalValue());
                totals[2] = totals[2].add(row.path("totalKeuntungan").decimalValue());
            }
        } while (page < result.totalPages() && !Thread.currentThread().isInterrupted());
        return totals;
    }

    public ReportPanel(ReportApi api, ProductApi productApi, CategoryApi categoryApi, SupplierApi supplierApi,
                       SaleApi saleApi) {
        super("", "");
        this.api = api;
        this.productApi = productApi;
        this.categoryApi = categoryApi;
        this.supplierApi = supplierApi;
        this.saleApi = saleApi;
        for (Kind kind : Kind.values()) {
            ReportTab tab = new ReportTab(kind);
            pages.add(tab); tabs.addTab(tab.title, tab);
        }
        setContent(tabs);
        tabs.addChangeListener(e -> pages.get(tabs.getSelectedIndex()).load());
        loadFilterOptions();
    }

    private void loadFilterOptions() {
        new SwingTask<>(()->new FilterOptions(productApi.findAll(null,null,null,null,"ACTIVE",0,100,"namaBarang,asc").content(),
                        categoryApi.findAll(null,"ACTIVE",0,100,"namaKategori,asc").content(),
                        supplierApi.findAll(null,"ACTIVE",0,100,"namaSupplier,asc").content()),
                options->pages.forEach(page->page.setOptions(options)),
                error->JOptionPane.showMessageDialog(this,"Filter laporan gagal dimuat: "+error.getMessage(),"Laporan",JOptionPane.ERROR_MESSAGE),()->{}).execute();
    }

    private record FilterOption(Long id,String label) { @Override public String toString(){return label;} }
    private record FilterOptions(List<ProductDto> products,List<CategoryDto> categories,List<SupplierDto> suppliers) { }

    @Override protected boolean isAffected(AppEventBus.DataChanged event) {
        return switch (event.jenis()) {
            case PRODUCT, STOCK, CATEGORY, SUPPLIER, PURCHASE, SALE -> true;
        };
    }

    @Override public boolean onDataChanged(AppEventBus.DataChanged event) {
        if (event.jenis() == AppEventBus.Kind.SALE) {
            for (ReportTab tab : pages) {
                if (tab.kind != Kind.PROFIT) continue;
                if (tab.countsTask != null) tab.countsTask.cancel(true);
                tab.itemCounts.clear();
            }
        }
        return super.onDataChanged(event);
    }

    @Override protected void refreshData() {
        ReportTab selected = pages.get(tabs.getSelectedIndex());
        selected.loadedProfitFilter = null;
        selected.load();
    }

    private final class ReportTab extends JPanel {
        private final Kind kind;
        private final String title;
        private final JTextField start = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 10);
        private final JTextField end = new JTextField(LocalDate.now().toString(), 10);
        private final JComboBox<String> stockStatus = new JComboBox<>(new String[]{"Semua", "Aman", "Stok Rendah", "Habis"});
        private final JComboBox<FilterOption> product = new JComboBox<>();
        private final JComboBox<FilterOption> category = new JComboBox<>();
        private final JComboBox<FilterOption> supplier = new JComboBox<>();
        private final JLabel pageInfo = new JLabel("Belum dimuat");
        private final JButton previous = new JButton("Sebelumnya");
        private final JButton next = new JButton("Berikutnya");
        private final ReportTableModel model;
        private final JTable reportTable;
        private final JButton show = new JButton("Tampilkan");
        private final JButton export = new JButton("Ekspor CSV");
        private final JLabel[] profitValues = new JLabel[3];
        private ProfitFilter loadedProfitFilter;
        private SwingTask<BigDecimal[]> profitTask;
        private SwingTask<Map<Long, Integer>> countsTask;
        private final LinkedHashMap<Long, Integer> itemCounts = new LinkedHashMap<>();
        private int requestSequence;
        private int page;
        private int pagesTotal;
        private String sort;

        ReportTab(Kind kind) {
            super(new BorderLayout(UiSpacing.MD, UiSpacing.MD)); this.kind = kind;
            model = new ReportTableModel(kind == Kind.PROFIT);
            reportTable = new MotionTable(model);
            addHierarchyListener(event -> {
                if ((event.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0
                        && !isShowing() && countsTask != null) countsTask.cancel(true);
            });
            title = switch (kind) {
                case STOCK -> "Stok"; case PURCHASES -> "Pembelian"; case SALES -> "Penjualan";
                case PROFIT -> "Keuntungan"; case PRICE_HISTORIES -> "Perubahan Harga";
            };
            sort=kind==Kind.STOCK?"namaBarang,asc":"tanggal,desc";
            setOpaque(false);
            JPanel filters = new JPanel(new WrappingFlowLayout()); filters.setOpaque(false);
            filters.add(new JLabel("Periode")); filters.add(ValidationField.wrap(start)); filters.add(new JLabel("s.d.")); filters.add(ValidationField.wrap(end));
            filters.add(product); filters.add(category); filters.add(supplier);
            if (kind == Kind.STOCK) { stockStatus.setSelectedIndex(0); filters.add(stockStatus); }
            PillButton.style(show, "secondary");
            PillButton.small(previous, "secondary");
            PillButton.small(next, "secondary");
            show.addActionListener(e -> { page=0; loadedProfitFilter = null; load(); });
            PillButton.style(export, "primary");
            export.setIcon(PillButton.outlineIcon("download.svg", UiColors.ON_PRIMARY));
            export.addActionListener(e -> export());
            JPanel actions = new JPanel(new WrappingFlowLayout(FlowLayout.RIGHT,
                    com.formdev.flatlaf.util.UIScale.scale(UiSpacing.SM),
                    com.formdev.flatlaf.util.UIScale.scale(UiSpacing.XS)));
            actions.setOpaque(false);
            actions.add(show);
            actions.add(export);
            JPanel toolbar = new JPanel(new BorderLayout());
            toolbar.setOpaque(false);
            toolbar.add(filters, BorderLayout.CENTER);
            toolbar.add(actions, BorderLayout.EAST);
            JTable table = reportTable; TableStyle.apply(table); table.setFillsViewportHeight(true); table.getTableHeader().setReorderingAllowed(false);
            DefaultTableCellRenderer moneyRenderer = new TableStyle.CellRenderer() {
                @Override protected void setValue(Object value) {
                    setText(value instanceof BigDecimal amount ? MoneyFormatter.format(amount) : "—");
                }
            };
            table.setDefaultRenderer(BigDecimal.class, moneyRenderer);
            model.addTableModelListener(event -> javax.swing.SwingUtilities.invokeLater(() -> {
                for (int column = 0; column < model.getColumnCount(); column++) {
                    int viewColumn = table.convertColumnIndexToView(column);
                    if (viewColumn < 0) continue;
                    var view = table.getColumnModel().getColumn(viewColumn);
                    String key = model.getKeyAt(column);
                    if ("profitItemCount".equals(key)) {
                        view.setCellRenderer(new BadgeCellRenderer());
                        TableStyle.align(table, viewColumn, SwingConstants.CENTER);
                    } else if ("stockStatus".equals(key) || "status".equals(key)) {
                        view.setCellRenderer(new BadgeCellRenderer());
                        TableStyle.align(table, viewColumn, javax.swing.SwingConstants.CENTER);
                        view.setMinWidth(com.formdev.flatlaf.util.UIScale.scale(106));
                    } else if (List.of("stok", "stokMinimum", "jumlahBarang").contains(key)) {
                        TableStyle.align(table, viewColumn, javax.swing.SwingConstants.RIGHT);
                        view.setMinWidth(com.formdev.flatlaf.util.UIScale.scale(105));
                    } else if ("kodeBarang".equals(key) || "nomorTransaksi".equals(key) || "totalKeuntungan".equals(key)) {
                        view.setCellRenderer(new TableStyle.CellRenderer() {
                            @Override public java.awt.Component getTableCellRendererComponent(JTable source, Object value,
                                    boolean selected, boolean focused, int row, int column) {
                                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                                if (value instanceof BigDecimal money) {
                                    setText(MoneyFormatter.format(money));
                                    setForeground(UiColors.SUCCESS);
                                    setFont(UiTypography.BUTTON_SMALL);
                                } else {
                                    setFont(UiTypography.CODE);
                                }
                                setToolTipText(TableStyle.tooltip(source, this, column));
                                return this;
                            }
                        });
                    }
                }
            }));
            table.getTableHeader().addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                    int column = table.columnAtPoint(event.getPoint());
                    if (column < 0 || !show.isEnabled()) return;
                    String key = model.getKeyAt(table.convertColumnIndexToModel(column));
                    if ("profitItemCount".equals(key)) return;
                    String direction = sort.equals(key + ",asc") ? "desc" : "asc";
                    sort = key + "," + direction;
                    page = 0;
                    load();
                }
            });
            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiSpacing.SM, 0)); footer.setOpaque(false);
            previous.addActionListener(e -> { if(page>0){page--;load();} });
            next.addActionListener(e -> { if(page+1<pagesTotal){page++;load();} });
            footer.add(pageInfo); footer.add(previous); footer.add(next);
            JPanel heading = new JPanel(new BorderLayout(0, com.formdev.flatlaf.util.UIScale.scale(UiSpacing.MD)));
            heading.setOpaque(false);
            heading.add(toolbar, BorderLayout.NORTH);
            if (kind == Kind.PROFIT) heading.add(profitCards(), BorderLayout.CENTER);
            add(heading, BorderLayout.NORTH);
            add(TableStyle.surface(new JScrollPane(table)), BorderLayout.CENTER);
            add(footer, BorderLayout.SOUTH);
        }
        private JPanel profitCards() {
            int gap = com.formdev.flatlaf.util.UIScale.scale(UiSpacing.MD);
            JPanel cards = new JPanel(new java.awt.GridLayout(1, 3, gap, 0));
            cards.setOpaque(false);
            String[] captions = {"Total Penjualan Periode", "Total Modal Barang", "Estimasi Keuntungan Bersih"};
            java.awt.Color[] colors = {UiColors.PRIMARY, UiColors.TEXT_PRIMARY, UiColors.SUCCESS};
            for (int index = 0; index < captions.length; index++) {
                var card = new com.bengkel.inventory.desktop.ui.component.RoundedPanel();
                card.setShadow(false);
                card.setBorder(javax.swing.BorderFactory.createEmptyBorder(gap, gap, gap, gap));
                card.setLayout(new BorderLayout(0, com.formdev.flatlaf.util.UIScale.scale(UiSpacing.XS)));
                JLabel value = new JLabel("—");
                value.setFont(UiTypography.STAT);
                value.setForeground(colors[index]);
                profitValues[index] = value;
                card.add(new JLabel(captions[index]), BorderLayout.NORTH);
                card.add(value, BorderLayout.CENTER);
                cards.add(card);
            }
            return cards;
        }

        private void refreshProfit(ProfitFilter filter) {
            if (filter.equals(loadedProfitFilter)) return;
            loadedProfitFilter = filter;
            if (profitTask != null) profitTask.cancel(true);
            for (JLabel value : profitValues) value.setText("…");
            profitTask = new SwingTask<>(() -> loadProfitTotals(filter), totals -> {
                if (!filter.equals(loadedProfitFilter)) return;
                for (int index = 0; index < totals.length; index++) profitValues[index].setText(MoneyFormatter.format(totals[index]));
            }, error -> {
                if (!filter.equals(loadedProfitFilter)) return;
                loadedProfitFilter = null;
                for (JLabel value : profitValues) value.setText("—");
            }, () -> { });
            profitTask.execute();
        }

        void load() {
            if (!validDates()) return;
            boolean isStock=kind==Kind.STOCK;
            String stockFilter=isStock&&stockStatus.getSelectedIndex()>0?new String[]{"","SAFE","LOW","OUT"}[stockStatus.getSelectedIndex()]:null;
            String from=start.getText().trim(),to=end.getText().trim(); Long productId=selected(product),categoryId=selected(category),supplierId=selected(supplier);
            if (kind == Kind.PROFIT) refreshProfit(new ProfitFilter(from, to, productId, categoryId, supplierId));
            int requestedPage=page;
            int sequence = ++requestSequence;
            if (countsTask != null) countsTask.cancel(true);
            show.setEnabled(false);
            String requestedSort=sort;
            new SwingTask<>(()->api.find(kind,from,to,productId,categoryId,supplierId,requestedPage,20,stockFilter,requestedSort),
                    result -> {
                        if (sequence == requestSequence) loaded(result);
                    }, error -> {
                        if (sequence == requestSequence) JOptionPane.showMessageDialog(this, PlainText.label(error.getMessage()),
                                "Laporan gagal dimuat", JOptionPane.ERROR_MESSAGE);
                    }, () -> {
                        if (sequence == requestSequence) show.setEnabled(true);
                    }).execute();
        }
        void loaded(PageDto<JsonNode> result) {
            model.itemCounts = Map.copyOf(itemCounts);
            model.setRows(result.content());
            if (kind == Kind.PROFIT && isShowing()) loadItemCounts(result.content(), requestSequence);
            page=result.page(); pagesTotal=result.totalPages();
            pageInfo.setText("Halaman "+(pagesTotal==0?0:page+1)+" dari "+pagesTotal+" · "+result.totalElements()+" baris");
            previous.setEnabled(page>0); next.setEnabled(page+1<pagesTotal);
        }
        private void loadItemCounts(List<JsonNode> rows, int sequence) {
            List<Long> ids = rows.stream().map(row -> row.path("id").asLong()).filter(id -> id > 0)
                    .distinct().filter(id -> !itemCounts.containsKey(id)).toList();
            if (ids.isEmpty()) return;
            countsTask = new SwingTask<>(() -> {
                Map<Long, Integer> counts = new LinkedHashMap<>();
                for (long id : ids) {
                    if (Thread.currentThread().isInterrupted()) break;
                    try {
                        var detail = saleApi.findById(id);
                        if (detail.details() != null) counts.put(id, detail.details().size());
                    } catch (ApiException error) {
                        if (error.status() != 404) break;
                    }
                }
                return counts;
            }, counts -> {
                if (sequence != requestSequence || !isShowing()) return;
                itemCounts.putAll(counts);
                while (itemCounts.size() > 300) itemCounts.pollFirstEntry();
                model.setItemCounts(itemCounts);
            }, error -> System.getLogger(getClass().getName()).log(System.Logger.Level.DEBUG,
                    "Jumlah barang laporan belum dapat dimuat"), () -> { });
            countsTask.execute();
        }

        void setOptions(FilterOptions options) {
            product.setModel(model(null,"Semua barang",options.products().stream().map(p->new FilterOption(p.id(),p.kodeBarang()+" — "+p.namaBarang())).toList()));
            category.setModel(model(null,"Semua kategori",options.categories().stream().map(c->new FilterOption(c.id(),c.namaKategori())).toList()));
            supplier.setModel(model(null,"Semua supplier",options.suppliers().stream().map(s->new FilterOption(s.id(),s.namaSupplier())).toList()));
        }
        DefaultComboBoxModel<FilterOption> model(Long id,String label,List<FilterOption> values) {
            DefaultComboBoxModel<FilterOption> model=new DefaultComboBoxModel<>(); model.addElement(new FilterOption(id,label)); values.forEach(model::addElement);
            product.setRenderer(new FilterRenderer()); category.setRenderer(new FilterRenderer()); supplier.setRenderer(new FilterRenderer()); return model;
        }
        Long selected(JComboBox<FilterOption> combo) { FilterOption option=(FilterOption)combo.getSelectedItem(); return option==null?null:option.id(); }
        boolean validDates() {
            try { LocalDate a=LocalDate.parse(start.getText().trim()); LocalDate b=LocalDate.parse(end.getText().trim());
                if (b.isBefore(a)) throw new IllegalArgumentException();
                ValidationField.clear(start); ValidationField.clear(end);
                return true;
            } catch(RuntimeException ex) { ValidationField.reject(end); JOptionPane.showMessageDialog(this,"Periode harus memakai format YYYY-MM-DD dan tanggal akhir tidak lebih awal.","Periode tidak valid",JOptionPane.WARNING_MESSAGE); return false; }
        }
        void export() {
            if(!validDates())return;
            String stockFilter=kind==Kind.STOCK&&stockStatus.getSelectedIndex()>0?new String[]{"","SAFE","LOW","OUT"}[stockStatus.getSelectedIndex()]:null;
            String from=start.getText().trim(),to=end.getText().trim(); Long productId=selected(product),categoryId=selected(category),supplierId=selected(supplier);
            JFileChooser chooser=new JFileChooser(); chooser.setSelectedFile(Path.of("laporan-"+kind.name().toLowerCase()+"-"+LocalDate.now()+".csv").toFile());
            chooser.setFileFilter(new FileNameExtensionFilter("CSV (*.csv)","csv"));
            if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
            Path file=chooser.getSelectedFile().toPath(); if(!file.getFileName().toString().toLowerCase().endsWith(".csv"))file=file.resolveSibling(file.getFileName()+".csv");
            Path target=file;
            PillButton.saving(export, "Mengekspor…");
            new SwingTask<>(()->{String csv=api.exportCsv(kind,from,to,productId,categoryId,supplierId,stockFilter);Files.writeString(target,csv,StandardCharsets.UTF_8);return target;},
                    saved -> {
                        PillButton.complete(export, "CSV Diekspor", true);
                        com.bengkel.inventory.desktop.ui.component.Toast.show(getRootPane().getLayeredPane(),
                                "File CSV tersimpan! Siap dibuka di Excel untuk rekap bulanan pemilik.",
                                com.bengkel.inventory.desktop.ui.component.Toast.Type.SUCCESS);
                        javax.swing.Timer reset = new javax.swing.Timer(2000, event -> {
                            export.setText("Ekspor CSV");
                            PillButton.style(export, "primary");
                            export.setIcon(PillButton.outlineIcon("download.svg", UiColors.ON_PRIMARY));
                            export.setEnabled(true);
                        });
                        reset.setRepeats(false);
                        reset.start();
                    }, error -> {
                        PillButton.style(export, "primary");
                        export.setIcon(PillButton.outlineIcon("download.svg", UiColors.ON_PRIMARY));
                        export.setText("Ekspor CSV");
                        export.setEnabled(true);
                        JOptionPane.showMessageDialog(this, PlainText.label(error.getMessage()), "Ekspor gagal", JOptionPane.ERROR_MESSAGE);
                    }, () -> { }).execute();
        }
    }

    private static final class FilterRenderer extends DefaultListCellRenderer {
        private FilterRenderer() { PlainText.disableMarkup(this); }

        @Override public java.awt.Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus) {
            super.getListCellRendererComponent(list,value,index,selected,focus); setText(value instanceof FilterOption option?option.label():""); return this;
        }
    }

    static final class ReportTableModel extends AbstractTableModel {
        private final boolean profit;
        private List<JsonNode> rows = List.of();
        private List<String> columns = List.of();
        private Map<Long, Integer> itemCounts = Map.of();

        ReportTableModel() { this(false); }
        ReportTableModel(boolean profit) { this.profit = profit; }

        void setItemCounts(Map<Long, Integer> counts) {
            itemCounts = Map.copyOf(counts);
            if (!rows.isEmpty()) fireTableRowsUpdated(0, rows.size() - 1);
        }

        void setRows(List<JsonNode> rows) {
            this.rows = List.copyOf(rows);
            List<String> next = new ArrayList<>();
            if (profit) next.addAll(List.of("nomorTransaksi", "tanggal", "profitItemCount", "total", "totalModal", "totalKeuntungan"));
            else if (!rows.isEmpty()) rows.getFirst().fieldNames().forEachRemaining(next::add);
            if (columns.equals(next)) fireTableDataChanged();
            else {
                columns = List.copyOf(next);
                fireTableStructureChanged();
            }
        }
        @Override public int getRowCount(){return rows.size();}
        @Override public int getColumnCount(){return columns.size();}
        String getKeyAt(int column){return columns.get(column);}
        @Override public String getColumnName(int column) {
            String key = getKeyAt(column);
            return switch (key) {
                case "id" -> "ID";
                case "productId" -> "ID Barang";
                case "kodeBarang" -> "Kode Barang";
                case "nomorTransaksi" -> "No. Transaksi";
                case "namaBarang" -> "Barang";
                case "namaKategori" -> "Kategori";
                case "namaSupplier" -> "Supplier";
                case "jumlahBarang", "profitItemCount" -> "Jumlah";
                case "totalModal" -> "Modal";
                case "totalKeuntungan" -> "Keuntungan";
                case "hargaBeli" -> "Harga Beli";
                case "hargaJual" -> "Harga Jual";
                case "hargaLama" -> "Harga Lama";
                case "hargaBaru" -> "Harga Baru";
                case "stockStatus" -> "Status Stok";
                case "stokMinimum" -> "Stok Minimum";
                case "tipeHarga" -> "Jenis Harga";
                case "username" -> "Oleh";
                default -> Character.toUpperCase(key.charAt(0)) + key.substring(1);
            };
        }
        @Override public Class<?> getColumnClass(int column) {
            return switch (getKeyAt(column)) {
                case "hargaBeli", "hargaJual", "hargaLama", "hargaBaru",
                        "total", "totalModal", "totalKeuntungan" -> BigDecimal.class;
                default -> Object.class;
            };
        }

        @Override public Object getValueAt(int row, int column) {
            JsonNode data = rows.get(row);
            String key = getKeyAt(column);
            if ("profitItemCount".equals(key)) {
                Integer count = itemCounts.get(data.path("id").asLong());
                return count == null ? "—" : count + " barang";
            }
            JsonNode value = data.get(key);
            if (value == null || value.isNull()) return "—";
            if (getColumnClass(column) == BigDecimal.class && value.isNumber()) return value.decimalValue();
            String text = value.isTextual() ? value.asText() : value.toString();
            return switch (getKeyAt(column)) {
                case "tanggal" -> formatDate(text, profit);
                case "stockStatus" -> switch (text) {
                    case "SAFE" -> "Aman";
                    case "LOW" -> "Stok Rendah";
                    case "OUT" -> "Habis";
                    default -> text;
                };
                case "status" -> switch (text) {
                    case "ACTIVE" -> "Aktif";
                    case "INACTIVE" -> "Nonaktif";
                    case "COMPLETED" -> "Selesai";
                    case "CANCELLED" -> "Dibatalkan";
                    default -> text;
                };
                default -> text;
            };
        }

        private static String formatDate(String value, boolean dateOnly) {
            try {
                var dateTime = LocalDateTime.parse(value);
                return dateOnly ? DateFormatter.display(dateTime.toLocalDate()) : DateFormatter.display(dateTime);
            } catch (DateTimeParseException exception) {
                return value;
            }
        }
    }
}
