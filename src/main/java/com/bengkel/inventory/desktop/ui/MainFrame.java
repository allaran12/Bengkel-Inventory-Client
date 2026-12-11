package com.bengkel.inventory.desktop.ui;

import com.bengkel.inventory.desktop.api.ApiClient;
import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.AuthApi;
import com.bengkel.inventory.desktop.api.CategoryApi;
import com.bengkel.inventory.desktop.api.SupplierApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.event.AppEventBus;
import com.bengkel.inventory.desktop.session.UserSession;
import com.bengkel.inventory.desktop.ui.category.CategoryListPanel;
import com.bengkel.inventory.desktop.ui.supplier.SupplierListPanel;
import com.bengkel.inventory.desktop.ui.dashboard.DashboardPanel;
import com.bengkel.inventory.desktop.api.DashboardApi;
import com.bengkel.inventory.desktop.ui.purchase.PurchasePanel;
import com.bengkel.inventory.desktop.ui.sale.SalePanel;
import com.bengkel.inventory.desktop.ui.report.ReportPanel;
import com.bengkel.inventory.desktop.ui.stock.StockAdjustmentPanel;
import com.bengkel.inventory.desktop.ui.stock.StockMovementPanel;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.Toast;
import com.bengkel.inventory.desktop.ui.component.RoundedPanel;
import com.bengkel.inventory.desktop.util.DateFormatter;
import com.bengkel.inventory.desktop.util.MessageDialog;
import com.bengkel.inventory.desktop.util.ImageUtil;
import com.bengkel.inventory.desktop.util.SwingTask;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.event.KeyEvent;
import javax.swing.KeyStroke;

public class MainFrame extends JFrame {

    private static final List<MenuItem> MENU = List.of(
            new MenuItem("RINGKASAN", null), new MenuItem("Dashboard", "Dashboard"),
            new MenuItem("TRANSAKSI", null), new MenuItem("Penjualan", "Penjualan"),
            new MenuItem("Pembelian", "Pembelian"), new MenuItem("STOK", null),
            new MenuItem("Mutasi Stok", "Mutasi Stok"), new MenuItem("Penyesuaian Stok", "Penyesuaian Stok"),
            new MenuItem("DATA MASTER", null), new MenuItem("Data Barang", "Data Barang"),
            new MenuItem("Kategori", "Kategori"), new MenuItem("Supplier", "Supplier"),
            new MenuItem("LAPORAN", null), new MenuItem("Laporan", "Laporan"));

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
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setComposite(AlphaComposite.SrcOver);
            g.setColor(UiColors.DRAWER_DIMMER);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    };
    private final JPanel profileDrawer = new JPanel(new BorderLayout());
    private boolean drawerOpen;
    private float drawerProgress;
    private Timer drawerTimer;
    private PurchasePanel purchasePanel;
    private SalePanel salePanel;
    private StockAdjustmentPanel stockAdjustmentPanel;
    private StockMovementPanel stockMovementPanel;
    private String currentPage;
    private final java.util.Map<String, BasePagePanel> pagePanels = new java.util.LinkedHashMap<>();
    private boolean refreshScheduled;
    public MainFrame(AuthApi authApi, ApiClient apiClient, UserSession session, AuthApi.LoginData login, Consumer<Void> onLogout) {
        super("Inventaris Bengkel");
        this.authApi = authApi;
        this.apiClient = apiClient;
        this.session = session;
        this.login = login;
        this.onLogout = onLogout;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(UiSpacing.MAIN_WINDOW_MIN_WIDTH, UiSpacing.MAIN_WINDOW_MIN_HEIGHT));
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
                BasePagePanel panel = switch (item.page()) {
                    case "Kategori" -> new CategoryListPanel(new CategoryApi(apiClient));
                    case "Supplier" -> new SupplierListPanel(new SupplierApi(apiClient));
                    case "Pembelian" -> createPurchasePanel();
                    case "Penjualan" -> createSalePanel();
                    case "Penyesuaian Stok" -> createStockAdjustmentPanel();
                    case "Mutasi Stok" -> createStockMovementPanel();
                    case "Dashboard" -> new DashboardPanel(new DashboardApi(apiClient), this::showPage,
                            lowStockItem -> {
                                if (purchasePanel != null) {
                                    showPage("Pembelian");
                                    purchasePanel.openNewPurchase(null);
                                }
                            }, this::setConnectivity);
                    case "Laporan" -> new ReportPanel(new com.bengkel.inventory.desktop.api.ReportApi(apiClient),
                            new com.bengkel.inventory.desktop.api.ProductApi(apiClient), new CategoryApi(apiClient),
                            new SupplierApi(apiClient));
                    case "Data Barang" -> new com.bengkel.inventory.desktop.ui.product.ProductListPanel(
                            new com.bengkel.inventory.desktop.api.ProductApi(apiClient),
                            new CategoryApi(apiClient), new SupplierApi(apiClient),
                            "OPERATOR".equals(login.namaRole()) ? null : product -> {
                                openPurchase(product);
                            }, "OPERATOR".equals(login.namaRole()) ? null : this::openStockAdjustment,
                            "OPERATOR".equals(login.namaRole()) ? null : this::openStockMovements);
                    default -> createPlaceholder(item.page());
                };
                pagePanels.put(item.page(), panel);
                cards.add(panel, item.page());
            }
        }
        BasePagePanel settingsPage = createPlaceholder("Pengaturan");
        pagePanels.put("Pengaturan", settingsPage);
        cards.add(settingsPage, "Pengaturan");
        AppEventBus.subscribe(this::dataChanged);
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
        overlay.setLayout(new ProfileOverlayLayout(shell, dimmer, profileDrawer));
        overlay.add(shell, JLayeredPane.DEFAULT_LAYER);
        overlay.add(dimmer, JLayeredPane.MODAL_LAYER);
        overlay.add(profileDrawer, JLayeredPane.POPUP_LAYER);
        overlay.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close-profile");
        overlay.getActionMap().put("close-profile", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) { closeProfileDrawer(); }
        });
        overlay.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0), "new-purchase");
        overlay.getActionMap().put("new-purchase", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) { openPurchase(null); }
        });
        overlay.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "new-sale");
        overlay.getActionMap().put("new-sale", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) { openSale(); }
        });
        return overlay;
    }

    private PurchasePanel createPurchasePanel() {
        purchasePanel = new PurchasePanel(new com.bengkel.inventory.desktop.api.PurchaseApi(apiClient),
                new SupplierApi(apiClient), new com.bengkel.inventory.desktop.api.ProductApi(apiClient));
        return purchasePanel;
    }

    private SalePanel createSalePanel() {
        salePanel = new SalePanel(new com.bengkel.inventory.desktop.api.SaleApi(apiClient),
                new com.bengkel.inventory.desktop.api.ProductApi(apiClient));
        return salePanel;
    }

    private StockAdjustmentPanel createStockAdjustmentPanel() {
        stockAdjustmentPanel = new StockAdjustmentPanel(new com.bengkel.inventory.desktop.api.StockApi(apiClient),
                new com.bengkel.inventory.desktop.api.ProductApi(apiClient));
        return stockAdjustmentPanel;
    }

    private StockMovementPanel createStockMovementPanel() {
        stockMovementPanel = new StockMovementPanel(new com.bengkel.inventory.desktop.api.StockApi(apiClient),
                new com.bengkel.inventory.desktop.api.ProductApi(apiClient), new CategoryApi(apiClient));
        return stockMovementPanel;
    }

    private void openStockAdjustment(com.bengkel.inventory.desktop.dto.ProductDto product) {
        showPage("Penyesuaian Stok");
        if (stockAdjustmentPanel != null) stockAdjustmentPanel.openAdjustment(product);
    }

    private void openStockMovements(com.bengkel.inventory.desktop.dto.ProductDto product) {
        showPage("Mutasi Stok");
        if (stockMovementPanel != null) stockMovementPanel.showProduct(product);
    }

    private void openSale() {
        if (salePanel == null) return;
        if (!"Penjualan".equals(currentPage) || salePanel.confirmNavigationAway()) {
            showPage("Penjualan");
            salePanel.openNewSale();
        }
    }

    public void openPurchase(com.bengkel.inventory.desktop.dto.ProductDto initialProduct) {
        if (purchasePanel == null) return;
        if (!"Pembelian".equals(currentPage) || purchasePanel.confirmNavigationAway()) {
            purchasePanel.openNewPurchase(initialProduct);
            showPage("Pembelian");
        }
    }

    private void dataChanged(AppEventBus.DataChanged event) {
        pagePanels.values().forEach(panel -> panel.onDataChanged(event));
        if (refreshScheduled) return;
        refreshScheduled = true;
        javax.swing.SwingUtilities.invokeLater(() -> {
            refreshScheduled = false;
            BasePagePanel visible = pagePanels.get(currentPage);
            if (visible != null && visible.isShowing()) visible.onPageShown();
        });
    }

    private JPanel buildSidebar() {
        RoundedPanel sidebar = new RoundedPanel(UiColors.SIDEBAR_BG, UiSpacing.SIDEBAR_RADIUS);
        sidebar.setShadow(false);
        sidebar.setOutline(UiColors.SIDEBAR_BG);
        sidebar.setLayout(new BorderLayout(0, UiSpacing.SM));
        sidebar.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM));
        sidebar.setPreferredSize(new Dimension(UiSpacing.SIDEBAR_WIDTH, 0));

        JPanel brand = new JPanel(new BorderLayout(UiSpacing.SM, 0));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM));
        JLabel logo = new JLabel(ImageUtil.logo(UiSpacing.LOGO_SIDEBAR_SIZE));
        logo.getAccessibleContext().setAccessibleName("Logo Sistem Inventaris Bengkel");
        JPanel brandText = new JPanel(new GridLayout(0, 1, 0, 0));
        brandText.setOpaque(false);
        JLabel appName = new JLabel("Inventaris Bengkel");
        appName.setFont(UiTypography.SIDEBAR_TITLE);
        appName.setForeground(UiColors.ON_PRIMARY);
        JLabel appCaption = new JLabel("Sistem Bengkel");
        appCaption.setFont(UiTypography.SIDEBAR_CAPTION);
        appCaption.setForeground(UiColors.SIDEBAR_MUTED);
        brandText.add(appName);
        brandText.add(appCaption);
        brand.add(logo, BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel menuPanel = new JPanel();
        menuPanel.setOpaque(false);
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SIDEBAR_ITEM_MARGIN, 0,
                UiSpacing.SIDEBAR_ITEM_MARGIN));
        boolean operator = "OPERATOR".equals(login.namaRole());
        for (MenuItem item : MENU) {
            if (item.page() == null) {
                if (operator && !List.of("RINGKASAN", "TRANSAKSI", "DATA MASTER").contains(item.label())) continue;
                JLabel heading = new JLabel(item.label());
                heading.setFont(UiTypography.SIDEBAR_GROUP);
                heading.setForeground(UiColors.SIDEBAR_GROUP);
                heading.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SIDEBAR_GROUP_GAP, UiSpacing.SM, UiSpacing.XS, 0));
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
        menuScroll.getVerticalScrollBar().setPreferredSize(new Dimension(UiSpacing.SIDEBAR_SCROLLBAR_WIDTH, 0));
        sidebar.add(menuScroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM));
        JLabel version = new JLabel("v1.0");
        version.setFont(UiTypography.SIDEBAR_CAPTION);
        version.setForeground(UiColors.SIDEBAR_MUTED);
        bottom.add(version);
        sidebar.add(bottom, BorderLayout.SOUTH);

        JPanel inset = new JPanel(new BorderLayout());
        inset.setOpaque(false);
        inset.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.SM, UiSpacing.XS));
        inset.add(sidebar, BorderLayout.CENTER);
        return inset;
    }

    private JToggleButton createNavigationButton(MenuItem item) {
        JToggleButton button = new NavigationButton(item.label());
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(UiTypography.SMALL);
        button.setForeground(UiColors.SIDEBAR_TEXT);
        button.setBackground(UiColors.SIDEBAR_BG);
        button.setOpaque(false);
        button.setFocusPainted(true);
        button.setFocusable(true);
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, UiSpacing.NAVIGATION_ITEM_HEIGHT));
        button.setIcon(menuIcon(item.page(), UiColors.SIDEBAR_MUTED));
        button.setIconTextGap(UiSpacing.SIDEBAR_ICON_GAP);
        button.getAccessibleContext().setAccessibleName(item.label());
        button.setActionCommand(item.page());
        button.addActionListener(event -> showPage(item.page()));
        navigation.add(button);
        navigationButtons.add(button);
        return button;
    }

    private JPanel buildTopbar() {
        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setPreferredSize(new Dimension(0, UiSpacing.TOPBAR_HEIGHT + UiSpacing.SM));
        topbar.setBackground(UiColors.BG_APP);
        topbar.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.LG, UiSpacing.SM, UiSpacing.LG));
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
        connectivity.setIcon(new StatusDot(UiColors.SUCCESS));
        connectivity.setIconTextGap(UiSpacing.XS);
        connectivity.setForeground(UiColors.SUCCESS);
        connectivity.setFont(UiTypography.SMALL);

        JPanel connection = new JPanel(new FlowLayout(FlowLayout.LEFT, UiSpacing.XS, 0));
        connection.setOpaque(false); connection.add(connectivity);
        JPanel identity = new JPanel(new GridLayout(0, 1, 0, 0)); identity.setOpaque(false);
        JLabel username = new JLabel(login.username()); username.setFont(UiTypography.SMALL.deriveFont(Font.BOLD)); username.setForeground(UiColors.TEXT_PRIMARY);
        JLabel role = new JLabel("ADMIN".equalsIgnoreCase(login.namaRole()) ? "Admin" : "Operator"); role.setFont(UiTypography.SMALL); role.setForeground(UiColors.TEXT_SECONDARY);
        identity.add(username); identity.add(role);
        JButton profile = new JButton();
        profile.setLayout(new BorderLayout(UiSpacing.SM, 0));
        profile.add(new JLabel(ImageUtil.avatar(login.username(), UiSpacing.TOPBAR_AVATAR_SIZE)), BorderLayout.WEST);
        profile.add(identity, BorderLayout.CENTER);
        profile.add(new JLabel(svgIcon("chevron-down.svg", UiColors.TEXT_SECONDARY)), BorderLayout.EAST);
        profile.setFont(UiTypography.SMALL.deriveFont(Font.BOLD));
        profile.setBorder(BorderFactory.createEmptyBorder(UiSpacing.XS, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM));
        profile.setBackground(UiColors.BG_SURFACE);
        profile.setOpaque(true);
        profile.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent event) { profile.setBackground(UiColors.PROFILE_HOVER); }
            @Override public void mouseExited(java.awt.event.MouseEvent event) { profile.setBackground(UiColors.BG_SURFACE); }
        });
        profile.setToolTipText("Profil dan pengaturan");
        profile.getAccessibleContext().setAccessibleName("Buka profil " + login.username());
        profile.putClientProperty("JButton.buttonType", "roundRect");
        profile.putClientProperty("JButton.arc", UiSpacing.TOPBAR_PROFILE_CHIP_RADIUS);
        profile.addActionListener(event -> toggleProfileDrawer());
        right.add(date);
        right.add(connection);
        right.add(profile);
        topbar.add(heading, BorderLayout.WEST);
        topbar.add(right, BorderLayout.EAST);
        return topbar;
    }

    private void setConnectivity(boolean connected) {
        connectivity.setText(connected ? "Terhubung" : "Tidak terhubung");
        Color color = connected ? UiColors.SUCCESS : UiColors.DANGER;
        connectivity.setForeground(color);
        connectivity.setIcon(new StatusDot(color));
    }

    private BasePagePanel createPlaceholder(String page) {
        BasePagePanel panel = new BasePagePanel(page,
                "Kelola " + page.toLowerCase(java.util.Locale.forLanguageTag("id-ID")) + " dengan mudah.");
        panel.setContent(new EmptyStatePanel("Segera tersedia",
                "Halaman " + page + " akan tersedia pada tahap fitur berikutnya.", null, null));
        return panel;
    }

    private void buildProfileDrawer() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiColors.BG_SURFACE);
        header.setBorder(BorderFactory.createEmptyBorder(UiSpacing.LG, UiSpacing.LG, UiSpacing.MD, UiSpacing.LG));
        JLabel title = new JLabel("Profil");
        title.setFont(UiTypography.SECTION_TITLE);
        title.setForeground(UiColors.TEXT_PRIMARY);
        JButton close = new JButton("Tutup");
        close.setFont(UiTypography.SMALL);
        close.setForeground(UiColors.TEXT_SECONDARY);
        close.addActionListener(event -> closeProfileDrawer());
        header.add(title, BorderLayout.WEST);
        header.add(close, BorderLayout.EAST);
        profileDrawer.add(header, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UiColors.BG_SURFACE);
        content.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.LG, UiSpacing.LG, UiSpacing.LG));
        JPanel identity = new JPanel(new BorderLayout(UiSpacing.MD, 0));
        identity.setOpaque(false);
        JLabel avatar = new JLabel(ImageUtil.avatar(login.username(), UiSpacing.PROFILE_DRAWER_AVATAR_SIZE));
        JPanel labels = new JPanel(new GridLayout(0, 1, 0, UiSpacing.XS));
        labels.setOpaque(false);
        JLabel name = new JLabel(login.username()); name.setFont(UiTypography.SECTION_TITLE); name.setForeground(UiColors.TEXT_PRIMARY);
        JLabel role = new JLabel(login.namaRole()); role.setFont(UiTypography.SMALL); role.setForeground(UiColors.TEXT_SECONDARY);
        labels.add(name); labels.add(role);
        identity.add(avatar, BorderLayout.WEST); identity.add(labels, BorderLayout.CENTER);
        content.add(identity);
        content.add(Box.createVerticalStrut(UiSpacing.LG));
        content.add(new javax.swing.JSeparator());
        content.add(Box.createVerticalStrut(UiSpacing.MD));
        if (!"OPERATOR".equals(login.namaRole())) {
            JButton settings = drawerAction("Pengaturan");
            settings.addActionListener(event -> {
                closeProfileDrawer();
                Toast.show(getLayeredPane(), "Pengaturan segera tersedia.", Toast.Type.INFO);
            });
            content.add(settings);
        }
        JButton logout = drawerAction("Keluar");
        logout.setForeground(UiColors.DANGER);
        logout.addActionListener(event -> logout());
        content.add(logout);
        profileDrawer.add(content, BorderLayout.CENTER);
    }

    private JButton drawerAction(String label) {
        JButton button = new JButton(label);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(UiTypography.BODY);
        button.setBorder(BorderFactory.createEmptyBorder(UiSpacing.MD, UiSpacing.MD, UiSpacing.MD, UiSpacing.MD));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, UiSpacing.NAVIGATION_ITEM_HEIGHT));
        button.setAlignmentX(LEFT_ALIGNMENT);
        return button;
    }

    private javax.swing.Icon menuIcon(String page, Color color) {
        String file = switch (page == null ? "" : page) {
            case "Dashboard" -> "dashboard.svg";
            case "Penjualan" -> "sale.svg";
            case "Pembelian" -> "purchase.svg";
            case "Mutasi Stok" -> "stock.svg";
            case "Penyesuaian Stok" -> "adjustment.svg";
            case "Data Barang" -> "products.svg";
            case "Kategori" -> "category.svg";
            case "Supplier" -> "supplier.svg";
            case "Laporan" -> "report.svg";
            default -> "settings.svg";
        };
        return svgIcon(file, color);
    }

    private FlatSVGIcon svgIcon(String file, Color color) {
        return new FlatSVGIcon("com/bengkel/inventory/desktop/icons/" + file,
                UiSpacing.SIDEBAR_ICON_SIZE, UiSpacing.SIDEBAR_ICON_SIZE)
                .setColorFilter(new FlatSVGIcon.ColorFilter(ignored -> color));
    }

    private static final class StatusDot implements javax.swing.Icon {
        private final Color color;
        private StatusDot(Color color) { this.color = color; }
        @Override public int getIconWidth() { return UiSpacing.TOPBAR_STATUS_DOT_SIZE; }
        @Override public int getIconHeight() { return UiSpacing.TOPBAR_STATUS_DOT_SIZE; }
        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.fillOval(x, y, getIconWidth(), getIconHeight());
            g.dispose();
        }
    }

    private void toggleProfileDrawer() {
        if (drawerOpen) closeProfileDrawer(); else openProfileDrawer();
    }

    private void openProfileDrawer() {
        drawerOpen = true;
        drawerProgress = 0f;
        dimmer.setVisible(true);
        profileDrawer.setVisible(true);
        if (drawerTimer != null) drawerTimer.stop();
        drawerTimer = new Timer(UiSpacing.DRAWER_ANIMATION_MS / UiSpacing.DRAWER_ANIMATION_STEPS, event -> {
            drawerProgress = Math.min(1f, drawerProgress + 1f / UiSpacing.DRAWER_ANIMATION_STEPS);
            overlay.doLayout(); overlay.repaint();
            if (drawerProgress >= 1f) ((Timer) event.getSource()).stop();
        });
        drawerTimer.start();
    }

    private void closeProfileDrawer() {
        if (!drawerOpen) return;
        drawerOpen = false;
        if (drawerTimer != null) drawerTimer.stop();
        drawerTimer = new Timer(UiSpacing.DRAWER_ANIMATION_MS / UiSpacing.DRAWER_ANIMATION_STEPS, event -> {
            drawerProgress = Math.max(0f, drawerProgress - 1f / UiSpacing.DRAWER_ANIMATION_STEPS);
            overlay.doLayout(); overlay.repaint();
            if (drawerProgress <= 0f) {
                profileDrawer.setVisible(false); dimmer.setVisible(false); ((Timer) event.getSource()).stop();
            }
        });
        drawerTimer.start();
    }

    private void showPage(String page) {
        if (page == null) return;
        if ("Pembelian".equals(currentPage) && !page.equals(currentPage)
                && purchasePanel != null && !purchasePanel.confirmNavigationAway()) {
            navigationButtons.stream().filter(button -> currentPage.equals(button.getActionCommand()))
                    .findFirst().ifPresent(button -> button.setSelected(true));
            return;
        }
        if ("Penjualan".equals(currentPage) && !page.equals(currentPage)
                && salePanel != null && !salePanel.confirmNavigationAway()) {
            navigationButtons.stream().filter(button -> currentPage.equals(button.getActionCommand()))
                    .findFirst().ifPresent(button -> button.setSelected(true));
            return;
        }
        currentPage = page;
        pageTitle.setText(page);
        pageSubtitle.setText(switch (page) {
            case "Dashboard" -> "Ringkasan stok dan transaksi";
            case "Kategori" -> "Kelola kategori barang";
            case "Supplier" -> "Kelola data pemasok barang bengkel";
            case "Data Barang" -> "Kelola barang, harga, dan stok minimum";
            case "Penjualan" -> "Catat penjualan dan pantau barang keluar";
            case "Pembelian" -> "Catat pembelian dan pantau barang masuk";
            case "Mutasi Stok" -> "Riwayat keluar-masuk setiap barang";
            case "Penyesuaian Stok" -> "Samakan stok di aplikasi dengan hitungan fisik di rak";
            case "Pengaturan" -> "Atur preferensi aplikasi";
            default -> "Kelola " + page.toLowerCase(java.util.Locale.forLanguageTag("id-ID")) + ".";
        });
        cardLayout.show(cards, page);
        BasePagePanel shown = pagePanels.get(page);
        if (shown != null) shown.onPageShown();
        navigationButtons.stream().filter(button -> page.equals(button.getActionCommand())).findFirst()
                .ifPresent(button -> button.setSelected(true));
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

    private record MenuItem(String label, String page) { }

    private final List<JToggleButton> navigationButtons = new ArrayList<>();

    private final class NavigationButton extends JToggleButton {
        private final Timer hoverTimer;
        private float hoverProgress;
        private float targetProgress;

        private NavigationButton(String label) {
            super(label);
            setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SM, 0, UiSpacing.XS));
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
            setFocusable(true);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setForeground(UiColors.SIDEBAR_MUTED);
            setFont(UiTypography.SMALL);
            hoverTimer = new Timer(UiSpacing.SIDEBAR_ANIMATION_MS / UiSpacing.SIDEBAR_ANIMATION_STEPS, event -> {
                float step = 1f / UiSpacing.SIDEBAR_ANIMATION_STEPS;
                hoverProgress = targetProgress > hoverProgress ? Math.min(targetProgress, hoverProgress + step)
                        : Math.max(targetProgress, hoverProgress - step);
                updateTextStyle();
                repaint();
                if (hoverProgress == targetProgress) ((Timer) event.getSource()).stop();
            });
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent event) { targetProgress = 1; hoverTimer.start(); }
                @Override public void mouseExited(java.awt.event.MouseEvent event) { targetProgress = 0; hoverTimer.start(); }
            });
            addChangeListener(event -> {
                updateTextStyle();
                repaint();
            });
        }

        private void updateTextStyle() {
            Color foreground = isSelected() || hoverProgress > 0 ? UiColors.ON_PRIMARY : UiColors.SIDEBAR_MUTED;
            Font font = isSelected() ? UiTypography.SMALL.deriveFont(Font.BOLD) : UiTypography.SMALL;
            if (!foreground.equals(getForeground())) setForeground(foreground);
            if (!font.equals(getFont())) setFont(font);
            setIcon(menuIcon(getActionCommand(), foreground));
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color background = isSelected() ? UiColors.SIDEBAR_ACTIVE
                    : blend(UiColors.SIDEBAR_BG, UiColors.SIDEBAR_HOVER, hoverProgress);
            g.setColor(background);
            g.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                    UiSpacing.SIDEBAR_ITEM_RADIUS, UiSpacing.SIDEBAR_ITEM_RADIUS));
            if (isSelected()) {
                g.setColor(UiColors.ON_PRIMARY);
                g.fill(new java.awt.geom.RoundRectangle2D.Float(0, (getHeight() - UiSpacing.SIDEBAR_INDICATOR_HEIGHT) / 2f,
                        UiSpacing.SIDEBAR_ACTIVE_INDICATOR_WIDTH, UiSpacing.SIDEBAR_INDICATOR_HEIGHT,
                        UiSpacing.SIDEBAR_ACTIVE_INDICATOR_RADIUS, UiSpacing.SIDEBAR_ACTIVE_INDICATOR_RADIUS));
            }
            if (isFocusOwner()) {
                g.setColor(UiColors.SIDEBAR_GROUP);
                g.draw(new java.awt.geom.RoundRectangle2D.Float(1, 1, getWidth() - 3, getHeight() - 3,
                        UiSpacing.SIDEBAR_ITEM_RADIUS, UiSpacing.SIDEBAR_ITEM_RADIUS));
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private final class ProfileOverlayLayout implements java.awt.LayoutManager {
        private final JPanel content;
        private final JPanel shade;
        private final JPanel drawer;
        private ProfileOverlayLayout(JPanel content, JPanel shade, JPanel drawer) {
            this.content = content; this.shade = shade; this.drawer = drawer;
        }
        @Override public void addLayoutComponent(String name, java.awt.Component component) { }
        @Override public void removeLayoutComponent(java.awt.Component component) { }
        @Override public Dimension preferredLayoutSize(java.awt.Container parent) { return parent.getSize(); }
        @Override public Dimension minimumLayoutSize(java.awt.Container parent) { return new Dimension(0, 0); }
        @Override public void layoutContainer(java.awt.Container parent) {
            int width = parent.getWidth(), height = parent.getHeight();
            int drawerWidth = Math.min(UiSpacing.PROFILE_DRAWER_WIDTH, width);
            content.setBounds(0, 0, width, height);
            shade.setBounds(0, 0, width, height);
            drawer.setBounds(width - Math.round(drawerWidth * drawerProgress), 0, drawerWidth, height);
        }
    }

    private static Color blend(Color base, Color hover, float amount) {
        int alpha = Math.round(hover.getAlpha() * amount);
        return new Color(base.getRed() + (255 - base.getRed()) * alpha / 255,
                base.getGreen() + (255 - base.getGreen()) * alpha / 255,
                base.getBlue() + (255 - base.getBlue()) * alpha / 255);
    }

}

