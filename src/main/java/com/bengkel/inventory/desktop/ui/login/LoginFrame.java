package com.bengkel.inventory.desktop.ui.login;

import com.bengkel.inventory.desktop.ui.component.WindowSizing;
import com.bengkel.inventory.desktop.api.ApiClient;
import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.AuthApi;
import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.ui.component.PillButton;
import com.bengkel.inventory.desktop.ui.component.PlainText;
import java.util.Arrays;
import com.bengkel.inventory.desktop.ui.component.RoundedPanel;
import com.bengkel.inventory.desktop.ui.component.ScrimDialog;
import com.formdev.flatlaf.util.UIScale;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.session.UserSession;
import com.bengkel.inventory.desktop.util.ImageUtil;
import com.bengkel.inventory.desktop.util.SwingTask;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class LoginFrame extends JFrame {

    private final AuthApi authApi;
    private final UserSession session;
    private final Consumer<AuthApi.LoginData> onLogin;
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final char passwordEchoChar = password.getEchoChar();
    private final JPanel errorBanner = new JPanel(new BorderLayout(UiSpacing.SM, 0));
    private final JLabel error = PlainText.label("");
    private final JButton submit = new JButton("Login");
    private final JButton settings = new JButton("Pengaturan server");

    public LoginFrame(AuthApi authApi, ApiClient apiClient, UserSession session, Consumer<AuthApi.LoginData> onLogin,
            Consumer<ClientConfig> onSettings) {
        super("Login — Inventaris Bengkel");
        this.authApi = authApi;
        this.session = session;
        this.onLogin = onLogin;
        PillButton.style(settings, "link");
        settings.setFont(UiTypography.SMALL);
        settings.addActionListener(event -> ScrimDialog.show(new ServerSettingsDialog(this, apiClient.config(), onSettings)));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(WindowSizing.withinScreen(this, UiSpacing.LOGIN_WINDOW_MIN_WIDTH, UiSpacing.LOGIN_WINDOW_MIN_HEIGHT));
        setSize(WindowSizing.withinScreen(this, UiSpacing.LOGIN_WINDOW_WIDTH, UiSpacing.LOGIN_WINDOW_HEIGHT));
        setContentPane(buildContent());
        getRootPane().setDefaultButton(submit);
        getRootPane().putClientProperty("JComponent.arc", UiSpacing.CARD_RADIUS);
        setLocationRelativeTo(null);
        SwingUtilities.invokeLater(username::requestFocusInWindow);
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(UiColors.BG_SURFACE);
        root.add(new InventoryHero());
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(UiColors.BG_APP);
        JPanel card = new RoundedPanel(UiColors.BG_SURFACE, UiMetrics.PANEL_RADIUS) {
            @Override public Dimension getPreferredSize() {
                return new Dimension(UIScale.scale(UiSpacing.LOGIN_CARD_WIDTH), super.getPreferredSize().height);
            }
        };
        card.setLayout(new BorderLayout(0, UIScale.scale(UiSpacing.SM)));
        int padding = UIScale.scale(UiSpacing.LOGIN_CARD_PADDING);
        card.setBorder(BorderFactory.createEmptyBorder(padding, padding,
                padding + UIScale.scale(UiMetrics.SHADOW_DEPTH), padding));
        card.add(buildBrand(), BorderLayout.NORTH);
        card.add(buildForm(), BorderLayout.CENTER);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(UiSpacing.MD, UiSpacing.SM, UiSpacing.MD, UiSpacing.SM);
        right.add(card, constraints);
        root.add(right);
        return root;
    }

    private JPanel buildBrand() {
        JPanel brand = new JPanel(new BorderLayout(0, UIScale.scale(UiSpacing.XS)));
        brand.setOpaque(false);
        JLabel logo = new JLabel(ImageUtil.logo(UIScale.scale(UiSpacing.LOGO_LOGIN_HEIGHT)));
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel title = new JLabel("Login", SwingConstants.CENTER);
        title.setFont(UiTypography.LOGIN_TITLE);
        title.setForeground(UiColors.TEXT_PRIMARY);
        brand.add(logo, BorderLayout.NORTH);
        brand.add(title, BorderLayout.SOUTH);
        return brand;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, UiSpacing.XS, 0);
        addLabel(form, c, "Nama Pengguna");
        c.gridy++; username.setFont(UiTypography.BODY); styleInput(username);
        username.getAccessibleContext().setAccessibleName("Nama Pengguna");
        form.add(username, c);
        c.gridy++; c.insets = new Insets(UiSpacing.SM, 0, UiSpacing.XS, 0);
        addLabel(form, c, "Kata Sandi");
        c.gridy++; c.insets = new Insets(0, 0, UiSpacing.SM, 0);
        password.setFont(UiTypography.BODY); styleInput(password);
        password.getAccessibleContext().setAccessibleName("Kata Sandi");
        form.add(password, c);

        c.gridy++; c.insets = new Insets(0, 0, UiSpacing.SM, 0);
        errorBanner.setBackground(UiColors.DANGER_BG);
        errorBanner.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiColors.DANGER_BORDER),
                BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.SM, UiSpacing.SM, UiSpacing.SM)));
        error.setFont(UiTypography.SMALL);
        error.setForeground(UiColors.DANGER);
        errorBanner.add(error, BorderLayout.CENTER);
        errorBanner.setVisible(false);
        form.add(errorBanner, c);

        c.gridy++; c.insets = new Insets(0, 0, 0, 0);
        submit.setFont(UiTypography.BODY.deriveFont(Font.BOLD));
        PillButton.style(submit, "primary");
        submit.setPreferredSize(new Dimension(0, UIScale.scale(UiSpacing.BUTTON_HEIGHT)));
        submit.setToolTipText("Login ke aplikasi");
        submit.addActionListener(event -> login());
        form.add(submit, c);

        c.gridy++; c.insets = new Insets(UiSpacing.SM, 0, 0, 0);
        c.fill = GridBagConstraints.NONE;
        form.add(settings, c);

        password.addActionListener(event -> login());
        return form;
    }

    private void styleInput(JComponent field) {
        field.setPreferredSize(new Dimension(0, UIScale.scale(UiSpacing.INPUT_HEIGHT)));
        field.putClientProperty(com.formdev.flatlaf.FlatClientProperties.STYLE, "arc:" + UiMetrics.FORM_RADIUS);
    }

    private void addLabel(JPanel form, GridBagConstraints constraints, String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTypography.BODY);
        label.setForeground(UiColors.TEXT_PRIMARY);
        form.add(label, constraints);
    }

    private void login() {
        if (!submit.isEnabled()) return;
        String user = username.getText().trim();
        char[] pass = password.getPassword();
        if (user.isBlank() || java.nio.CharBuffer.wrap(pass).chars().allMatch(Character::isWhitespace)) {
            Arrays.fill(pass, '\0');
            showError("Nama pengguna dan kata sandi wajib diisi.");
            return;
        }
        errorBanner.setVisible(false);
        setBusy(true);
        new SwingTask<>(() -> {
            try {
                return authApi.login(user, pass);
            } finally {
                Arrays.fill(pass, '\0');
            }
        }, result -> {
            session.start(result.accessToken(), result.username(), result.namaRole());
            onLogin.accept(result);
        }, throwable -> {
            if (throwable instanceof ApiException apiException) {
                showError(apiException.code().equals("INVALID_CREDENTIALS")
                        ? "Nama pengguna atau kata sandi salah." : apiException.getMessage());
            } else showError("Tidak dapat masuk. Periksa koneksi server.");
        }, () -> {
            password.setText("");
            password.setEchoChar(passwordEchoChar);
            setBusy(false);
        }).execute();
    }

    private void setBusy(boolean busy) {
        username.setEnabled(!busy); password.setEnabled(!busy);
        submit.setEnabled(!busy);
        settings.setEnabled(!busy);
        submit.setText(busy ? "Memproses…" : "Login");
    }

    private void showError(String message) {
        error.setText(message);
        errorBanner.setVisible(true);
        revalidate(); repaint();
    }

    private static final class InventoryHero extends JPanel {
        private final BufferedImage image = loadImage();
        private InventoryHero() {
            super(new BorderLayout());
            setBackground(UiColors.PRIMARY_DARK);
            JPanel caption = new JPanel(new BorderLayout(UiSpacing.MD, UiSpacing.SM));
            caption.setOpaque(false);
            caption.setBorder(BorderFactory.createEmptyBorder(UiSpacing.XL, UiSpacing.XL, UiSpacing.XL, UiSpacing.XL));
            JLabel logo = new JLabel(ImageUtil.logo(UIScale.scale(UiSpacing.LOGO_SIDEBAR_SIZE)));
            JPanel text = new JPanel(new GridLayout(0, 1, 0, UiSpacing.XS)); text.setOpaque(false);
            JLabel name = new JLabel("Inventaris Bengkel"); name.setFont(UiTypography.HERO_TITLE); name.setForeground(UiColors.ON_PRIMARY);
            JLabel tagline = new JLabel("Stok rapi, operasional lebih lancar."); tagline.setFont(UiTypography.SMALL); tagline.setForeground(UiColors.ON_PRIMARY);
            text.add(name); text.add(tagline);
            caption.add(logo, BorderLayout.WEST); caption.add(text, BorderLayout.CENTER);
            add(caption, BorderLayout.SOUTH);
        }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            if (image != null) {
                double factor = Math.max((double) getWidth() / image.getWidth(), (double) getHeight() / image.getHeight());
                int width = (int) Math.ceil(image.getWidth() * factor); int height = (int) Math.ceil(image.getHeight() * factor);
                g.drawImage(image, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
            }
            g.setColor(UiColors.LOGIN_OVERLAY);
            g.fillRect(0, 0, getWidth(), getHeight()); g.dispose();
        }
        private static BufferedImage loadImage() {
            try (var input = LoginFrame.class.getResourceAsStream("/com/bengkel/inventory/desktop/images/inventory-warehouse.jpg")) {
                return input == null ? null : ImageIO.read(input);
            } catch (IOException exception) {
                System.getLogger(LoginFrame.class.getName()).log(System.Logger.Level.WARNING,
                        "Gambar halaman Masuk tidak dapat dibaca", exception);
                return null;
            }
        }
    }
}
