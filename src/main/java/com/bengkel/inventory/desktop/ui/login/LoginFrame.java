package com.bengkel.inventory.desktop.ui.login;

import com.bengkel.inventory.desktop.api.ApiClient;
import com.bengkel.inventory.desktop.api.ApiException;
import com.bengkel.inventory.desktop.api.AuthApi;
import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.session.UserSession;
import com.bengkel.inventory.desktop.util.SwingTask;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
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
    private ClientConfig config;
    private final ApiClient apiClient;
    private final Consumer<AuthApi.LoginData> onLogin;
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JLabel error = new JLabel(" ");
    private final JButton submit = new JButton("Masuk");

    public LoginFrame(AuthApi authApi, UserSession session, ClientConfig config, ApiClient apiClient,
            Consumer<AuthApi.LoginData> onLogin) {
        super("Masuk — Inventaris Bengkel");
        this.authApi = authApi;
        this.session = session;
        this.config = config;
        this.apiClient = apiClient;
        this.onLogin = onLogin;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 640));
        setSize(1120, 720);
        setContentPane(buildContent());
        getRootPane().setDefaultButton(submit);
        setLocationRelativeTo(null);
        SwingUtilities.invokeLater(username::requestFocusInWindow);
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(UiColors.BG_SURFACE);
        InventoryHero hero = new InventoryHero();
        root.add(hero);

        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(UiColors.BG_APP);
        JPanel card = new JPanel(new BorderLayout(UiSpacing.LG, UiSpacing.LG));
        card.setBackground(UiColors.BG_SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiColors.BORDER),
                BorderFactory.createEmptyBorder(UiSpacing.XL, UiSpacing.XL, UiSpacing.LG, UiSpacing.XL)));
        card.setPreferredSize(new Dimension(440, 420));
        card.add(buildBrand(), BorderLayout.NORTH);
        card.add(buildForm(), BorderLayout.CENTER);
        right.add(card);
        root.add(right);
        return root;
    }

    private JPanel buildBrand() {
        JPanel brand = new JPanel(new java.awt.GridLayout(0, 1, 0, UiSpacing.XS));
        brand.setOpaque(false);
        JLabel icon = new JLabel(new FlatSVGIcon("com/bengkel/inventory/desktop/icons/wrench.svg", 30, 30));
        icon.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel title = new JLabel("Inventaris Bengkel", SwingConstants.CENTER);
        title.setFont(UiTypography.SECTION_TITLE);
        title.setForeground(UiColors.PRIMARY);
        JLabel subtitle = new JLabel("Masuk untuk melanjutkan", SwingConstants.CENTER);
        subtitle.setFont(UiTypography.BODY);
        subtitle.setForeground(UiColors.TEXT_SECONDARY);
        brand.add(icon);
        brand.add(title);
        brand.add(subtitle);
        return brand;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, UiSpacing.XS, 0);
        addLabel(form, c, "Nama Pengguna *");
        c.gridy++;
        username.setFont(UiTypography.BODY);
        username.setPreferredSize(new Dimension(360, 36));
        username.getAccessibleContext().setAccessibleName("Nama Pengguna");
        form.add(username, c);
        c.gridy++;
        c.insets = new Insets(UiSpacing.MD, 0, UiSpacing.XS, 0);
        addLabel(form, c, "Kata Sandi *");
        c.gridy++;
        c.insets = new Insets(0, 0, UiSpacing.SM, 0);
        password.setFont(UiTypography.BODY);
        password.setPreferredSize(new Dimension(360, 36));
        password.getAccessibleContext().setAccessibleName("Kata Sandi");
        form.add(password, c);
        c.gridy++;
        error.setFont(UiTypography.SMALL);
        error.setForeground(UiColors.DANGER);
        form.add(error, c);
        c.gridy++;
        c.insets = new Insets(UiSpacing.MD, 0, 0, 0);
        submit.setFont(UiTypography.BODY);
        submit.setPreferredSize(new Dimension(360, 38));
        submit.addActionListener(event -> login());
        form.add(submit, c);
        c.gridy++;
        JButton serverSettings = new JButton("Pengaturan server");
        serverSettings.setBorderPainted(false);
        serverSettings.setContentAreaFilled(false);
        serverSettings.setForeground(UiColors.PRIMARY);
        serverSettings.setHorizontalAlignment(JButton.LEFT);
        serverSettings.addActionListener(event -> {
            ServerSettingsDialog dialog = new ServerSettingsDialog(this, config, apiClient);
            dialog.setVisible(true);
            if (dialog.savedConfig() != null) {
                config = dialog.savedConfig();
            }
        });
        form.add(serverSettings, c);
        return form;
    }

    private void addLabel(JPanel form, GridBagConstraints constraints, String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTypography.BODY);
        label.setForeground(UiColors.TEXT_PRIMARY);
        form.add(label, constraints);
    }

    private void login() {
        String user = username.getText().trim();
        String pass = new String(password.getPassword());
        if (user.isBlank() || pass.isBlank()) {
            error.setText("Nama pengguna dan kata sandi wajib diisi.");
            return;
        }
        error.setText(" ");
        submit.setEnabled(false);
        submit.setText("Memeriksa...");
        new SwingTask<>(() -> authApi.login(user, pass), result -> {
            session.start(result.accessToken(), result.username(), result.namaRole());
            onLogin.accept(result);
        }, throwable -> {
            if (throwable instanceof ApiException apiException) {
                error.setText(apiException.code().equals("INVALID_CREDENTIALS")
                        ? "Nama pengguna atau kata sandi salah." : apiException.getMessage());
            } else {
                error.setText("Tidak dapat masuk. Periksa koneksi server.");
            }
        }, () -> {
            password.setText("");
            submit.setText("Masuk");
            submit.setEnabled(true);
        }).execute();
    }

    private static final class InventoryHero extends JPanel {

        private final BufferedImage image = loadImage();

        private InventoryHero() {
            super(new BorderLayout());
            setBackground(UiColors.SIDEBAR_BG);
            JPanel caption = new JPanel(new BorderLayout(UiSpacing.MD, UiSpacing.SM));
            caption.setOpaque(false);
            caption.setBorder(BorderFactory.createEmptyBorder(UiSpacing.XL, UiSpacing.XL, UiSpacing.XL, UiSpacing.XL));
            JLabel logo = new JLabel(new FlatSVGIcon("com/bengkel/inventory/desktop/icons/wrench.svg", 32, 32));
            JLabel name = new JLabel("Inventaris Bengkel");
            name.setFont(UiTypography.PAGE_TITLE);
            name.setForeground(Color.WHITE);
            JLabel tagline = new JLabel("Stok rapi, operasional lebih lancar.");
            tagline.setFont(UiTypography.BODY);
            tagline.setForeground(Color.WHITE);
            JPanel text = new JPanel(new java.awt.GridLayout(0, 1, 0, UiSpacing.XS));
            text.setOpaque(false);
            text.add(name);
            text.add(tagline);
            caption.add(logo, BorderLayout.WEST);
            caption.add(text, BorderLayout.CENTER);
            add(caption, BorderLayout.SOUTH);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (image == null) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            double scale = Math.max((double) getWidth() / image.getWidth(), (double) getHeight() / image.getHeight());
            int width = (int) Math.ceil(image.getWidth() * scale);
            int height = (int) Math.ceil(image.getHeight() * scale);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(image, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
            g.setColor(new Color(UiColors.SIDEBAR_BG.getRed(), UiColors.SIDEBAR_BG.getGreen(), UiColors.SIDEBAR_BG.getBlue(), 135));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }

        private static BufferedImage loadImage() {
            // Image reference: https://images.unsplash.com/photo-1587293852726-70cdb56c2866 (Unsplash License).
            try (var input = LoginFrame.class.getResourceAsStream(
                    "/com/bengkel/inventory/desktop/images/inventory-warehouse.jpg")) {
                return input == null ? null : ImageIO.read(input);
            } catch (IOException exception) {
                System.getLogger(LoginFrame.class.getName()).log(System.Logger.Level.WARNING,
                        "Gambar halaman Masuk tidak dapat dibaca", exception);
                return null;
            }
        }
    }
}
