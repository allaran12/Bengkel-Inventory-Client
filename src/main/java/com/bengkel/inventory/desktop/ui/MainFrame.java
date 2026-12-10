package com.bengkel.inventory.desktop.ui;

import com.bengkel.inventory.desktop.api.ApiClient;
import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.AuthApi;
import com.bengkel.inventory.desktop.api.CategoryApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.session.UserSession;
import com.bengkel.inventory.desktop.ui.category.CategoryListPanel;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.Toast;
import com.bengkel.inventory.desktop.util.DateFormatter;
import com.bengkel.inventory.desktop.util.MessageDialog;
import com.bengkel.inventory.desktop.util.SwingTask;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

public class MainFrame extends JFrame {

    private static final String ICONS = "/com/bengkel/inventory/desktop/icons/";
    private static final int DRAWER_WIDTH = 320;
    private static final List<MenuItem> MENU = List.of(
            new MenuItem("RINGKASAN", null, null), new MenuItem("Dashboard", "Dashboard", "dashboard.svg"),
            new MenuItem("TRANSAKSI", null, null), new MenuItem("Penjualan", "Penjualan", "sale.svg"),
            new MenuItem("Pembelian", "Pembelian", "purchase.svg"),
            new MenuItem("STOK", null, null), new MenuItem("Mutasi Stok", "Mutasi Stok", "stock.svg"),
            new MenuItem("Penyesuaian Stok", "Penyesuaian Stok", "adjustment.svg"),
            new MenuItem("DATA MASTER", null, null), new MenuItem("Data Barang", "Data Barang", "products.svg"),
            new MenuItem("Kategori", "Kategori", "category.svg"), new MenuItem("Supplier", "Supplier", "supplier.svg"),
            new MenuItem("LAPORAN", null, null), new MenuItem("Laporan", "Laporan", "report.svg"));

    private final AuthApi authApi;
    private final ApiClient apiClient;
    private final UserSession session;
    private final AuthApi.LoginData login;
    private final Consumer<Void> onLogout;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageSubtitle = new JLabel();
    private final JLabel connectivity = new JLabel("Terhubung");
    private final ButtonGroup navigation = new ButtonGroup();
    private final JPanel shell = new JPanel(new BorderLayout());
    private final JLayeredPane overlay = new JLayeredPane();
    private final JPanel dimmer = new JPanel() {
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setComposite(AlphaComposite.SrcOver.derive(0.34f));
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    };
    private final JPanel profileDrawer = new JPanel(new BorderLayout());
    private boolean drawerOpen;

    public MainFrame(AuthApi authApi, ApiClient apiClient, UserSession session, AuthApi.LoginData login, Consumer<Void> onLogout) {
        super("Inventaris Bengkel");
        this.authApi = authApi;
        this.apiClient = apiClient;
        this.session = session;
        this.login = login;
        this.onLogout = onLogout;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1280, 720));
        setContentPane(buildLayout());
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                logout();
            }
        });
        showPage("Dashboard");
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setLocationRelativeTo(null);
    }

    private JComponent buildLayout() {
        shell.setBackground(UiColors.BG_APP);
        shell.add(buildSidebar(), BorderLayout.WEST);
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(UiColors.BG_APP);
        main.add(buildTopbar(), BorderLayout.NORTH);
        cards.setBackground(UiColors.BG_APP);
        for (MenuItem item : MENU) {
            if (item.page() != null) {
                cards.add("Kategori".equals(item.page())
                        ? new CategoryListPanel(new CategoryApi(apiClient)) : createPlaceholder(item.page()), item.page());
            }
        }
        cards.add(createPlaceholder("Pengaturan"), "Pengaturan");
        main.add(cards, BorderLayout.CENTER);
        shell.add(main, BorderLayout.CENTER);

        dimmer.setOpaque(false);
        dimmer.setVisible(false);
        dimmer.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) { closeProfileDrawer(); }
        });
        profileDrawer.setBackground(UiColors.BG_SURFACE);
        profileDrawer.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, UiColors.BORDER));
        profileDrawer.setVisible(false);
        buildProfileDrawer();

        overlay.setLayout(new DrawerOverlayLayout(shell, dimmer, profileDrawer));
        overlay.add(shell, JLayeredPane.DEFAULT_LAYER);
        overlay.add(dimmer, JLayeredPane.MODAL_LAYER);
        overlay.add(profileDrawer, JLayeredPane.POPUP_LAYER);
        overlay.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close-profile");
        overlay.getActionMap().put("close-profile", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) { closeProfileDrawer(); }
        });
        return overlay;
    }

    private JPanel buildSidebar() {
        RoundedPanel sidebar = new RoundedPanel(UiColors.SIDEBAR_BG, 20);
        sidebar.setLayout(new BorderLayout(0, UiSpacing.SM));
        sidebar.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM));
        sidebar.setPreferredSize(new Dimension(UiSpacing.SIDEBAR_WIDTH - 16, 0));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, UiSpacing.SM, 0));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.XS, UiSpacing.SM, UiSpacing.XS));
        JLabel logo = new JLabel(scaledLogo(38));
        logo.getAccessibleContext().setAccessibleName("Logo Sistem Inventaris Bengkel");
        JPanel brandText = new JPanel(new GridLayout(0, 1, 0, 0));
        brandText.setOpaque(false);
        JLabel title = new JLabel("Inventaris");
        title.setFont(UiTypography.BODY.deriveFont(Font.BOLD));
        title.setForeground(UiColors.SIDEBAR_TEXT);
        JLabel caption = new JLabel("SISTEM BENGKEL");
        caption.setFont(UiTypography.SMALL.deriveFont(Font.BOLD, 9f));
        caption.setForeground(UiColors.TEXT_DISABLED);
        brandText.add(title);
        brandText.add(caption);
        brand.add(logo);
        brand.add(brandText);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel menuPanel = new JPanel();
        menuPanel.setOpaque(false);
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        boolean operator = "OPERATOR".equals(login.namaRole());
        for (MenuItem item : MENU) {
            if (item.page() == null) {
                if (operator && !List.of("RINGKASAN", "TRANSAKSI", "DATA MASTER").contains(item.label())) continue;
                JLabel heading = new JLabel(item.label());
                heading.setFont(UiTypography.SMALL.deriveFont(Font.BOLD, 9.5f));
                heading.setForeground(UiColors.TEXT_DISABLED);
                heading.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.XS, 0));
                heading.setAlignmentX(LEFT_ALIGNMENT);
                menuPanel.add(heading);
                continue;
            }
            if (operator && !List.of("Dashboard", "Penjualan", "Data Barang").contains(item.page())) continue;
            menuPanel.add(createNavigationButton(item));
            menuPanel.add(Box.createVerticalStrut(UiSpacing.XS));
        }
        JScrollPane menuScroll = new JScrollPane(menuPanel);
        menuScroll.setBorder(null);
        menuScroll.setOpaque(false);
        menuScroll.getViewport().setOpaque(false);
        menuScroll.getVerticalScrollBar().setUnitIncrement(16);
        menuScroll.getVerticalScrollBar().setPreferredSize(new Dimension(5, 0));
        sidebar.add(menuScroll, BorderLayout.CENTER);

        JButton logout = new JButton(icon("logout.svg", 18));
        logout.setToolTipText("Keluar");
        logout.getAccessibleContext().setAccessibleName("Keluar dari aplikasi");
        styleIconButton(logout, true);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(230, 237, 245, 45)));
        bottom.add(logout);
        logout.addActionListener(event -> logout());
        sidebar.add(bottom, BorderLayout.SOUTH);

        JPanel inset = new JPanel(new BorderLayout());
        inset.setOpaque(false);
        inset.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.SM, UiSpacing.XS));
        inset.add(sidebar, BorderLayout.CENTER);
        return inset;
    }

    private JToggleButton createNavigationButton(MenuItem item) {
        JToggleButton button = new JToggleButton(item.label(), icon(item.icon(), 17));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setIconTextGap(UiSpacing.SM);
        button.setFont(UiTypography.SMALL);
        button.setForeground(UiColors.SIDEBAR_TEXT);
        button.setBackground(UiColors.SIDEBAR_BG);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setFocusable(true);
        button.setMargin(new Insets(7, UiSpacing.SM, 7, UiSpacing.XS));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        button.putClientProperty("JButton.buttonType", "roundRect");
        button.getAccessibleContext().setAccessibleName(item.label());
        button.addActionListener(event -> showPage(item.page()));
        button.addChangeListener(event -> {
            boolean selected = button.isSelected();
            button.setBackground(selected ? UiColors.SIDEBAR_ACTIVE : UiColors.SIDEBAR_BG);
            button.setFont(selected ? UiTypography.SMALL.deriveFont(Font.BOLD) : UiTypography.SMALL);
            button.setBorder(selected
                    ? BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 2, 0, 0, Color.WHITE),
                            BorderFactory.createEmptyBorder(7, UiSpacing.SM - 2, 7, UiSpacing.XS))
                    : BorderFactory.createEmptyBorder(7, UiSpacing.SM, 7, UiSpacing.XS));
        });
        navigation.add(button);
        if ("Dashboard".equals(item.page())) button.setSelected(true);
        return button;
    }

    private JPanel buildTopbar() {
        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setPreferredSize(new Dimension(0, UiSpacing.TOPBAR_HEIGHT));
        topbar.setBackground(UiColors.BG_SURFACE);
        topbar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.LG, UiSpacing.SM, UiSpacing.LG)));
        pageTitle.setFont(UiTypography.PAGE_TITLE);
        pageTitle.setForeground(UiColors.TEXT_PRIMARY);
        pageSubtitle.setFont(UiTypography.SMALL);
        pageSubtitle.setForeground(UiColors.TEXT_SECONDARY);
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, UiSpacing.XS));
        heading.setOpaque(false);
        heading.add(pageTitle);
        heading.add(pageSubtitle);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiSpacing.MD, 0));
        right.setOpaque(false);
        JLabel date = new JLabel(LocalDate.now().getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL,
                java.util.Locale.forLanguageTag("id-ID")) + ", " + DateFormatter.format(LocalDate.now()));
        date.setFont(UiTypography.SMALL);
        date.setForeground(UiColors.TEXT_SECONDARY);
        connectivity.setForeground(UiColors.SUCCESS);
        connectivity.setFont(UiTypography.SMALL);

        JButton profile = new JButton(login.username(), icon("user.svg", 22));
        profile.setFont(UiTypography.SMALL.deriveFont(Font.BOLD));
        profile.setIconTextGap(UiSpacing.XS);
        profile.setToolTipText("Profil dan pengaturan");
        profile.getAccessibleContext().setAccessibleName("Buka profil " + login.username());
        profile.putClientProperty("JButton.buttonType", "roundRect");
        profile.addActionListener(event -> openProfileDrawer());
        right.add(date);
        right.add(connectivity);
        right.add(profile);
        topbar.add(heading, BorderLayout.WEST);
        topbar.add(right, BorderLayout.EAST);
        return topbar;
    }

    private void buildProfileDrawer() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiColors.BG_SURFACE);
        header.setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.MD, UiSpacing.MD));
        JLabel title = new JLabel("Profil");
        title.setFont(UiTypography.SECTION_TITLE);
        title.setForeground(UiColors.TEXT_PRIMARY);
        JButton close = new JButton(icon("close.svg", 17));
        close.setToolTipText("Tutup panel profil");
        close.getAccessibleContext().setAccessibleName("Tutup panel profil");
        styleIconButton(close, false);
        close.addActionListener(event -> closeProfileDrawer());
        header.add(title, BorderLayout.WEST);
        header.add(close, BorderLayout.EAST);
        profileDrawer.add(header, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UiColors.BG_SURFACE);
        content.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.LG, UiSpacing.LG, UiSpacing.LG));
        JPanel identity = new JPanel(new BorderLayout(UiSpacing.MD, 0));
        identity.setOpaque(false);
        JLabel avatar = new JLabel(icon("user.svg", 42), SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(68, 68));
        avatar.setOpaque(true);
        avatar.setBackground(UiColors.PRIMARY_SOFT);
        avatar.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        avatar.getAccessibleContext().setAccessibleName("Foto profil belum dipasang");
        JPanel nameBlock = new JPanel(new GridLayout(0, 1, 0, UiSpacing.XS));
        nameBlock.setOpaque(false);
        JLabel name = new JLabel(login.username());
        name.setFont(UiTypography.SECTION_TITLE);
        name.setForeground(UiColors.TEXT_PRIMARY);
        JLabel role = new JLabel(login.namaRole());
        role.setFont(UiTypography.SMALL);
        role.setForeground(UiColors.TEXT_SECONDARY);
        nameBlock.add(name);
        nameBlock.add(role);
        identity.add(avatar, BorderLayout.WEST);
        identity.add(nameBlock, BorderLayout.CENTER);
        content.add(identity);
        content.add(Box.createVerticalStrut(UiSpacing.LG));
        content.add(new javax.swing.JSeparator());
        content.add(Box.createVerticalStrut(UiSpacing.MD));

        if (!"OPERATOR".equals(login.namaRole())) {
            JButton settings = drawerAction("Pengaturan", "settings.svg");
            settings.addActionListener(event -> showPage("Pengaturan"));
            content.add(settings);
            content.add(Box.createVerticalStrut(UiSpacing.XS));
        }
        JButton logout = drawerAction("Keluar", "logout.svg");
        logout.setForeground(UiColors.DANGER);
        logout.addActionListener(event -> logout());
        content.add(logout);
        profileDrawer.add(content, BorderLayout.CENTER);
    }

    private JButton drawerAction(String label, String iconName) {
        JButton button = new JButton(label, icon(iconName, 18));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setIconTextGap(UiSpacing.MD);
        button.setFont(UiTypography.BODY);
        button.setBackground(UiColors.BG_SURFACE);
        button.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.putClientProperty("JButton.buttonType", "roundRect");
        return button;
    }

    private void openProfileDrawer() {
        drawerOpen = true;
        dimmer.setVisible(true);
        profileDrawer.setVisible(true);
        overlay.doLayout();
        overlay.moveToFront(dimmer);
        overlay.moveToFront(profileDrawer);
        profileDrawer.requestFocusInWindow();
    }

    private void closeProfileDrawer() {
        if (!drawerOpen) return;
        drawerOpen = false;
        dimmer.setVisible(false);
        profileDrawer.setVisible(false);
    }

    private ImageIcon scaledLogo(int size) {
        java.net.URL resource = MainFrame.class.getResource(ICONS + "inventory-logo.jpg");
        if (resource == null) return new ImageIcon();
        Image image = new ImageIcon(resource).getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new ImageIcon(image);
    }

    private FlatSVGIcon icon(String file, int size) {
        return new FlatSVGIcon(ICONS + file, size, size);
    }

    private void styleIconButton(JButton button, boolean onDark) {
        button.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.putClientProperty("JButton.buttonType", "roundRect");
        if (!onDark) button.setForeground(UiColors.TEXT_SECONDARY);
    }

    private BasePagePanel createPlaceholder(String page) {
        BasePagePanel panel = new BasePagePanel(page,
                "Kelola " + page.toLowerCase(java.util.Locale.forLanguageTag("id-ID")) + " dengan mudah.");
        panel.setContent(new EmptyStatePanel("Segera tersedia",
                "Halaman " + page + " akan tersedia pada tahap fitur berikutnya.", null, null));
        return panel;
    }

    private void showPage(String page) {
        if (page == null) return;
        closeProfileDrawer();
        pageTitle.setText(page);
        pageSubtitle.setText(page.equals("Dashboard") ? "Ringkasan stok dan transaksi"
                : "Kelola " + page.toLowerCase(java.util.Locale.forLanguageTag("id-ID")) + ".");
        cardLayout.show(cards, page);
    }

    private void logout() {
        closeProfileDrawer();
        if (!ConfirmDialog.confirm(this, "Keluar dari aplikasi?",
                "Pastikan transaksi sudah disimpan. Sesi Anda akan diakhiri.", "Keluar", true)) return;
        new SwingTask<>(() -> {
            authApi.logout();
            return null;
        }, result -> {
            session.clear();
            Toast.show(getLayeredPane(), "Sesi berhasil diakhiri.", Toast.Type.INFO);
            onLogout.accept(null);
        }, throwable -> {
            if (throwable instanceof ApiException apiException) {
                MessageDialog.error(this, apiException);
            } else {
                MessageDialog.error(this, "Tidak dapat keluar dari server. Periksa koneksi lalu coba lagi.");
            }
        }, () -> { }).execute();
    }

    private record MenuItem(String label, String page, String icon) { }

    private static final class DrawerOverlayLayout implements java.awt.LayoutManager {
        private final JPanel shell;
        private final JPanel dimmer;
        private final JPanel drawer;

        private DrawerOverlayLayout(JPanel shell, JPanel dimmer, JPanel drawer) {
            this.shell = shell;
            this.dimmer = dimmer;
            this.drawer = drawer;
        }

        @Override public void addLayoutComponent(String name, java.awt.Component component) { }
        @Override public void removeLayoutComponent(java.awt.Component component) { }
        @Override public Dimension preferredLayoutSize(java.awt.Container parent) { return parent.getSize(); }
        @Override public Dimension minimumLayoutSize(java.awt.Container parent) { return new Dimension(0, 0); }

        @Override
        public void layoutContainer(java.awt.Container parent) {
            Insets insets = parent.getInsets();
            int width = parent.getWidth() - insets.left - insets.right;
            int height = parent.getHeight() - insets.top - insets.bottom;
            int drawerWidth = Math.min(DRAWER_WIDTH, width);
            shell.setBounds(insets.left, insets.top, width, height);
            dimmer.setBounds(insets.left, insets.top, width, height);
            drawer.setBounds(insets.left + width - drawerWidth, insets.top, drawerWidth, height);
        }
    }

    private static final class RoundedPanel extends JPanel {
        private final Color color;
        private final int radius;

        private RoundedPanel(Color color, int radius) {
            this.color = color;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
