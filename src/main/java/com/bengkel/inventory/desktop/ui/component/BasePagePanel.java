package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.LayoutManager;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class BasePagePanel extends JPanel {

    private final JPanel filterArea = new JPanel(new FlowLayout(FlowLayout.LEFT, UiSpacing.SM, 0));
    private final JPanel contentArea = new JPanel(new BorderLayout());
    private final JPanel footerArea = new JPanel(new BorderLayout());
    private final JPanel header;

    public BasePagePanel(String title, String subtitle) {
        super(new BorderLayout(0, UiSpacing.LG));
        setBackground(UiColors.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.LG, UiSpacing.LG));

        header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel pageTitle = new JLabel(title);
        pageTitle.setFont(UiTypography.PAGE_TITLE);
        pageTitle.setForeground(UiColors.TEXT_PRIMARY);
        JLabel pageSubtitle = new JLabel(subtitle);
        pageSubtitle.setFont(UiTypography.SMALL);
        pageSubtitle.setForeground(UiColors.TEXT_SECONDARY);
        JPanel headings = new JPanel(new java.awt.GridLayout(0, 1, 0, UiSpacing.XS));
        headings.setOpaque(false);
        headings.add(pageTitle);
        headings.add(pageSubtitle);
        header.add(headings, BorderLayout.CENTER);

        filterArea.setOpaque(false);
        contentArea.setOpaque(false);
        footerArea.setOpaque(false);
        JPanel body = new JPanel(new BorderLayout(0, UiSpacing.MD));
        body.setOpaque(false);
        body.add(filterArea, BorderLayout.NORTH);
        body.add(contentArea, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(footerArea, BorderLayout.SOUTH);
    }

    public void setFilter(Component component) {
        filterArea.add(component);
    }

    public void setHeaderAction(Component component) {
        header.add(component, BorderLayout.EAST);
        header.revalidate();
        header.repaint();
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
}
