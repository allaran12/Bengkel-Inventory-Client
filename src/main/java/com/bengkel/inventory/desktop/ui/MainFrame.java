package com.bengkel.inventory.desktop.ui;

import com.bengkel.inventory.desktop.ui.component.WindowSizing;
import com.bengkel.inventory.desktop.api.ApiClient;
import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.AuthApi;
import com.bengkel.inventory.desktop.api.CategoryApi;
import com.bengkel.inventory.desktop.api.SupplierApi;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiMetrics;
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
import com.bengkel.inventory.desktop.ui.profile.ProfileDrawer;
import com.bengkel.inventory.desktop.ui.component.BasePagePanel;
import com.bengkel.inventory.desktop.ui.component.ConfirmDialog;
import com.bengkel.inventory.desktop.ui.component.EmptyStatePanel;
import com.bengkel.inventory.desktop.ui.component.Toast;
import com.bengkel.inventory.desktop.ui.component.RoundedPanel;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.SidebarNavButton;
import com.bengkel.inventory.desktop.ui.component.SlidingIndicator;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.ui.component.PlainText;
import com.formdev.flatlaf.util.UIScale;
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
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.bengkel.inventory.desktop.ui.motion.Tween;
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
    private float pageProgress = 1;
    private Animation pageMotion;
    private final JPanel cards = new JPanel(cardLayout) {
        @Override protected void paintChildren(Graphics graphics) {
            if (pageProgress >= 1) {
                super.paintChildren(graphics);
                return;
            }
            Graphics2D copy = (Graphics2D) graphics.create();
            copy.setComposite(java.awt.AlphaComposite.SrcOver.derive(pageProgress));
            copy.translate(0, Math.round(UIScale.scale(UiSpacing.SM) * (1 - pageProgress)));
            super.paintChildren(copy);
            copy.dispose();
        }
    };
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageSubtitle = new JLabel();
    private final JLabel connectivity = new JLabel("Terhubung");
    private final StatusDot connectionDot = new StatusDot();
    private boolean connected = true;
    private Animation connectionMotion;
    private final ButtonGroup navigation = new ButtonGroup();
    private SlidingIndicator sidebarSelection;
    private final JPanel shell = new JPanel(new BorderLayout());
    private final RoundedPanel connection = new RoundedPanel(UiColors.BG_APP, UiMetrics.PILL_RADIUS);
    private final JLayeredPane overlay = new JLayeredPane();
    private final JPanel dimmer = new JPanel() {
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setComposite(java.awt.AlphaComposite.SrcOver.derive(drawerProgress));
            g.setColor(UiColors.DRAWER_DIMMER);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    };
    private final ProfileDrawer profileDrawer;
    private JButton profileButton;
    private boolean drawerOpen;
    private float drawerProgress;
    private Animation drawerMotion;
    private AutoCloseable subscriptions;
    private boolean loggingOut;
    private PurchasePanel purchasePanel;
    private SalePanel salePanel;
    private StockAdjustmentPanel stockAdjustmentPanel;
    private StockMovementPanel stockMovementPanel;
    private String currentPage;
    private final java.util.Map<String, BasePagePanel> pagePanels = new java.util.LinkedHashMap<>();
    private boolean refreshScheduled;
    public MainFrame(AuthApi authApi, ApiClient apiClient, UserSession session, AuthApi.LoginData login,
            Consumer<Void> onLogout) {
        super("Inventaris Bengkel");
        this.authApi = authApi;
        this.apiClient = apiClient;
        this.session = session;
        this.login = login;
        this.onLogout = onLogout;
        this.profileDrawer = new ProfileDrawer(this, login, apiClient, this::closeProfileDrawer,
                this::logout, this::refreshRestoredData);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(WindowSizing.withinScreen(this, UiSpacing.MAIN_WINDOW_MIN_WIDTH, UiSpacing.MAIN_WINDOW_MIN_HEIGHT));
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
        main.setOpaque(false);
        main.add(buildTopbar(), BorderLayout.NORTH);
        cards.setOpaque(false);
        for (MenuItem item : MENU) {
            if (item.page() != null && canOpenPage(item.page())) {
                BasePagePanel panel = switch (item.page()) {
                    case "Kategori" -> new CategoryListPanel(new CategoryApi(apiClient));
                    case "Supplier" -> new SupplierListPanel(new SupplierApi(apiClient));
                    case "Pembelian" -> createPurchasePanel();
                    case "Penjualan" -> createSalePanel();
                    case "Penyesuaian Stok" -> createStockAdjustmentPanel();
                    case "Mutasi Stok" -> createStockMovementPanel();
                    case "Dashboard" -> new DashboardPanel(new DashboardApi(apiClient), this::showPage,
                            canOpenPage("Pembelian") ? lowStockItem -> {
                                var products = new com.bengkel.inventory.desktop.api.ProductApi(apiClient);
                                new SwingTask<>(() -> products.findById(lowStockItem.productId()),
                                        product -> { if ("Dashboard".equals(currentPage)) openPurchase(product); },
                                        error -> Toast.show(getLayeredPane(), "Data barang gagal dimuat.", Toast.Type.ERROR),
                                        () -> { }).execute();
                            } : null, this::setConnectivity, this::indicateReconnect);
                    case "Laporan" -> new ReportPanel(new com.bengkel.inventory.desktop.api.ReportApi(apiClient),
                            new com.bengkel.inventory.desktop.api.ProductApi(apiClient), new CategoryApi(apiClient),
                            new SupplierApi(apiClient), new com.bengkel.inventory.desktop.api.SaleApi(apiClient));
                    case "Data Barang" -> new com.bengkel.inventory.desktop.ui.product.ProductListPanel(
                            new com.bengkel.inventory.desktop.api.ProductApi(apiClient),
                            new CategoryApi(apiClient), new SupplierApi(apiClient),
                            "OPERATOR".equalsIgnoreCase(login.namaRole()) ? null : product -> {
                                openPurchase(product);
                            }, "OPERATOR".equalsIgnoreCase(login.namaRole()) ? null : this::openStockAdjustment,
                            "OPERATOR".equalsIgnoreCase(login.namaRole()) ? null : this::openStockMovements,
                            !"OPERATOR".equalsIgnoreCase(login.namaRole()),
                            () -> showPage("Kategori"), () -> showPage("Supplier"), "OWNER".equalsIgnoreCase(login.namaRole()));
                    default -> createPlaceholder(item.page());
                };
                pagePanels.put(item.page(), panel);
                cards.add(panel, item.page());
            }
        }
        subscriptions = AppEventBus.subscribe(this::dataChanged);
        main.add(cards, BorderLayout.CENTER);
        shell.add(main, BorderLayout.CENTER);

        dimmer.setOpaque(false);
        dimmer.setVisible(false);
        dimmer.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) { closeProfileDrawer(); }
        });
        profileDrawer.setVisible(false);
        overlay.setLayout(new ProfileOverlayLayout(shell, dimmer, profileDrawer));
        overlay.add(shell, JLayeredPane.DEFAULT_LAYER);
        overlay.add(dimmer, JLayeredPane.MODAL_LAYER);
        overlay.add(profileDrawer, JLayeredPane.POPUP_LAYER);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close-profile");
        getRootPane().getActionMap().put("close-profile", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) { closeProfileDrawer(); }
        });
        if (purchasePanel != null) getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0), "new-purchase");
        getRootPane().getActionMap().put("new-purchase", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) {
                if (!loggingOut && !dimmer.isVisible()) openPurchase(null);
            }
        });
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "new-sale");
        getRootPane().getActionMap().put("new-sale", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) {
                if (!loggingOut && !dimmer.isVisible()) openSale();
            }
        });
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control S"), "save-active-form");
        getRootPane().getActionMap().put("save-active-form", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) {
                if (loggingOut || dimmer.isVisible()) return;
                if ("Penjualan".equals(currentPage) && salePanel != null) salePanel.saveActiveForm();
                if ("Pembelian".equals(currentPage) && purchasePanel != null) purchasePanel.saveActiveForm();
            }
        });
        return overlay;
    }

    private PurchasePanel createPurchasePanel() {
        purchasePanel = new PurchasePanel(new com.bengkel.inventory.desktop.api.PurchaseApi(apiClient),
                new SupplierApi(apiClient), new com.bengkel.inventory.desktop.api.ProductApi(apiClient),
                new CategoryApi(apiClient), "OWNER".equalsIgnoreCase(login.namaRole()));
        return purchasePanel;
    }

    private SalePanel createSalePanel() {
        salePanel = new SalePanel(new com.bengkel.inventory.desktop.api.SaleApi(apiClient),
                new com.bengkel.inventory.desktop.api.ProductApi(apiClient), !"OPERATOR".equalsIgnoreCase(login.namaRole()));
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
            if ("Penjualan".equals(currentPage)) salePanel.openNewSale();
        }
    }

    public void openPurchase(com.bengkel.inventory.desktop.dto.ProductDto initialProduct) {
        if (purchasePanel == null) return;
        if (!"Pembelian".equals(currentPage) || purchasePanel.confirmNavigationAway()) {
            showPage("Pembelian");
            if ("Pembelian".equals(currentPage)) purchasePanel.openNewPurchase(initialProduct);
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
        sidebar.setOutline(null);
        sidebar.setLayout(new BorderLayout(0, UiSpacing.SM));
        sidebar.setBorder(BorderFactory.createEmptyBorder(UIScale.scale(UiSpacing.MD), UIScale.scale(UiSpacing.XS),
                UIScale.scale(UiMetrics.SHADOW_DEPTH + UiSpacing.XS), UIScale.scale(UiSpacing.XS)));
        sidebar.setPreferredSize(new Dimension(UIScale.scale(UiSpacing.SIDEBAR_WIDTH), 0));

        JPanel brand = new JPanel(new BorderLayout(UiSpacing.SM, 0));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM));
        JLabel logo = new JLabel(ImageUtil.logo(UIScale.scale(UiSpacing.LOGO_SIDEBAR_SIZE)));
        logo.getAccessibleContext().setAccessibleName("Logo Sistem Inventaris Bengkel");
        RoundedPanel logoSurface = new RoundedPanel(UiColors.BG_SURFACE, 10);
        logoSurface.setShadow(false);
        logoSurface.setOutline(null);
        logoSurface.setLayout(new BorderLayout());
        logoSurface.add(logo);
        JPanel brandText = new JPanel(new GridLayout(0, 1, 0, 0));
        brandText.setOpaque(false);
        JLabel appName = new JLabel("Inventaris Bengkel");
        appName.setFont(UiTypography.SIDEBAR_TITLE);
        appName.setForeground(UiColors.ON_PRIMARY);
        JLabel appCaption = new JLabel("Sistem Bengkel");
        appCaption.setFont(UiTypography.SMALL);
        appCaption.setForeground(UiColors.SIDEBAR_MUTED);
        brandText.add(appName);
        brandText.add(appCaption);
        brand.add(logoSurface, BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel menuPanel = new JPanel() {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D copy = (Graphics2D) graphics.create();
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                sidebarSelection.paint(copy);
                copy.dispose();
            }

            @Override public void removeNotify() {
                sidebarSelection.stop();
                super.removeNotify();
            }
        };
        sidebarSelection = new SlidingIndicator(menuPanel, true);
        menuPanel.setOpaque(false);
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setBorder(BorderFactory.createEmptyBorder(0, UIScale.scale(UiSpacing.SM), 0, UIScale.scale(UiSpacing.SM)));
        boolean operator = "OPERATOR".equalsIgnoreCase(login.namaRole());
        List<JLabel> groups = new ArrayList<>();
        for (MenuItem item : MENU) {
            if (item.page() == null) {
                if (operator && !List.of("RINGKASAN", "TRANSAKSI", "DATA MASTER").contains(item.label())) continue;
                JLabel heading = new JLabel(item.label());
                heading.setFont(UiTypography.SIDEBAR_GROUP);
                heading.setForeground(UiColors.SIDEBAR_MUTED);
                heading.setBorder(BorderFactory.createEmptyBorder(UIScale.scale(UiSpacing.SIDEBAR_GROUP_GAP), UIScale.scale(UiSpacing.SM), UIScale.scale(UiSpacing.XS), 0));
                heading.setAlignmentX(LEFT_ALIGNMENT);
                groups.add(heading);
                menuPanel.add(heading);
                continue;
            }
            if (operator && !List.of("Dashboard", "Penjualan", "Data Barang").contains(item.page())) continue;
            menuPanel.add(createNavigationButton(item));
        }
        JScrollPane menuScroll = new JScrollPane(menuPanel);
        TableStyle.scrollPane(menuScroll);
        menuScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        menuScroll.getVerticalScrollBar().setOpaque(false);
        menuScroll.getVerticalScrollBar().setUnitIncrement(UIScale.scale(UiSpacing.MD));
        menuScroll.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                int gap = menuScroll.getHeight() < UIScale.scale(620) ? UiSpacing.SM : UiSpacing.SIDEBAR_GROUP_GAP;
                for (JLabel heading : groups) heading.setBorder(BorderFactory.createEmptyBorder(
                        UIScale.scale(gap), UIScale.scale(UiSpacing.SM), UIScale.scale(UiSpacing.XS), 0));
                menuPanel.revalidate();
            }
        });
        sidebar.add(menuScroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM));
        JLabel version = new JLabel("v1.0");
        version.setFont(UiTypography.SMALL);
        version.setForeground(UiColors.SIDEBAR_MUTED);
        bottom.add(version);
        sidebar.add(bottom, BorderLayout.SOUTH);

        JPanel inset = new JPanel(new BorderLayout());
        inset.setOpaque(false);
        inset.setBorder(BorderFactory.createEmptyBorder(UIScale.scale(UiMetrics.FLOATING_MARGIN),
                UIScale.scale(UiMetrics.FLOATING_MARGIN), UIScale.scale(UiMetrics.FLOATING_MARGIN), 0));
        inset.add(sidebar, BorderLayout.CENTER);
        return inset;
    }

    private JToggleButton createNavigationButton(MenuItem item) {
        JToggleButton button = new SidebarNavButton(item.label(), menuIconPath(item.page()));
        button.getAccessibleContext().setAccessibleName(item.label());
        button.setActionCommand(item.page());
        button.addActionListener(event -> showPage(item.page()));
        button.addItemListener(event -> {
            if (button.isSelected()) sidebarSelection.select(button);
        });
        navigation.add(button);
        navigationButtons.add(button);
        return button;
    }

    private JPanel buildTopbar() {
        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setPreferredSize(new Dimension(0, UIScale.scale(UiSpacing.TOPBAR_HEIGHT + UiSpacing.SM)));
        topbar.setOpaque(false);
        topbar.setBorder(BorderFactory.createEmptyBorder(UIScale.scale(UiSpacing.SM), UIScale.scale(UiSpacing.LG),
                UIScale.scale(UiSpacing.SM), UIScale.scale(UiSpacing.LG)));
        pageTitle.setFont(UiTypography.PAGE_TITLE);
        pageTitle.setForeground(UiColors.TEXT_PRIMARY);
        pageSubtitle.setFont(UiTypography.SMALL);
        pageSubtitle.setForeground(UiColors.TEXT_SECONDARY);
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 0));
        heading.setOpaque(false);
        heading.add(pageTitle);
        heading.add(pageSubtitle);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, UIScale.scale(UiSpacing.MD), 0));
        right.setOpaque(false);
        JLabel date = new JLabel(LocalDate.now().getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL,
                java.util.Locale.forLanguageTag("id-ID")) + ", " + DateFormatter.display(LocalDate.now()));
        date.setFont(UiTypography.SMALL);
        date.setForeground(UiColors.TEXT_SECONDARY);
        connectivity.setIcon(connectionDot);
        connectivity.setIconTextGap(UiSpacing.XS);
        connectivity.setForeground(UiColors.SUCCESS);
        connectivity.setFont(UiTypography.BUTTON_SMALL);

        connection.setShadow(false);
        connection.setOutline(null);
        connection.setLayout(new FlowLayout(FlowLayout.CENTER, UIScale.scale(UiSpacing.SM), UIScale.scale(UiSpacing.SM)));
        connection.add(connectivity);
        JPanel identity = new JPanel(new GridLayout(0, 1, 0, 0)); identity.setOpaque(false);
        JLabel username = PlainText.label(login.username()); username.setFont(UiTypography.SMALL.deriveFont(Font.BOLD)); username.setForeground(UiColors.TEXT_PRIMARY);
        JLabel role = new JLabel(login.namaRole()); role.setFont(UiTypography.SMALL); role.setForeground(UiColors.TEXT_SECONDARY);
        identity.add(username); identity.add(role);
        JButton profile = new JButton();
        profileButton = profile;
        profile.setLayout(new BorderLayout(UiSpacing.SM, 0));
        profile.add(new JLabel(ImageUtil.avatar(login.username(), UIScale.scale(UiSpacing.TOPBAR_AVATAR_SIZE))), BorderLayout.WEST);
        profile.add(identity, BorderLayout.CENTER);
        profile.add(new JLabel(svgIcon("chevron-down.svg", UiColors.TEXT_SECONDARY)), BorderLayout.EAST);
        profile.setFont(UiTypography.SMALL.deriveFont(Font.BOLD));
        profile.setMargin(new Insets(UiSpacing.XS, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM));
        PillButton.style(profile, "pill");
        profile.setToolTipText("Buka profil");
        profile.getAccessibleContext().setAccessibleName("Buka profil " + login.username());
        profile.addActionListener(event -> toggleProfileDrawer());
        right.add(date);
        right.add(connection);
        right.add(profile);
        topbar.add(heading, BorderLayout.WEST);
        topbar.add(right, BorderLayout.EAST);
        return topbar;
    }

    private void setConnectivity(boolean connected) {
        this.connected = connected;
        if (connectionMotion != null) connectionMotion.cancel();
        connectionDot.opacity = 1;
        connectionDot.color = connected ? UiColors.SUCCESS : UiColors.DANGER;
        connectivity.setText(connected ? "Terhubung" : "Tidak terhubung");
        connectivity.setForeground(connectionDot.color);
        connectivity.repaint();
    }

    private void indicateReconnect() {
        if (connected || !isShowing()) return;
        if (connectionMotion != null) connectionMotion.cancel();
        connectionDot.color = UiColors.INFO;
        connectivity.setForeground(UiColors.INFO);
        connectivity.setText("Menyambung ulang…");
        connectionMotion = AnimationManager.loop(1200, value -> {
            double cycle = 1 - Math.abs(2 * value - 1);
            connectionDot.opacity = Tween.lerp(1, .55, Easing.EASE_IN_OUT.applyAsDouble(cycle));
            int width = connectionDot.getIconWidth() + UIScale.scale(UiSpacing.SM);
            connectivity.repaint(0, 0, width, connectivity.getHeight());
        });
    }

    private BasePagePanel createPlaceholder(String page) {
        BasePagePanel panel = new BasePagePanel(page,
                "Kelola " + page.toLowerCase(java.util.Locale.forLanguageTag("id-ID")) + " dengan mudah.");
        panel.setContent(new EmptyStatePanel("Segera tersedia",
                "Halaman " + page + " akan tersedia pada tahap fitur berikutnya.", null, null));
        return panel;
    }

    private static String menuIconPath(String page) {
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
        return "com/bengkel/inventory/desktop/icons/" + file;
    }

    private FlatSVGIcon svgIcon(String file, Color color) {
        return new FlatSVGIcon("com/bengkel/inventory/desktop/icons/" + file,
                UiSpacing.SIDEBAR_ICON_SIZE, UiSpacing.SIDEBAR_ICON_SIZE)
                .setColorFilter(new FlatSVGIcon.ColorFilter(ignored -> color));
    }

    private static final class StatusDot implements javax.swing.Icon {
        private Color color = UiColors.SUCCESS;
        private double opacity = 1;
        @Override public int getIconWidth() { return UIScale.scale(UiSpacing.TOPBAR_STATUS_DOT_SIZE); }
        @Override public int getIconHeight() { return UIScale.scale(UiSpacing.TOPBAR_STATUS_DOT_SIZE); }
        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.setComposite(com.bengkel.inventory.desktop.ui.motion.MotionPaint.alpha(opacity));
            g.fillOval(x, y, getIconWidth(), getIconHeight());
            g.dispose();
        }
    }

    private void toggleProfileDrawer() {
        if (drawerOpen) closeProfileDrawer(); else openProfileDrawer();
    }

    private void openProfileDrawer() {
        drawerOpen = true;
        dimmer.setVisible(true);
        profileDrawer.setVisible(true);
        overlay.doLayout();
        profileDrawer.onOpened();
        animateProfileDrawer(1f);
    }

    private void closeProfileDrawer() {
        if (!drawerOpen) return;
        drawerOpen = false;
        animateProfileDrawer(0f);
    }

    private void animateProfileDrawer(float target) {
        if (drawerMotion != null) drawerMotion.cancel();
        float start = drawerProgress;
        drawerMotion = AnimationManager.play(240, Easing.EASE_IN_OUT, progress -> {
            drawerProgress = (float) Tween.lerp(start, target, progress);
            profileDrawer.setLocation(overlay.getWidth() - Math.round(profileDrawer.getWidth() * drawerProgress), 0);
            dimmer.repaint();
        }, () -> {
            if (drawerOpen) {
                profileDrawer.onOpened();
            } else {
                profileDrawer.setVisible(false);
                dimmer.setVisible(false);
                profileButton.requestFocusInWindow();
            }
        });
    }

    private void refreshRestoredData() {
        for (AppEventBus.Kind kind : AppEventBus.Kind.values()) AppEventBus.publish(kind);
    }

    private boolean canOpenPage(String page) {
        return !"OPERATOR".equalsIgnoreCase(login.namaRole()) || List.of("Dashboard", "Penjualan", "Data Barang").contains(page);
    }

    private void showPage(String page) {
        if (page == null || !canOpenPage(page)) return;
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
        boolean changedPage = currentPage != null && !currentPage.equals(page);
        currentPage = page;
        pageTitle.setText(page);
        pageSubtitle.setText(switch (page) {
            case "Dashboard" -> "Ringkasan stok dan transaksi";
            case "Kategori" -> "Kelola kategori barang";
            case "Supplier" -> "Kelola data pemasok barang bengkel";
            case "Data Barang" -> "OPERATOR".equalsIgnoreCase(login.namaRole())
                    ? "Lihat barang dan stok" : "Kelola barang, harga, dan stok minimum";
            case "Penjualan" -> "Catat penjualan dan pantau barang keluar";
            case "Pembelian" -> "Catat pembelian dan pantau barang masuk";
            case "Mutasi Stok" -> "Riwayat keluar-masuk setiap barang";
            case "Penyesuaian Stok" -> "Samakan stok di aplikasi dengan hitungan fisik di rak";
            default -> "Kelola " + page.toLowerCase(java.util.Locale.forLanguageTag("id-ID")) + ".";
        });
        cardLayout.show(cards, page);
        if (changedPage) {
            if (pageMotion != null) pageMotion.cancel();
            pageMotion = AnimationManager.play(200, Easing.EASE_OUT, progress -> {
                pageProgress = (float) progress;
                cards.repaint();
            }, () -> { });
        }
        BasePagePanel shown = pagePanels.get(page);
        if (shown != null) shown.onPageShown();
        navigationButtons.stream().filter(button -> page.equals(button.getActionCommand())).findFirst()
                .ifPresent(button -> button.setSelected(true));
    }

    private void logout() {
        if (loggingOut || !ConfirmDialog.confirm(this, "Keluar dari aplikasi?",
                "Pastikan transaksi sudah disimpan. Sesi Anda akan diakhiri.", "Keluar", true)) return;
        loggingOut = true;
        profileDrawer.setLogoutEnabled(false);
        new SwingTask<>(() -> {
            authApi.logout();
            return null;
        }, result -> {
            session.clear();
            Toast.show(getLayeredPane(), "Sesi berhasil diakhiri.", Toast.Type.INFO);
            onLogout.accept(null);
        }, throwable -> {
            if (!isDisplayable()) return;
            if (throwable instanceof ApiException apiException) {
                if (apiException.status() == 401) return;
                MessageDialog.error(this, apiException);
            } else {
                MessageDialog.error(this, "Tidak dapat keluar dari server. Periksa koneksi lalu coba lagi.");
            }
        }, () -> {
            loggingOut = false;
            profileDrawer.setLogoutEnabled(true);
        }).execute();
    }

    @Override public void dispose() {
        if (drawerMotion != null) drawerMotion.cancel();
        if (pageMotion != null) pageMotion.cancel();
        if (connectionMotion != null) connectionMotion.cancel();
        if (subscriptions != null) {
            try {
                subscriptions.close();
            } catch (Exception exception) {
                System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING, "Gagal melepas listener tampilan", exception);
            }
            subscriptions = null;
        }
        super.dispose();
    }

    private record MenuItem(String label, String page) { }

    private final List<JToggleButton> navigationButtons = new ArrayList<>();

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
            int drawerWidth = Math.min(UIScale.scale(UiSpacing.PROFILE_DRAWER_WIDTH + UiSpacing.DRAWER_SHADOW_WIDTH), width);
            content.setBounds(0, 0, width, height);
            shade.setBounds(0, 0, width, height);
            drawer.setBounds(width - Math.round(drawerWidth * drawerProgress), 0, drawerWidth, height);
        }
    }

}
