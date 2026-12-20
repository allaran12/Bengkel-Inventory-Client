package com.bengkel.inventory.desktop.ui.product;

import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.ProductApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.bengkel.inventory.desktop.dto.ProductPricesRequest;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.MoneyField;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.PlainText;
import com.bengkel.inventory.desktop.ui.component.ScrimDialog;
import com.bengkel.inventory.desktop.util.MoneyFormatter;
import com.bengkel.inventory.desktop.util.SwingTask;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

final class PriceDialog extends JDialog {
    private final MoneyField manual = new MoneyField();
    private final MoneyField discount = new MoneyField();
    private final JCheckBox active = new JCheckBox("Pakai harga diskon");
    private final JButton save = new JButton("Setujui harga");
    private final JLabel error = new JLabel(" ");

    PriceDialog(Component parent, ProductApi api, ProductDto item) {
        super(SwingUtilities.getWindowAncestor(parent), "Persetujuan harga · Owner", ModalityType.APPLICATION_MODAL);
        JPanel body = new JPanel(new BorderLayout(0, UiSpacing.MD));
        body.setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.LG, UiSpacing.LG));
        body.add(PlainText.label(item.kodeBarang() + " · " + item.namaBarang()), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, UiSpacing.XS));
        form.add(new JLabel("Modal per unit " + MoneyFormatter.format(item.hargaBeli())
                + "  ·  Stok " + item.stok() + " " + item.satuan()));
        form.add(new JLabel("Harga jual manual per unit"));
        manual.setValue(item.hargaJual());
        form.add(manual);
        active.setSelected(item.hargaDiskon() != null);
        discount.setValue(item.hargaDiskon());
        discount.textField().setEnabled(active.isSelected());
        active.addActionListener(e -> discount.textField().setEnabled(active.isSelected()));
        form.add(active);
        form.add(discount);
        form.add(new JLabel("Matikan diskon dan simpan untuk kembali ke harga manual."));
        error.setForeground(UiColors.DANGER);
        form.add(error);
        body.add(form, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Batal");
        cancel.addActionListener(event -> ScrimDialog.close(this));
        buttons.add(cancel);
        PillButton.style(save, "primary");
        save.addActionListener(e -> submit(api, item));
        buttons.add(save);
        body.add(buttons, BorderLayout.SOUTH);
        setContentPane(body);
        pack();
        setLocationRelativeTo(parent);
    }

    private void submit(ProductApi api, ProductDto item) {
        try {
            BigDecimal normal = manual.getValue();
            BigDecimal promo = active.isSelected() ? discount.getValue() : null;
            if (normal.signum() <= 0 || normal.compareTo(item.hargaBeli()) < 0
                    || promo != null && (promo.signum() <= 0 || promo.compareTo(normal) >= 0)) {
                error.setText("Periksa modal, harga manual dan harga diskon.");
                return;
            }
            boolean loss = promo != null && promo.compareTo(item.hargaBeli()) < 0;
            String summary = "Manual " + MoneyFormatter.format(normal)
                    + (promo == null ? " · Tanpa diskon" : " · Diskon " + MoneyFormatter.format(promo))
                    + (loss ? ". Perhatian, harga diskon di bawah modal." : ".");
            if (!ConfirmDialog.confirm(this, "Setujui harga untuk penjualan berikutnya?", summary, "Setujui", loss)) return;
            var request = new ProductPricesRequest(normal, active.isSelected(), promo);
            save.setEnabled(false);
            new SwingTask<>(() -> api.approvePrices(item.id(), request), result -> {
                AppEventBus.publish(AppEventBus.Kind.PRODUCT);
                ScrimDialog.close(this);
            }, failure -> error.setText(failure instanceof ApiException ex ? ex.getMessage()
                    : "Gagal menyimpan harga. Periksa koneksi."), () -> save.setEnabled(true)).execute();
        } catch (NumberFormatException invalid) {
            error.setText("Isikan harga yang valid, misalnya 12.500,50.");
        }
    }
}
