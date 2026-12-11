package com.bengkel.inventory.desktop;

import com.bengkel.inventory.desktop.api.ApiClient;
import com.bengkel.inventory.desktop.api.AuthApi;
import com.bengkel.inventory.desktop.config.BengkelLaf;
import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.session.UserSession;
import com.bengkel.inventory.desktop.ui.MainFrame;
import com.bengkel.inventory.desktop.ui.component.TableStyle;
import com.bengkel.inventory.desktop.ui.login.LoginFrame;
import com.bengkel.inventory.desktop.util.MessageDialog;
import com.formdev.flatlaf.FlatLaf;
import java.awt.EventQueue;
import java.io.IOException;
import javax.swing.JFrame;
import javax.swing.UIManager;

public final class BengkelDesktopApp {

    private ClientConfig config;
    private UserSession session;
    private ApiClient apiClient;
    private AuthApi authApi;
    private JFrame activeFrame;

    private BengkelDesktopApp() {
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        EventQueue.invokeLater(() -> new BengkelDesktopApp().start());
    }

    private void start() {
        try {
            FlatLaf.registerCustomDefaultsSource("com.bengkel.inventory.desktop.theme");
            UIManager.setLookAndFeel(new BengkelLaf());
            TableStyle.installDefaults();
            config = ClientConfig.load();
            session = new UserSession();
            apiClient = new ApiClient(config, session, this::sessionExpired);
            authApi = new AuthApi(apiClient);
            showLogin();
        } catch (IOException | RuntimeException | javax.swing.UnsupportedLookAndFeelException exception) {
            MessageDialog.error(null, "Aplikasi tidak dapat dimulai. Periksa konfigurasi client.properties.");
        }
    }

    private void showLogin() {
        closeActiveFrame();
        try {
            config = ClientConfig.load();
        } catch (IOException exception) {
            MessageDialog.error(null, "Konfigurasi client tidak dapat dibaca.");
            return;
        }
        LoginFrame loginFrame = new LoginFrame(authApi, session, this::showMain);
        activeFrame = loginFrame;
        loginFrame.setVisible(true);
    }

    private void showMain(AuthApi.LoginData login) {
        closeActiveFrame();
        MainFrame mainFrame = new MainFrame(authApi, apiClient, session, login, ignored -> showLogin());
        activeFrame = mainFrame;
        mainFrame.setVisible(true);
    }

    private void sessionExpired() {
        EventQueue.invokeLater(() -> {
            MessageDialog.error(activeFrame, "Sesi berakhir, silakan masuk kembali.");
            showLogin();
        });
    }

    private void closeActiveFrame() {
        if (activeFrame != null) {
            activeFrame.dispose();
        }
    }
}
