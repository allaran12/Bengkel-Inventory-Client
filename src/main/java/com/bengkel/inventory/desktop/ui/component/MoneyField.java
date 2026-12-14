package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Dimension;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public class MoneyField extends RoundedPanel {

    private final JTextField amount = new JTextField(14);

    public MoneyField() {
        super(UiColors.BG_SURFACE, UiMetrics.FORM_RADIUS);
        setShadow(false);
        int padding = UIScale.scale(UiSpacing.SM);
        setLayout(new BorderLayout(padding, 0));
        setBorder(BorderFactory.createEmptyBorder(0, padding, 0, padding));
        amount.setOpaque(false);
        amount.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent event) { setOutline(UiColors.PRIMARY); }
            @Override public void focusLost(FocusEvent event) { setOutline(UiColors.BORDER); }
        });
        JLabel currency = new JLabel("Rp");
        currency.setFont(UiTypography.BODY);
        amount.setBorder(BorderFactory.createEmptyBorder());
        amount.setHorizontalAlignment(SwingConstants.RIGHT);
        amount.setFont(UiTypography.BODY);
        add(currency, BorderLayout.WEST);
        add(amount, BorderLayout.CENTER);
    }

    @Override public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(size.width, Math.max(size.height, UIScale.scale(UiSpacing.INPUT_HEIGHT)));
    }

    @Override public Dimension getMinimumSize() {
        Dimension preferred = getPreferredSize();
        return new Dimension(UIScale.scale(85), preferred.height);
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
