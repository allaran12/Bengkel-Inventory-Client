package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.event.AppEventBus;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.LayoutManager;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

public class BasePagePanel extends JPanel {

    private final JPanel filterArea = new JPanel(new FlowLayout(FlowLayout.LEFT, UiSpacing.SM, 0));
    private final JPanel contentArea = new JPanel(new BorderLayout());
    private final JPanel footerArea = new JPanel(new BorderLayout());
    private final JPanel header;
    private boolean dataStale = true;

    public BasePagePanel(String title, String subtitle) {
        super(new BorderLayout(0, UiSpacing.LG));
        setBackground(UiColors.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.LG, UiSpacing.LG));

        header = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiSpacing.SM, 0));
        header.setOpaque(false);

        filterArea.setOpaque(false);
        contentArea.setOpaque(false);
        footerArea.setOpaque(false);
        JPanel body = new JPanel(new BorderLayout(0, UiSpacing.MD));
        body.setOpaque(false);
        body.add(filterArea, BorderLayout.NORTH);
        body.add(contentArea, BorderLayout.CENTER);
        if (!title.isBlank() || !subtitle.isBlank()) {
            header.setVisible(false);
        }
        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(footerArea, BorderLayout.SOUTH);
    }

    public void setFilter(Component component) {
        filterArea.add(component);
    }

    public void setHeaderAction(Component component) {
        header.removeAll();
        if (component == null) {
            header.setVisible(false);
            header.revalidate();
            header.repaint();
            return;
        }
        header.setVisible(true);
        header.add(component, BorderLayout.EAST);
        header.revalidate();
        header.repaint();
    }

    public void setFilterAreaVisible(boolean visible) {
        filterArea.setVisible(visible);
        revalidate();
        repaint();
    }

    public void setContent(Component component) {
        contentArea.removeAll();
        contentArea.add(component, BorderLayout.CENTER);
        contentArea.revalidate();
        contentArea.repaint();
    }

    public void setFooter(Component component) {
        footerArea.removeAll();
        if (component != null) {
            footerArea.add(component, BorderLayout.CENTER);
        }
        footerArea.revalidate();
        footerArea.repaint();
    }

    public void onPageShown() {
        if (consumeDataStale()) refreshData();
    }

    public boolean onDataChanged(AppEventBus.DataChanged event) {
        if (!isAffected(event)) return false;
        dataStale = true;
        return true;
    }

    protected boolean isAffected(AppEventBus.DataChanged event) {
        return false;
    }

    protected void refreshData() {
    }

    protected boolean consumeDataStale() {
        boolean stale = dataStale;
        dataStale = false;
        return stale;
    }
}
