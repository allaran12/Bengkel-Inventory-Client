package com.bengkel.inventory.desktop.ui.dashboard;

import com.bengkel.inventory.desktop.api.DashboardApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.dto.DashboardSummaryDto;
import com.bengkel.inventory.desktop.dto.LowStockItemDto;
import com.bengkel.inventory.desktop.dto.RecentTransactionDto;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.LoadingOverlay;
import com.bengkel.inventory.desktop.util.DateFormatter;
import com.bengkel.inventory.desktop.util.MessageDialog;
import com.bengkel.inventory.desktop.util.MoneyFormatter;
import com.bengkel.inventory.desktop.util.SwingTask;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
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

public class DashboardPanel extends BasePagePanel {
    private final DashboardApi dashboardApi;
    private final LoadingOverlay loadingOverlay;
    private DashboardSummaryDto summary;
    private LocalDate startDate = LocalDate.now().withDayOfMonth(1);
    private LocalDate endDate = LocalDate.now();

    public DashboardPanel(DashboardApi dashboardApi) {
        super(Ringkasan Dashboard, ");
 this.dashboardApi = dashboardApi;
 this.loadingOverlay = new LoadingOverlay();
 initUI();
 loadData();
 }

 private void initUI() {
 JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, UiSpacing.SM, 0));
 filterPanel.setOpaque(false);
 JButton loadBtn = new JButton(Muat Ulang);
 loadBtn.addActionListener(e -> loadData());
 filterPanel.add(loadBtn);
 setFilter(filterPanel);

 JPanel contentPanel = new JPanel();
 contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
 contentPanel.setOpaque(false);
 contentPanel.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.MD, UiSpacing.MD, UiSpacing.MD));

 JPanel cardsPanel = new JPanel(new GridLayout(2, 3, UiSpacing.MD, UiSpacing.MD));
 cardsPanel.setOpaque(false);
 cardsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));
 cardsPanel.add(createCard(Jenis Barang, 0, UiColors.PRIMARY));
 cardsPanel.add(createCard(Stok Rendah, 0, new Color(0xE67E22)));
 cardsPanel.add(createCard(Stok Habis, 0, new Color(0xE74C3C)));
 cardsPanel.add(createCard(Pembelian, Rp 0, UiColors.PRIMARY));
 cardsPanel.add(createCard(Penjualan, Rp 0, UiColors.PRIMARY));
 cardsPanel.add(createCard(Keuntungan, Rp 0, new Color(0x27AE60)));

 contentPanel.add(cardsPanel);
 contentPanel.add(Box.createVerticalStrut(UiSpacing.LG));

 JLabel tblLowLabel = new JLabel(Barang yang Perlu Dibeli);
 tblLowLabel.setFont(UiTypography.LABEL_BOLD);
 contentPanel.add(tblLowLabel);
 contentPanel.add(Box.createVerticalStrut(UiSpacing.SM));
 JTable tblLow = new JTable(new LowStockTableModel(summary != null ? summary.barangPerluDibeli() : null));
 tblLow.setRowHeight(32);
 JScrollPane scrollLow = new JScrollPane(tblLow);
 scrollLow.setPreferredSize(new Dimension(0, 180));
 contentPanel.add(scrollLow);
 contentPanel.add(Box.createVerticalStrut(UiSpacing.LG));

 JLabel tblTransLabel = new JLabel(Transaksi Terbaru);
 tblTransLabel.setFont(UiTypography.LABEL_BOLD);
 contentPanel.add(tblTransLabel);
 contentPanel.add(Box.createVerticalStrut(UiSpacing.SM));
 JTable tblTrans = new JTable(new RecentTransactionTableModel(summary != null ? summary.transaksiTerbaru() : null));
 tblTrans.setRowHeight(32);
 JScrollPane scrollTrans = new JScrollPane(tblTrans);
 scrollTrans.setPreferredSize(new Dimension(0, 180));
 contentPanel.add(scrollTrans);

 JScrollPane scroller = new JScrollPane(contentPanel);
 scroller.getVerticalScrollBar().setUnitIncrement(16);
 setContent(scroller);
 setOverlay(loadingOverlay);
 }

 private JPanel createCard(String title, String value, Color color) {
 JPanel card = new JPanel(new BorderLayout(UiSpacing.SM, UiSpacing.SM));
 card.setBackground(UiColors.BG_SURFACE);
 card.setBorder(BorderFactory.createCompoundBorder(
 BorderFactory.createLineBorder(UiColors.BORDER, 1),
 BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM)
 ));
 JLabel titleLabel = new JLabel(title);
 titleLabel.setFont(UiTypography.SMALL);
 titleLabel.setForeground(UiColors.TEXT_SECONDARY);
 JLabel valueLabel = new JLabel(value);
 valueLabel.setFont(UiTypography.LABEL_BOLD.deriveFont(18f));
 valueLabel.setForeground(color);
 card.add(titleLabel, BorderLayout.NORTH);
 card.add(valueLabel, BorderLayout.CENTER);
 return card;
 }

 private void loadData() {
 loadingOverlay.show();
 new SwingTask<>(
 () -> dashboardApi.getSummary(Optional.of(startDate), Optional.of(endDate)),
 result -> { summary = result; updateUI(); loadingOverlay.hide(); },
 error -> { MessageDialog.error(this, error.getMessage()); loadingOverlay.hide(); },
 () -> loadingOverlay.hide()
 ).execute();
 }

 private void updateUI() {
 if (summary == null) return;
 revalidate();
 repaint();
 }

 static class LowStockTableModel extends AbstractTableModel {
 private final java.util.List<LowStockItemDto> items;
 LowStockTableModel(java.util.List<LowStockItemDto> items) {
 this.items = items != null ? items : java.util.List.of();
 }
 @Override public int getRowCount() { return items.size(); }
 @Override public int getColumnCount() { return 5; }
 @Override public String getColumnName(int col) {
 return switch(col) { case 0 -> Kode; case 1 -> Nama; case 2 -> Stok; case 3 -> Min; default -> ; };
 }
 @Override public Object getValueAt(int row, int col) {
 LowStockItemDto it = items.get(row);
 return switch(col) { case 0 -> it.kodeBarang(); case 1 -> it.namaBarang(); case 2 -> it.stok(); case 3 -> it.stokMinimum(); default -> ; };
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
 return switch(col) { case 0 -> Jenis; case 1 -> No. Transaksi; case 2 -> Tanggal; case 3 -> Total; default -> ; };
 }
 @Override public Object getValueAt(int row, int col) {
 RecentTransactionDto it = items.get(row);
 return switch(col) { case 0 -> it.jenis(); case 1 -> it.nomorTransaksi(); case 2 -> it.tanggal() != null ? DateFormatter.format(it.tanggal().toLocalDate()) : ; case 3 -> MoneyFormatter.format(it.total()); default -> ; };
 }
 }
}
