package com.bengkel.inventory.desktop.ui.dashboard;

import com.bengkel.inventory.desktop.api.DashboardApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.dto.DashboardSummaryDto;
import com.bengkel.inventory.desktop.dto.LowStockItemDto;
import com.bengkel.inventory.desktop.dto.RecentTransactionDto;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.ErrorStatePanel;
import com.bengkel.inventory.desktop.ui.component.LoadingOverlay;
import com.bengkel.inventory.desktop.util.MoneyFormatter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.time.LocalDate;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

public class DashboardPanel extends BasePagePanel {

    private final DashboardApi dashboardApi;
    private final LoadingOverlay loadingOverlay;
    private DashboardSummaryDto summary;

    public DashboardPanel(DashboardApi dashboardApi) {
        super("", "");
        this.dashboardApi = dashboardApi;
        this.loadingOverlay = new LoadingOverlay();
        initUI();
        loadData();
    }

    private void initUI() {
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, UiSpacing.SM, 0));
        filterPanel.setOpaque(false);
        JButton loadBtn = new JButton("Muat Ulang");
        loadBtn.addActionListener(e -> loadData());
        filterPanel.add(loadBtn);
        setFilter(filterPanel);

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);

        JPanel cardsPanel = new JPanel(new GridLayout(2, 3, UiSpacing.MD, UiSpacing.MD));
        cardsPanel.setOpaque(false);
        cardsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        cardsPanel.add(createCard("Jenis Barang", "0", UiColors.PRIMARY));
        cardsPanel.add(createCard("Stok Rendah", "0", new Color(0xE67E22)));
        cardsPanel.add(createCard("Stok Habis", "0", new Color(0xE74C3C)));
        cardsPanel.add(createCard("Pembelian", "Rp 0", UiColors.PRIMARY));
        cardsPanel.add(createCard("Penjualan", "Rp 0", UiColors.PRIMARY));
        cardsPanel.add(createCard("Keuntungan", "Rp 0", new Color(0x27AE60)));

        contentPanel.add(cardsPanel);
        contentPanel.add(Box.createVerticalStrut(UiSpacing.LG));

        JLabel tblBarangLabel = new JLabel("Barang Perlu Dibeli");
        tblBarangLabel.setFont(UiTypography.LABEL_BOLD);
        contentPanel.add(tblBarangLabel);
        contentPanel.add(Box.createVerticalStrut(UiSpacing.SM));

        JTable tblLowStock = new JTable(new LowStockTableModel(null));
        tblLowStock.setRowHeight(32);
        JScrollPane scrollLowStock = new JScrollPane(tblLowStock);
        scrollLowStock.setPreferredSize(new Dimension(0, 150));
        contentPanel.add(scrollLowStock);
        contentPanel.add(Box.createVerticalStrut(UiSpacing.LG));

        JLabel tblTransLabel = new JLabel("Transaksi Terbaru");
        tblTransLabel.setFont(UiTypography.LABEL_BOLD);
        contentPanel.add(tblTransLabel);
        contentPanel.add(Box.createVerticalStrut(UiSpacing.SM));

        JTable tblTrans = new JTable(new RecentTransactionTableModel(null));
        tblTrans.setRowHeight(32);
        JScrollPane scrollTrans = new JScrollPane(tblTrans);
        scrollTrans.setPreferredSize(new Dimension(0, 150));
        contentPanel.add(scrollTrans);

        JScrollPane scroller = new JScrollPane(contentPanel);
        scroller.getVerticalScrollBar().setUnitIncrement(16);
        setContent(scroller);
        add(loadingOverlay, BorderLayout.CENTER);
    }

    private JPanel createCard(String label, String value, Color bgColor) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(bgColor);
        card.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.MD, UiSpacing.MD, UiSpacing.MD));

        JLabel lblLabel = new JLabel(label);
        lblLabel.setFont(UiTypography.LABEL);
        lblLabel.setForeground(Color.WHITE);
        lblLabel.setAlignmentX(0);

        JLabel lblValue = new JLabel(value);
        lblValue.setFont(new Font("Arial", Font.BOLD, 24));
        lblValue.setForeground(Color.WHITE);
        lblValue.setAlignmentX(0);

        card.add(lblLabel);
        card.add(Box.createVerticalStrut(UiSpacing.SM));
        card.add(lblValue);
        return card;
    }

    private void loadData() {
        loadingOverlay.start(this);
        new SwingWorker<DashboardSummaryDto, Void>() {
            @Override
            protected DashboardSummaryDto doInBackground() throws Exception {
                return dashboardApi.getSummary(Optional.empty(), Optional.empty());
            }

            @Override
            protected void done() {
                try {
                    summary = get();
                    refreshUI();
                    loadingOverlay.stop();
                } catch (Exception e) {
                    loadingOverlay.stop();
                    setContent(new ErrorStatePanel("Gagal memuat dashboard", e.getMessage(), () -> loadData()));
                }
            }
        }.execute();
    }

    private void refreshUI() {
        if (summary == null) return;
        setContent(createContentWithData());
    }

    private JPanel createContentWithData() {
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);

        JPanel cardsPanel = new JPanel(new GridLayout(2, 3, UiSpacing.MD, UiSpacing.MD));
        cardsPanel.setOpaque(false);
        cardsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        cardsPanel.add(createCard("Jenis Barang", String.valueOf(summary.totalJenisBarang()), UiColors.PRIMARY));
        cardsPanel.add(createCard("Stok Rendah", String.valueOf(summary.jumlahStokRendah()), new Color(0xE67E22)));
        cardsPanel.add(createCard("Stok Habis", String.valueOf(summary.jumlahStokHabis()), new Color(0xE74C3C)));
        cardsPanel.add(createCard("Pembelian", MoneyFormatter.format(summary.nilaiPembelian()), UiColors.PRIMARY));
        cardsPanel.add(createCard("Penjualan", MoneyFormatter.format(summary.nilaiPenjualan()), UiColors.PRIMARY));
        cardsPanel.add(createCard("Keuntungan", MoneyFormatter.format(summary.keuntungan()), new Color(0x27AE60)));

        contentPanel.add(cardsPanel);
        contentPanel.add(Box.createVerticalStrut(UiSpacing.LG));

        JLabel tblBarangLabel = new JLabel("Barang Perlu Dibeli");
        tblBarangLabel.setFont(UiTypography.LABEL_BOLD);
        contentPanel.add(tblBarangLabel);
        contentPanel.add(Box.createVerticalStrut(UiSpacing.SM));

        JTable tblLowStock = new JTable(new LowStockTableModel(summary.barangPerluDibeli()));
        tblLowStock.setRowHeight(32);
        JScrollPane scrollLowStock = new JScrollPane(tblLowStock);
        scrollLowStock.setPreferredSize(new Dimension(0, 150));
        contentPanel.add(scrollLowStock);
        contentPanel.add(Box.createVerticalStrut(UiSpacing.LG));

        JLabel tblTransLabel = new JLabel("Transaksi Terbaru");
        tblTransLabel.setFont(UiTypography.LABEL_BOLD);
        contentPanel.add(tblTransLabel);
        contentPanel.add(Box.createVerticalStrut(UiSpacing.SM));

        JTable tblTrans = new JTable(new RecentTransactionTableModel(summary.transaksiTerbaru()));
        tblTrans.setRowHeight(32);
        JScrollPane scrollTrans = new JScrollPane(tblTrans);
        scrollTrans.setPreferredSize(new Dimension(0, 150));
        contentPanel.add(scrollTrans);

        JScrollPane scroller = new JScrollPane(contentPanel);
        scroller.getVerticalScrollBar().setUnitIncrement(16);
        return scroller;
    }

    static class LowStockTableModel extends AbstractTableModel {
        private final java.util.List<LowStockItemDto> items;
        LowStockTableModel(java.util.List<LowStockItemDto> items) {
            this.items = items != null ? items : java.util.List.of();
        }
        @Override public int getRowCount() { return items.size(); }
        @Override public int getColumnCount() { return 5; }
        @Override public String getColumnName(int col) {
            return switch(col) { case 0 -> "Kode"; case 1 -> "Nama"; case 2 -> "Stok"; case 3 -> "Min"; case 4 -> ""; default -> ""; };
        }
        @Override public Object getValueAt(int row, int col) {
            LowStockItemDto it = items.get(row);
            return switch(col) { case 0 -> it.kodeBarang(); case 1 -> it.namaBarang(); case 2 -> it.stok(); case 3 -> it.stokMinimum(); default -> ""; };
        }
    }

    static class RecentTransactionTableModel extends AbstractTableModel {
        private final java.util.List<RecentTransactionDto> items;
        RecentTransactionTableModel(java.util.List<RecentTransactionDto> items) {
            this.items = items != null ? items : java.util.List.of();
        }
        @Override public int getRowCount() { return items.size(); }
        @Override public int getColumnCount() { return 4; }
        @Override public String getColumnName(int col) {
            return switch(col) { case 0 -> "Jenis"; case 1 -> "No. Transaksi"; case 2 -> "Tanggal"; case 3 -> "Total"; default -> ""; };
        }
        @Override public Object getValueAt(int row, int col) {
            RecentTransactionDto it = items.get(row);
            return switch(col) {
                case 0 -> it.jenis();
                case 1 -> it.nomorTransaksi();
                case 2 -> it.tanggal() != null ? it.tanggal().toLocalDate() : "";
                case 3 -> MoneyFormatter.format(it.total());
                default -> "";
            };
        }
    }
}
