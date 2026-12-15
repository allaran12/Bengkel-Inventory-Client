package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.util.UIScale;
import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public final class DateRangeDialog {
    private static final Locale INDONESIAN = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd MMM uuuu", INDONESIAN);

    private DateRangeDialog() { }

    public record Range(LocalDate from, LocalDate to) { }

    public static void format(DatePickerSettings settings) {
        settings.setLocale(INDONESIAN);
        settings.setFormatForDatesCommonEra(DISPLAY);
    }

    public static Range choose(Component parent, Range current, boolean optional) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), "Pilih rentang tanggal",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        DatePicker from = picker(current.from(), optional);
        DatePicker to = picker(current.to(), optional);
        JLabel message = new JLabel(" ");
        message.setForeground(UiColors.DANGER);
        JButton apply = new JButton("Terapkan");
        JButton cancel = new JButton("Batal");
        PillButton.style(apply, "primary");
        var content = new RoundedPanel(UiColors.BG_SURFACE, UiMetrics.DIALOG_RADIUS);
        content.setShadow(false);
        int gap = UIScale.scale(UiSpacing.MD);
        content.setBorder(BorderFactory.createEmptyBorder(gap, gap, gap, gap));
        content.setLayout(new BorderLayout(0, gap));
        var dates = new JPanel(new GridLayout(1, 2, gap, 0));
        dates.setOpaque(false);
        dates.add(field("Dari tanggal", from));
        dates.add(field("Sampai tanggal", to));
        content.add(dates, BorderLayout.NORTH);
        content.add(message, BorderLayout.CENTER);
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UIScale.scale(UiSpacing.SM), 0));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(apply);
        content.add(actions, BorderLayout.SOUTH);
        Range[] result = {null};
        apply.addActionListener(event -> {
            if (ScrimDialog.isClosing(dialog)) return;
            LocalDate start = from.getDate();
            LocalDate end = to.getDate();
            if (!optional && (start == null || end == null) || start != null && end != null && end.isBefore(start)) {
                message.setText("Pilih tanggal mulai dan akhir yang valid.");
                ValidationField.reject(start == null ? from : to);
                return;
            }
            result[0] = new Range(start, end);
            ScrimDialog.close(dialog);
        });
        cancel.addActionListener(event -> ScrimDialog.close(dialog));
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(apply);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        SwingUtilities.invokeLater(from.getComponentDateTextField()::requestFocusInWindow);
        ScrimDialog.show(dialog);
        return result[0];
    }

    private static DatePicker picker(LocalDate date, boolean optional) {
        DatePickerSettings settings = new DatePickerSettings();
        format(settings);
        settings.setAllowEmptyDates(optional);
        settings.setAllowKeyboardEditing(false);
        DatePicker picker = new DatePicker(settings);
        picker.setDate(date);
        PillButton.styleCalendar(picker);
        picker.addDateChangeListener(event -> ValidationField.clear(picker));
        return picker;
    }

    private static JPanel field(String title, DatePicker picker) {
        JPanel panel = new JPanel(new BorderLayout(0, UIScale.scale(UiSpacing.XS)));
        panel.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(UiTypography.SMALL);
        label.setLabelFor(picker.getComponentDateTextField());
        panel.add(label, BorderLayout.NORTH);
        panel.add(ValidationField.wrap(picker), BorderLayout.CENTER);
        return panel;
    }
}
