package com.bengkel.inventory.desktop.ui.purchase;

import com.bengkel.inventory.desktop.api.CategoryApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.dto.CategoryDto;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.MoneyField;
import com.bengkel.inventory.desktop.ui.component.NamedItemRenderer;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.ScrimDialog;
import com.bengkel.inventory.desktop.util.MoneyFormatter;
import com.bengkel.inventory.desktop.util.SwingTask;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

final class BarcodeDialog extends JDialog {
    record Draft(ProductDto product, int quantity, BigDecimal total) { }

    private final JTextField code = new JTextField(18);
    private final JTextField name = new JTextField(18);
    private final JTextField unit = new JTextField("pcs");
    private final JComboBox<CategoryDto> category = new JComboBox<>();
    private final JTextField minimum = new JTextField("0");
    private final JTextField quantity = new JTextField("1");
    private final MoneyField buy = new MoneyField();
    private final MoneyField retail = new MoneyField();
    private final JLabel preview = new JLabel("Masukkan jumlah dan total grosir.");
    private final JLabel error = new JLabel(" ");
    private Draft result;

    static Draft open(Component parent, CategoryApi categories, ProductDto original) {
        BarcodeDialog dialog = new BarcodeDialog(parent, categories, original);
        ScrimDialog.show(dialog);
        return dialog.result;
    }

    private BarcodeDialog(Component parent, CategoryApi categories, ProductDto original) {
        super(SwingUtilities.getWindowAncestor(parent), "Barcode baru · Pembelian", ModalityType.APPLICATION_MODAL);
        JPanel content = new JPanel(new BorderLayout(0, UiSpacing.MD));
        content.setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.LG, UiSpacing.LG));
        content.add(new JLabel("Gunakan barcode berbeda jika modal per unit berubah."), BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(5, 2, UiSpacing.MD, UiSpacing.SM));
        category.setRenderer(new NamedItemRenderer<>(CategoryDto::namaKategori, "Pilih kategori"));
        field(fields, "Barcode / kode unik *", code);
        field(fields, "Nama barang *", name);
        field(fields, "Kategori *", category);
        field(fields, "Satuan *", unit);
        field(fields, "Jumlah masuk *", quantity);
        field(fields, "Stok minimum *", minimum);
        field(fields, "Harga grosir total *", buy);
        field(fields, "Harga jual manual per unit *", retail);
        field(fields, "Modal per unit", preview);
        preview.setForeground(UiColors.INFO);
        var change = new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refreshCost(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refreshCost(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refreshCost(); }
        };
        buy.textField().getDocument().addDocumentListener(change);
        quantity.getDocument().addDocumentListener(change);
        content.add(fields, BorderLayout.CENTER);
        if (original != null) {
            name.setText(original.namaBarang());
            unit.setText(original.satuan());
            minimum.setText(Integer.toString(original.stokMinimum()));
        }
        JPanel bottom = new JPanel(new BorderLayout());
        error.setForeground(UiColors.DANGER);
        bottom.add(error, BorderLayout.NORTH);
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));
        JButton cancel = new JButton("Batal");
        cancel.addActionListener(event -> ScrimDialog.close(this));
        JButton add = new JButton("Masukkan ke daftar");
        PillButton.style(add, "primary");
        add.setEnabled(false);
        add.addActionListener(event -> submit());
        actions.add(cancel);
        actions.add(add);
        bottom.add(actions, BorderLayout.SOUTH);
        content.add(bottom, BorderLayout.SOUTH);
        setContentPane(content);
        pack();
        setLocationRelativeTo(parent);
        new SwingTask<>(() -> {
            var choices = new ArrayList<CategoryDto>();
            for (int page = 0; ; page++) {
                var batch = categories.findAll("", "ACTIVE", page, 100, "namaKategori,asc");
                choices.addAll(batch.content());
                if (page + 1 >= batch.totalPages()) return choices;
            }
        }, choices -> {
            choices.forEach(category::addItem);
            category.setSelectedItem(choices.stream().filter(c -> original != null && c.id().equals(original.categoryId()))
                    .findFirst().orElse(null));
            if (choices.isEmpty()) error.setText("Buat kategori aktif terlebih dahulu.");
            add.setEnabled(!choices.isEmpty());
        }, failure -> error.setText("Kategori gagal dimuat. Buka ulang formulir."), null).execute();
    }

    private void field(JPanel grid, String title, Component input) {
        JPanel cell = new JPanel(new BorderLayout(0, UiSpacing.XS));
        JLabel label = new JLabel(title);
        label.setLabelFor(input);
        cell.add(label, BorderLayout.NORTH);
        cell.add(input);
        grid.add(cell);
    }

    private void refreshCost() {
        try {
            int count = Integer.parseInt(quantity.getText().strip());
            preview.setText(MoneyFormatter.format(unitCost(buy.getValue(), count)));
        } catch (NumberFormatException invalid) {
            preview.setText("Periksa jumlah dan total.");
        }
    }

    static BigDecimal unitCost(BigDecimal total, int count) {
        if (count < 1 || total.signum() <= 0) throw new NumberFormatException();
        return total.divide(BigDecimal.valueOf(count), 2, java.math.RoundingMode.HALF_UP);
    }

    private void submit() {
        String barcode = code.getText().strip();
        String label = name.getText().strip();
        String measure = unit.getText().strip();
        CategoryDto selected = (CategoryDto) category.getSelectedItem();
        if (barcode.isEmpty() || label.isEmpty() || measure.isEmpty() || selected == null) {
            error.setText("Lengkapi barcode, nama, kategori dan satuan.");
            return;
        }
        if (barcode.length() > 30 || label.length() > 100 || measure.length() > 20) {
            error.setText("Maksimal 30 karakter barcode, 100 nama dan 20 satuan.");
            return;
        }
        try {
            int count = Integer.parseInt(quantity.getText().strip());
            int limit = Integer.parseInt(minimum.getText().strip());
            BigDecimal total = buy.getValue();
            BigDecimal cost = unitCost(total, count);
            BigDecimal sell = retail.getValue();
            if (count <= 0 || limit < 0 || cost.signum() <= 0 || sell.compareTo(cost) < 0) {
                error.setText("Jumlah dan modal harus positif. Eceran minimal sebesar modal.");
                return;
            }
            ProductDto draft = new ProductDto(null, barcode, label, selected.id(), selected.namaKategori(),
                    measure, cost, sell, 0, limit, true, "ACTIVE", null, null, false);
            String review = barcode + " · " + MoneyFormatter.format(total) + " untuk " + count + " " + measure
                    + ". Modal per unit " + MoneyFormatter.format(cost) + ". Harga jual " + MoneyFormatter.format(sell);
            if (!ConfirmDialog.confirm(this, "Periksa harga dan jumlah", review, "Masukkan", false)) return;
            result = new Draft(draft, count, total);
            ScrimDialog.close(this);
        } catch (NumberFormatException invalid) {
            error.setText("Periksa jumlah dan harga. Contoh harga yang benar 12.500,50.");
        }
    }
}
