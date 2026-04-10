package launcher;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.net.URL;

public class Main extends Application {

    private static TrayIcon trayIcon;

    @Override
    public void start(Stage primaryStage) {
        // Show splash first, then launcher
        SplashScreen splash = new SplashScreen();
        splash.show(() -> {
            LauncherUI ui = new LauncherUI(primaryStage);
            ui.show();
            setupTrayIcon(primaryStage);
        });
    }

    // ─── SYSTEM TRAY ──────────────────────────────────────────────────────────

    private void setupTrayIcon(Stage stage) {
        if (!SystemTray.isSupported()) return;
        try {
            Platform.setImplicitExit(false);

            // Generate tray icon image
            BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = img.createGraphics();
            if (g != null) {
                g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new java.awt.Color(0x0d0d2b));
                g.fillOval(0, 0, 16, 16);
                g.setColor(new java.awt.Color(0x7c3aed));
                g.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 10));
                g.drawString("O", 3, 12);
                g.dispose();
            }

            PopupMenu popup = new PopupMenu();

            MenuItem showItem = new MenuItem("Pokaż launcher");
            showItem.addActionListener(e -> Platform.runLater(() -> {
                stage.show();
                stage.toFront();
            }));

            MenuItem hideItem = new MenuItem("Ukryj launcher");
            hideItem.addActionListener(e -> Platform.runLater(stage::hide));

            MenuItem exitItem = new MenuItem("Zamknij");
            exitItem.addActionListener(e -> {
                SystemTray.getSystemTray().remove(trayIcon);
                Platform.exit();
                System.exit(0);
            });

            popup.add(showItem);
            popup.add(hideItem);
            popup.addSeparator();
            popup.add(exitItem);

            trayIcon = new TrayIcon(img, "OnyxClient", popup);
            trayIcon.setImageAutoSize(true);
            trayIcon.addActionListener(e -> Platform.runLater(() -> {
                stage.show();
                stage.toFront();
            }));

            SystemTray.getSystemTray().add(trayIcon);

            // Minimize to tray instead of closing
            stage.setOnCloseRequest(e -> {
                e.consume();
                stage.hide();
                trayIcon.displayMessage("OnyxClient", "Launcher działa w tle", TrayIcon.MessageType.INFO);
            });

        } catch (Exception e) {
            System.err.println("[Tray] " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
