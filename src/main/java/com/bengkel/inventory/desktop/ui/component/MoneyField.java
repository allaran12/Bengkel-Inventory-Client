package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiTypography;
import java.math.BigDecimal;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public class MoneyField extends JPanel {

    private final JTextField amount = new JTextField(14);

    public MoneyField() {
        super(new BorderLayout(8, 0));
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(com.bengkel.inventory.desktop.config.UiColors.BORDER),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)));
        JLabel currency = new JLabel("Rp");
        currency.setFont(UiTypography.BODY);
        amount.setBorder(BorderFactory.createEmptyBorder());
        amount.setHorizontalAlignment(SwingConstants.RIGHT);
        amount.setFont(UiTypography.BODY);
        add(currency, BorderLayout.WEST);
        add(amount, BorderLayout.CENTER);
    }

    public BigDecimal getValue() {
        String value = amount.getText().trim().replace(" ", "");
        if (value.isEmpty()) {
            return BigDecimal.ZERO;
        }
        if (value.contains(",")) {
            value = value.replace(".", "").replace(',', '.');
        } else if (value.matches("\\d{1,3}(\\.\\d{3})+")) {
            value = value.replace(".", "");
        }
        return new BigDecimal(value);
    }

    public void setValue(BigDecimal value) {
        amount.setText(value == null ? "" : com.bengkel.inventory.desktop.util.MoneyFormatter.format(value).substring(3));
    }

    public String getText() {
        return amount.getText();
    }

    public void setText(String value) {
        amount.setText(value);
    }

    public JTextField textField() {
        return amount;
    }
}
