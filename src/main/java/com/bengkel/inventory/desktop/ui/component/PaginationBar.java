package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.FlowLayout;
import java.util.function.BiConsumer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class PaginationBar extends JPanel {

    private final JLabel summary = new JLabel();
    private final JLabel pageInfo = new JLabel();
    private final JButton previous = new JButton("‹ Sebelumnya");
    private final JButton next = new JButton("Berikutnya ›");
    private final JComboBox<Integer> pageSize = new JComboBox<>(new Integer[]{10, 20, 50, 100});
    private BiConsumer<Integer, Integer> onPageChanged = (page, size) -> { };
    private int currentPage;
    private int totalPages;
    private int size = 20;
    private long totalElements;
    private boolean updatingPageSize;

    public PaginationBar() {
        super(new FlowLayout(FlowLayout.RIGHT, UiSpacing.SM, 0));
        setOpaque(false);
        summary.setFont(UiTypography.SMALL);
        pageInfo.setFont(UiTypography.SMALL);
        PillButton.small(previous, "secondary");
        PillButton.small(next, "secondary");
        pageSize.setSelectedItem(size);
        previous.addActionListener(event -> changePage(currentPage - 1));
        next.addActionListener(event -> changePage(currentPage + 1));
        pageSize.addActionListener(event -> {
            if (updatingPageSize) {
                return;
            }
            size = (Integer) pageSize.getSelectedItem();
            changePage(0);
        });
        add(summary);
        add(previous);
        add(pageInfo);
        add(next);
        add(new JLabel("Tampilkan"));
        add(pageSize);
        add(new JLabel("per halaman"));
        updateLabels();
    }

    public void setPage(int page, int pageSize, long totalElements, int totalPages) {
        this.currentPage = Math.max(0, page);
        this.size = Math.max(1, pageSize);
        this.totalElements = Math.max(0, totalElements);
        this.totalPages = Math.max(0, totalPages);
        updatingPageSize = true;
        try {
            this.pageSize.setSelectedItem(this.size);
        } finally {
            updatingPageSize = false;
        }
        updateLabels();
    }

    public void setOnPageChanged(BiConsumer<Integer, Integer> onPageChanged) {
        this.onPageChanged = onPageChanged == null ? (page, size) -> { } : onPageChanged;
    }

    private void changePage(int page) {
        if (page >= 0 && page < totalPages) {
            onPageChanged.accept(page, size);
        }
    }

    private void updateLabels() {
        long first = totalElements == 0 ? 0 : (long) currentPage * size + 1;
        long last = Math.min((long) (currentPage + 1) * size, totalElements);
        summary.setText("Menampilkan " + first + "–" + last + " dari " + totalElements);
        pageInfo.setText("Halaman " + (totalPages == 0 ? 0 : currentPage + 1) + " dari " + totalPages);
        previous.setEnabled(currentPage > 0);
        next.setEnabled(currentPage + 1 < totalPages);
        setForeground(UiColors.TEXT_SECONDARY);
    }
}
