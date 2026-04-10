package launcher;

import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class LauncherUI {

    private final Stage stage;
    private double xOffset = 0;
    private double yOffset = 0;
    private boolean isPremium = false;
    private String loggedInUser = null;
    private String savedVersion = "1.8.9  — PVP Classic";
    private String themeColor   = "#7c3aed"; // default purple
    private StackPane root;

    // Sidebar nav state
    private String activeSection = "home";
    private BorderPane mainLayout;
    
    // Update checker
    private UpdateChecker.UpdateInfo availableUpdate = null;

    public LauncherUI(Stage stage) {
        this.stage = stage;
    }

    public void show() {
        root = new StackPane();
        root.setPrefSize(1100, 660);
        root.getChildren().add(createAnimatedBackground());
        root.getChildren().add(createParticleOverlay());

        // Check saved session
        String[] session = AccountManager.loadSession();
        themeColor = SafeUtils.safe(AccountManager.loadTheme(), "#7c3aed");
        if (session != null && session.length >= 3) {
            loggedInUser = SafeUtils.safe(session[0], "Gracz");
            isPremium    = Boolean.parseBoolean(SafeUtils.safe(session[1], "false"));
            savedVersion = SafeUtils.safe(session[2], "1.8.9  — PVP Classic");
            showMainScreen();
            // Apply saved background
            String bg = AccountManager.loadBackground();
            if (bg != null) applyCustomBackground(bg);
        } else {
            showLoginScreen();
        }
        
        // Sprawdź aktualizacje w tle
        Thread.ofVirtual().start(() -> {
            availableUpdate = UpdateChecker.checkForUpdates();
            if (availableUpdate != null && availableUpdate.isNewer) {
                javafx.application.Platform.runLater(() -> {
                    if (mainLayout != null) {
                        showUpdateNotification();
                    }
                });
            }
        });

        root.setOnMousePressed(e -> { xOffset = e.getSceneX(); yOffset = e.getSceneY(); });
        root.setOnMouseDragged(e -> { stage.setX(e.getScreenX() - xOffset); stage.setY(e.getScreenY() - yOffset); });

        Scene scene = new Scene(root, 1100, 660);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(getClass().getResource("/styles/launcher.css").toExternalForm());

        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setTitle("OnyxClient Launcher");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();

        FadeTransition fadeIn = new FadeTransition(Duration.millis(700), root);
        fadeIn.setFromValue(0); fadeIn.setToValue(1); fadeIn.play();
    }

    // ─── UPDATE NOTIFICATION ──────────────────────────────────────────────────

    private void showUpdateNotification() {
        if (availableUpdate == null || !availableUpdate.isNewer) return;
        
        // Sprawdź czy powiadomienie już istnieje
        if (mainLayout.getChildren().stream().anyMatch(n -> n.getId() != null && n.getId().equals("updateNotification"))) {
            return;
        }
        
        VBox notification = new VBox(10);
        notification.setId("updateNotification");
        notification.setPadding(new Insets(14, 18, 14, 18));
        notification.setMaxWidth(380);
        notification.setStyle(
            "-fx-background-color: rgba(124,58,237,0.15);" +
            "-fx-background-radius: 12;" +
            "-fx-border-color: rgba(124,58,237,0.5);" +
            "-fx-border-width: 2;" +
            "-fx-border-radius: 12;"
        );
        DropShadow glow = new DropShadow();
        glow.setColor(Color.web("#7c3aed", 0.4));
        glow.setRadius(20);
        notification.setEffect(glow);
        
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        
        Label icon = new Label("🔔");
        icon.setFont(Font.font("Arial", 20));
        
        VBox textBox = new VBox(2);
        HBox.setHgrow(textBox, Priority.ALWAYS);
        
        Label titleLbl = new Label("Dostępna aktualizacja!");
        titleLbl.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        titleLbl.setTextFill(Color.WHITE);
        
        Label versionLbl = new Label("Wersja " + availableUpdate.version + " jest dostępna (aktualna: " + UpdateChecker.CURRENT_VERSION + ")");
        versionLbl.setFont(Font.font("Arial", 11));
        versionLbl.setTextFill(Color.web("#c4b5fd"));
        versionLbl.setWrapText(true);
        
        textBox.getChildren().addAll(titleLbl, versionLbl);
        
        Button closeBtn = new Button("✕");
        closeBtn.setPrefSize(24, 24);
        closeBtn.setCursor(Cursor.HAND);
        closeBtn.setStyle(
            "-fx-background-color: rgba(248,113,113,0.2);" +
            "-fx-border-color: rgba(248,113,113,0.4);" +
            "-fx-border-radius: 6;" +
            "-fx-background-radius: 6;" +
            "-fx-text-fill: #f87171;" +
            "-fx-font-size: 11px;"
        );
        closeBtn.setOnAction(e -> {
            mainLayout.getChildren().remove(notification);
        });
        
        header.getChildren().addAll(icon, textBox, closeBtn);
        
        // Changelog
        if (availableUpdate.changelog != null && !availableUpdate.changelog.isEmpty()) {
            Label changelogLbl = new Label("Co nowego:");
            changelogLbl.setFont(Font.font("Arial", FontWeight.BOLD, 11));
            changelogLbl.setTextFill(Color.web("#a78bfa"));
            
            Label changelogText = new Label(availableUpdate.changelog);
            changelogText.setFont(Font.font("Arial", 10));
            changelogText.setTextFill(Color.web("#888899"));
            changelogText.setWrapText(true);
            changelogText.setMaxWidth(340);
            
            notification.getChildren().addAll(header, changelogLbl, changelogText);
        } else {
            notification.getChildren().add(header);
        }
        
        // Przyciski
        HBox btnRow = new HBox(8);
        btnRow.setAlignment(Pos.CENTER);
        
        Button updateBtn = new Button("⬇  Zaktualizuj teraz");
        updateBtn.setPrefWidth(180);
        updateBtn.setPrefHeight(36);
        updateBtn.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        updateBtn.setCursor(Cursor.HAND);
        updateBtn.setStyle(getBtnStyle());
        updateBtn.setOnMouseEntered(e -> updateBtn.setStyle(getBtnHoverStyle()));
        updateBtn.setOnMouseExited(e -> updateBtn.setStyle(getBtnStyle()));
        
        Button laterBtn = new Button("Później");
        laterBtn.setPrefWidth(100);
        laterBtn.setPrefHeight(36);
        laterBtn.setCursor(Cursor.HAND);
        laterBtn.setStyle(
            "-fx-background-color: rgba(255,255,255,0.08);" +
            "-fx-border-color: rgba(255,255,255,0.2);" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-text-fill: #888899;"
        );
        laterBtn.setOnAction(e -> {
            mainLayout.getChildren().remove(notification);
        });
        
        updateBtn.setOnAction(e -> {
            performUpdate(notification, updateBtn);
        });
        
        btnRow.getChildren().addAll(updateBtn, laterBtn);
        notification.getChildren().add(btnRow);
        
        // Pozycjonowanie - prawy górny róg
        StackPane.setAlignment(notification, Pos.TOP_RIGHT);
        StackPane.setMargin(notification, new Insets(60, 20, 0, 0));
        
        mainLayout.getChildren().add(notification);
        
        // Animacja wejścia
        notification.setOpacity(0);
        notification.setTranslateX(50);
        FadeTransition fade = new FadeTransition(Duration.millis(400), notification);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
        
        TranslateTransition slide = new TranslateTransition(Duration.millis(400), notification);
        slide.setFromX(50);
        slide.setToX(0);
        slide.play();
    }

    private void performUpdate(VBox notification, Button updateBtn) {
        if (availableUpdate == null || availableUpdate.downloadUrl == null) {
            showErrorDialog("Błąd", "Nie można pobrać aktualizacji - brak URL pobierania.");
            return;
        }
        
        // Wyłącz przycisk
        updateBtn.setDisable(true);
        updateBtn.setText("Pobieranie...");
        
        // Progress bar
        ProgressBar progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(340);
        progressBar.setPrefHeight(6);
        progressBar.setStyle(
            "-fx-accent: #7c3aed;" +
            "-fx-background-color: rgba(255,255,255,0.06);" +
            "-fx-background-radius: 4;"
        );
        
        Label statusLbl = new Label("Przygotowywanie...");
        statusLbl.setFont(Font.font("Arial", 10));
        statusLbl.setTextFill(Color.web("#888899"));
        
        notification.getChildren().addAll(progressBar, statusLbl);
        
        // Pobierz w tle
        Thread.ofVirtual().start(() -> {
            boolean success = UpdateChecker.downloadAndInstall(
                availableUpdate.downloadUrl,
                (progress, status) -> {
                    javafx.application.Platform.runLater(() -> {
                        progressBar.setProgress(progress);
                        statusLbl.setText(status);
                    });
                }
            );
            
            javafx.application.Platform.runLater(() -> {
                if (success) {
                    showRestartDialog();
                } else {
                    updateBtn.setDisable(false);
                    updateBtn.setText("⬇  Zaktualizuj teraz");
                    statusLbl.setText("❌ Błąd pobierania. Spróbuj ponownie.");
                    statusLbl.setTextFill(Color.web("#f87171"));
                }
            });
        });
    }

    private void showRestartDialog() {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initOwner(stage);
        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);

        VBox card = new VBox(16);
        card.setPrefWidth(420);
        card.setPadding(new Insets(28, 28, 28, 28));
        card.setStyle(
            "-fx-background-color: rgba(12,8,28,0.97);" +
            "-fx-background-radius: 16;" +
            "-fx-border-color: rgba(124,58,237,0.5);" +
            "-fx-border-width: 2;" +
            "-fx-border-radius: 16;"
        );
        DropShadow ds = new DropShadow();
        ds.setColor(Color.web("#7c3aed", 0.4));
        ds.setRadius(30);
        card.setEffect(ds);

        Label icon = new Label("✅");
        icon.setFont(Font.font(40));
        icon.setAlignment(Pos.CENTER);
        card.setAlignment(Pos.CENTER);

        Label title = new Label("Aktualizacja zakończona!");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        title.setTextFill(Color.web("#4ade80"));
        title.setAlignment(Pos.CENTER);

        Label sub = new Label("Uruchom launcher ponownie aby zastosować zmiany.");
        sub.setFont(Font.font("Arial", 12));
        sub.setTextFill(Color.web("#c4b5fd"));
        sub.setWrapText(true);
        sub.setAlignment(Pos.CENTER);

        HBox btnRow = new HBox(10);
        btnRow.setAlignment(Pos.CENTER);

        Button restartBtn = new Button("🔄  Uruchom ponownie");
        restartBtn.setPrefWidth(180);
        restartBtn.setPrefHeight(40);
        restartBtn.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        restartBtn.setCursor(Cursor.HAND);
        restartBtn.setStyle(getBtnStyle());
        restartBtn.setOnMouseEntered(e -> restartBtn.setStyle(getBtnHoverStyle()));
        restartBtn.setOnMouseExited(e -> restartBtn.setStyle(getBtnStyle()));
        restartBtn.setOnAction(e -> {
            restartLauncher();
        });

        Button laterBtn = new Button("Później");
        laterBtn.setPrefWidth(100);
        laterBtn.setPrefHeight(40);
        laterBtn.setCursor(Cursor.HAND);
        laterBtn.setStyle(
            "-fx-background-color: rgba(255,255,255,0.08);" +
            "-fx-border-color: rgba(255,255,255,0.2);" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-text-fill: #888899;"
        );
        laterBtn.setOnAction(e -> dialog.close());

        btnRow.getChildren().addAll(restartBtn, laterBtn);
        card.getChildren().addAll(icon, title, sub, btnRow);

        StackPane root2 = new StackPane(card);
        root2.setStyle("-fx-background-color: rgba(0,0,0,0.7);");
        Scene scene = new Scene(root2, 420, 280);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.show();
    }

    private void restartLauncher() {
        try {
            // Znajdź ścieżkę do JAR
            String jarPath = getClass().getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI()
                .getPath();
            
            // Uruchom nową instancję
            ProcessBuilder pb = new ProcessBuilder("java", "-jar", jarPath);
            pb.start();
            
            // Zamknij aktualną instancję
            javafx.application.Platform.exit();
            System.exit(0);
            
        } catch (Exception e) {
            System.err.println("[Restart] Błąd: " + e.getMessage());
            showErrorDialog("Błąd restartu", "Nie można automatycznie uruchomić ponownie. Zamknij i uruchom launcher ręcznie.");
        }
    }

    private void showErrorDialog(String title, String message) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initOwner(stage);

        VBox card = new VBox(14);
        card.setPrefWidth(380);
        card.setPadding(new Insets(24, 24, 24, 24));
        card.setStyle(
            "-fx-background-color: rgba(12,8,28,0.97);" +
            "-fx-background-radius: 12;" +
            "-fx-border-color: rgba(248,113,113,0.4);" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 12;"
        );

        Label titleLbl = new Label("❌  " + title);
        titleLbl.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        titleLbl.setTextFill(Color.web("#f87171"));

        Label msgLbl = new Label(message);
        msgLbl.setFont(Font.font("Arial", 12));
        msgLbl.setTextFill(Color.web("#c4b5fd"));
        msgLbl.setWrapText(true);

        Button okBtn = new Button("OK");
        okBtn.setPrefWidth(100);
        okBtn.setPrefHeight(32);
        okBtn.setCursor(Cursor.HAND);
        okBtn.setStyle(getBtnStyle());
        okBtn.setOnAction(e -> dialog.close());

        card.getChildren().addAll(titleLbl, msgLbl, okBtn);
        card.setAlignment(Pos.CENTER);

        StackPane root2 = new StackPane(card);
        root2.setStyle("-fx-background-color: rgba(0,0,0,0.5);");
        Scene scene = new Scene(root2, 380, 200);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.show();
    }

    // ─── LOGIN SCREEN ─────────────────────────────────────────────────────────

    private void showLoginScreen() {
        while (root.getChildren().size() > 2) root.getChildren().remove(2);

        StackPane wrapper = new StackPane();
        wrapper.setPrefSize(1100, 660);
        wrapper.getChildren().add(createWindowControls());

        VBox card = new VBox(16);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(420); card.setMaxWidth(420);
        card.setPadding(new Insets(44, 44, 44, 44));
        card.setStyle(
            "-fx-background-color: rgba(12,8,28,0.85);" +
            "-fx-background-radius: 18;" +
            "-fx-border-color: rgba(124,58,237,0.28);" +
            "-fx-border-width: 1; -fx-border-radius: 18;"
        );
        DropShadow cs = new DropShadow(); cs.setColor(Color.web("#7c3aed",0.35)); cs.setRadius(40);
        card.setEffect(cs);

        Label logo = new Label("ONYXCLIENT");
        logo.setFont(Font.font("Arial", FontWeight.BOLD, 34));
        logo.setTextFill(Color.WHITE);
        DropShadow lg = new DropShadow(); lg.setColor(Color.web("#7c3aed",0.9)); lg.setRadius(22);
        logo.setEffect(lg);

        Label logoSub = new Label("MINECRAFT CLIENT");
        logoSub.setFont(Font.font("Arial", 11)); logoSub.setTextFill(Color.web("#a78bfa"));

        Rectangle div = new Rectangle(332, 1); div.setFill(Color.web("#7c3aed",0.3));

        HBox toggle = createToggle();
        Button premiumBtn = (Button) toggle.getChildren().get(0);
        Button crackedBtn = (Button) toggle.getChildren().get(1);

        VBox usernameBox = new VBox(6);
        Label userLbl = new Label("Nazwa gracza / Email");
        userLbl.setFont(Font.font("Arial",11)); userLbl.setTextFill(Color.web("#a78bfa"));
        TextField usernameField = new TextField();
        usernameField.setPromptText("Wpisz nick lub email...");
        usernameField.setPrefHeight(42); usernameField.setStyle(getFieldStyle());
        usernameBox.getChildren().addAll(userLbl, usernameField);

        VBox passwordBox = new VBox(6);
        Label passLbl = new Label("Hasło");
        passLbl.setFont(Font.font("Arial",11)); passLbl.setTextFill(Color.web("#a78bfa"));
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Wpisz hasło...");
        passwordField.setPrefHeight(42); passwordField.setStyle(getFieldStyle());
        passwordBox.getChildren().addAll(passLbl, passwordField);
        passwordBox.setVisible(false); passwordBox.setManaged(false);

        // Microsoft login button (only for premium)
        Button msBtn = new Button("🔷  Zaloguj przez Microsoft");
        msBtn.setPrefWidth(332); msBtn.setPrefHeight(40);
        msBtn.setFont(Font.font("Arial", FontWeight.NORMAL, 12));
        msBtn.setCursor(Cursor.HAND);
        msBtn.setStyle(
            "-fx-background-color: rgba(0,120,212,0.2);" +
            "-fx-border-color: rgba(0,120,212,0.5);" +
            "-fx-border-radius: 8; -fx-background-radius: 8;" +
            "-fx-text-fill: #60a5fa;"
        );
        msBtn.setVisible(false); msBtn.setManaged(false);
        msBtn.setOnMouseEntered(e -> msBtn.setStyle(
            "-fx-background-color: rgba(0,120,212,0.35);" +
            "-fx-border-color: rgba(0,120,212,0.8);" +
            "-fx-border-radius: 8; -fx-background-radius: 8;" +
            "-fx-text-fill: white;"
        ));
        msBtn.setOnMouseExited(e -> msBtn.setStyle(
            "-fx-background-color: rgba(0,120,212,0.2);" +
            "-fx-border-color: rgba(0,120,212,0.5);" +
            "-fx-border-radius: 8; -fx-background-radius: 8;" +
            "-fx-text-fill: #60a5fa;"
        ));
        msBtn.setOnAction(e -> {
            boolean opened = MicrosoftAuth.openBrowserLogin();
            if (opened) {
                usernameField.setPromptText("Wpisz email po zalogowaniu...");
            }
        });

        // Remember me checkbox
        CheckBox rememberMe = new CheckBox("Zapamiętaj mnie");
        rememberMe.setSelected(true);
        rememberMe.setStyle("-fx-text-fill: #6d6d8a; -fx-font-size: 11px;");
        rememberMe.setTextFill(Color.web("#6d6d8a"));

        Label statusLabel = new Label("");
        statusLabel.setFont(Font.font("Arial",11)); statusLabel.setTextFill(Color.web("#f87171"));

        Button loginBtn = new Button("ZALOGUJ SIĘ");
        loginBtn.setPrefWidth(332); loginBtn.setPrefHeight(44);
        loginBtn.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        loginBtn.setStyle(getBtnStyle()); loginBtn.setCursor(Cursor.HAND);
        DropShadow bg = new DropShadow(); bg.setColor(Color.web("#7c3aed",0.55)); bg.setRadius(14);
        loginBtn.setEffect(bg);
        loginBtn.setOnMouseEntered(e -> loginBtn.setStyle(getBtnHoverStyle()));
        loginBtn.setOnMouseExited(e -> loginBtn.setStyle(getBtnStyle()));

        // Toggle logic
        premiumBtn.setOnAction(e -> {
            isPremium = true;
            premiumBtn.setStyle(getToggleActiveStyle() + "-fx-background-radius: 8 0 0 8;");
            crackedBtn.setStyle(getToggleInactiveStyle() + "-fx-background-radius: 0 8 8 0;");
            passwordBox.setVisible(true); passwordBox.setManaged(true);
            msBtn.setVisible(true); msBtn.setManaged(true);
            usernameField.setPromptText("Wpisz email...");
        });
        crackedBtn.setOnAction(e -> {
            isPremium = false;
            crackedBtn.setStyle(getToggleActiveStyle() + "-fx-background-radius: 0 8 8 0;");
            premiumBtn.setStyle(getToggleInactiveStyle() + "-fx-background-radius: 8 0 0 8;");
            passwordBox.setVisible(false); passwordBox.setManaged(false);
            msBtn.setVisible(false); msBtn.setManaged(false);
            usernameField.setPromptText("Wpisz nick...");
        });

        loginBtn.setOnAction(e -> {
            String user = usernameField.getText().trim();
            if (user.isEmpty()) { statusLabel.setText("⚠  Wpisz nazwę gracza!"); return; }
            if (isPremium && passwordField.getText().trim().isEmpty()) { statusLabel.setText("⚠  Wpisz hasło!"); return; }
            loggedInUser = user;
            if (rememberMe.isSelected()) AccountManager.saveSession(user, isPremium, savedVersion);
            transitionToMain();
        });

        card.getChildren().addAll(logo, logoSub, div, toggle, usernameBox, passwordBox, msBtn, rememberMe, loginBtn, statusLabel);

        card.setOpacity(0); card.setTranslateY(18);
        FadeTransition fade = new FadeTransition(Duration.millis(700), card);
        fade.setFromValue(0); fade.setToValue(1); fade.setDelay(Duration.millis(200)); fade.play();
        new Timeline(
            new KeyFrame(Duration.millis(200), new KeyValue(card.translateYProperty(), 18)),
            new KeyFrame(Duration.millis(900), new KeyValue(card.translateYProperty(), 0))
        ).play();

        wrapper.getChildren().add(card);
        root.getChildren().add(wrapper);
    }

    // ─── TRANSITION ───────────────────────────────────────────────────────────

    private void transitionToMain() {
        var current = root.getChildren().get(root.getChildren().size() - 1);
        FadeTransition fo = new FadeTransition(Duration.millis(350), current);
        fo.setFromValue(1); fo.setToValue(0);
        fo.setOnFinished(e -> showMainScreen());
        fo.play();
    }

    private void transitionToLogin() {
        var current = root.getChildren().get(root.getChildren().size() - 1);
        FadeTransition fo = new FadeTransition(Duration.millis(350), current);
        fo.setFromValue(1); fo.setToValue(0);
        fo.setOnFinished(e -> showLoginScreen());
        fo.play();
    }

    // ─── MAIN SCREEN ──────────────────────────────────────────────────────────

    private void showMainScreen() {
        while (root.getChildren().size() > 2) root.getChildren().remove(2);

        mainLayout = new BorderPane();
        mainLayout.setPrefSize(1100, 660);
        mainLayout.setStyle("-fx-background-color: transparent;");
        mainLayout.setTop(createTopBar());
        mainLayout.setLeft(createSidebar());
        mainLayout.setCenter(createHomePanel());

        FadeTransition fi = new FadeTransition(Duration.millis(500), mainLayout);
        fi.setFromValue(0); fi.setToValue(1); fi.play();
        root.getChildren().add(mainLayout);
    }

    private void switchSection(String section) {
        activeSection = section;
        switch (section) {
            case "home"        -> mainLayout.setCenter(createHomePanel());
            case "mods"        -> mainLayout.setCenter(createModsPanel());
            case "settings"    -> mainLayout.setCenter(createSettingsPanel());
            case "servers"     -> mainLayout.setCenter(createServersPanel());
            case "news"        -> mainLayout.setCenter(createNewsPanel());
            case "history"     -> mainLayout.setCenter(createHistoryPanel());
            case "profiles"    -> mainLayout.setCenter(createProfilesPanel());
            case "friends"     -> mainLayout.setCenter(createFriendsPanel());
            case "screenshots" -> mainLayout.setCenter(createScreenshotsPanel());
            case "monitor"     -> mainLayout.setCenter(createMonitorPanel());
            case "leaderboard" -> mainLayout.setCenter(createLeaderboardPanel());
            case "clans"       -> mainLayout.setCenter(createClansPanel());
            case "modmanager"  -> mainLayout.setCenter(createModManagerPanel());
            case "resourcepacks"-> mainLayout.setCenter(createResourcePacksPanel());
            case "worldbackup" -> mainLayout.setCenter(createWorldBackupPanel());
            case "cosmetics"   -> mainLayout.setCenter(createCosmeticsPanel());
            case "emotes"      -> mainLayout.setCenter(createEmotesPanel());
        }
    }

    // ─── TOP BAR ──────────────────────────────────────────────────────────────

    private HBox createTopBar() {
        HBox bar = new HBox();
        bar.setPrefHeight(46);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 16, 0, 20));
        bar.setStyle("-fx-background-color: rgba(8,5,20,0.88);");

        Label logo = new Label("ONYXCLIENT");
        logo.setFont(Font.font("Arial", FontWeight.BOLD, 15));
        logo.setTextFill(Color.web("#a78bfa"));

        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        // User info + logout
        HBox userBox = new HBox(10); userBox.setAlignment(Pos.CENTER);

        // Load skin head async
        ImageView avatarView = new ImageView();
        avatarView.setFitWidth(28); avatarView.setFitHeight(28);
        avatarView.setPreserveRatio(true);
        // Clip to circle
        Circle clip = new Circle(14, 14, 14);
        avatarView.setClip(clip);
        // Default purple circle while loading
        Circle defaultAvatar = new Circle(14);
        defaultAvatar.setFill(Color.web(themeColor));
        StackPane avatarPane = new StackPane(defaultAvatar, avatarView);
        avatarPane.setPrefSize(28, 28);

        // Load skin in background
        if (loggedInUser != null && !loggedInUser.isBlank()) {
            Thread.ofVirtual().start(() -> {
                javafx.scene.image.Image head = SkinFetcher.getHead(loggedInUser, isPremium);
                if (head != null) javafx.application.Platform.runLater(() -> avatarView.setImage(head));
            });
        }

        Label userLabel = new Label(loggedInUser != null ? loggedInUser : "Gracz");
        userLabel.setFont(Font.font("Arial", 12)); userLabel.setTextFill(Color.web("#c4b5fd"));

        Button logoutBtn = new Button("Wyloguj");
        logoutBtn.setCursor(Cursor.HAND);
        logoutBtn.setFont(Font.font("Arial", 11));
        logoutBtn.setStyle(
            "-fx-background-color: rgba(248,113,113,0.12);" +
            "-fx-border-color: rgba(248,113,113,0.35);" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-text-fill: #f87171; -fx-padding: 4 10 4 10;"
        );
        logoutBtn.setOnMouseEntered(e -> logoutBtn.setStyle(
            "-fx-background-color: rgba(248,113,113,0.25);" +
            "-fx-border-color: rgba(248,113,113,0.7);" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-text-fill: white; -fx-padding: 4 10 4 10;"
        ));
        logoutBtn.setOnMouseExited(e -> logoutBtn.setStyle(
            "-fx-background-color: rgba(248,113,113,0.12);" +
            "-fx-border-color: rgba(248,113,113,0.35);" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-text-fill: #f87171; -fx-padding: 4 10 4 10;"
        ));
        logoutBtn.setOnAction(e -> {
            AccountManager.clearSession();
            loggedInUser = null;
            isPremium = false;
            transitionToLogin();
        });

        userBox.getChildren().addAll(avatarPane, userLabel, logoutBtn);

        HBox controls = createWindowControls();
        bar.getChildren().addAll(logo, spacer, userBox, controls);
        return bar;
    }

    // ─── SIDEBAR ──────────────────────────────────────────────────────────────

    private VBox createSidebar() {
        VBox sidebar = new VBox(4);
        sidebar.setPrefWidth(68);
        sidebar.setAlignment(Pos.TOP_CENTER);
        sidebar.setPadding(new Insets(14, 0, 14, 0));
        sidebar.setStyle("-fx-background-color: rgba(8,5,20,0.72);");

        sidebar.getChildren().addAll(
            createSidebarIcon("🏠", "Główna",    "home"),
            createSidebarIcon("📰", "Newsy",     "news"),
            createSidebarIcon("🧩", "Mody",      "mods"),
            createSidebarIcon("📦", "Mod Mgr",   "modmanager"),
            createSidebarIcon("🎨", "Res.Packs", "resourcepacks"),
            createSidebarIcon("🌐", "Serwery",   "servers"),
            createSidebarIcon("👥", "Znajomi",   "friends"),
            createSidebarIcon("🎭", "Kosmetyki", "cosmetics"),
            createSidebarIcon("💃", "Emotki",    "emotes"),
            createSidebarIcon("🏆", "Ranking",   "leaderboard"),
            createSidebarIcon("⚔",  "Klany",     "clans"),
            createSidebarIcon("👤", "Profile",   "profiles"),
            createSidebarIcon("📊", "Historia",  "history"),
            createSidebarIcon("💾", "Backup",    "worldbackup"),
            createSidebarIcon("📸", "Screeny",   "screenshots"),
            createSidebarIcon("💻", "Monitor",   "monitor"),
            createSidebarIcon("⚙",  "Ustawienia","settings")
        );
        return sidebar;
    }

    private VBox createSidebarIcon(String icon, String label, String section) {
        VBox btn = new VBox(3);
        btn.setAlignment(Pos.CENTER);
        btn.setPrefWidth(68); btn.setPrefHeight(58);
        btn.setCursor(Cursor.HAND);

        Label iconLbl = new Label(icon);
        iconLbl.setFont(Font.font(17));
        Label tipLbl = new Label(label);
        tipLbl.setFont(Font.font("Arial", 9));

        Runnable applyActive = () -> {
            btn.setStyle("-fx-background-color: rgba(124,58,237,0.22); -fx-background-radius: 10;");
            iconLbl.setTextFill(Color.web("#a78bfa")); tipLbl.setTextFill(Color.web("#a78bfa"));
        };
        Runnable applyInactive = () -> {
            btn.setStyle("-fx-background-color: transparent; -fx-background-radius: 10;");
            iconLbl.setTextFill(Color.web("#6d6d8a")); tipLbl.setTextFill(Color.web("#4a4a6a"));
        };

        applyInactive.run();
        btn.getChildren().addAll(iconLbl, tipLbl);

        btn.setOnMouseEntered(e -> { if (!activeSection.equals(section)) applyActive.run(); });
        btn.setOnMouseExited(e -> { if (!activeSection.equals(section)) applyInactive.run(); });
        btn.setOnMouseClicked(e -> { activeSection = section; switchSection(section); applyActive.run(); });

        return btn;
    }

    // ─── HOME PANEL ───────────────────────────────────────────────────────────

    private StackPane createHomePanel() {
        StackPane pane = new StackPane();
        pane.setStyle("-fx-background-color: transparent;");

        Rectangle bg = new Rectangle(1032, 614);
        bg.setFill(Color.web("#0a0818", 0.45));
        pane.getChildren().add(bg);

        // Welcome text
        VBox welcome = new VBox(8); welcome.setAlignment(Pos.CENTER);
        StackPane.setAlignment(welcome, Pos.CENTER);
        StackPane.setMargin(welcome, new Insets(0, 0, 200, 0));

        Label wLbl = new Label("Witaj, " + (loggedInUser != null ? loggedInUser : "Gracz") + "!");
        wLbl.setFont(Font.font("Arial", FontWeight.BOLD, 38));
        wLbl.setTextFill(Color.WHITE);
        DropShadow wg = new DropShadow(); wg.setColor(Color.web("#7c3aed",0.7)); wg.setRadius(22);
        wLbl.setEffect(wg);

        Label wSub = new Label("Wybierz wersję i kliknij GRAJ  •  Mody FPS/Ping zainstalowane automatycznie");
        wSub.setFont(Font.font("Arial", 12)); wSub.setTextFill(Color.web("#6d6d8a"));

        // Playtime chip
        long totalMin = SessionStats.getTotalPlaytimeMinutes();
        Label playtimeLbl = new Label("⏱  Łączny czas gry: " + SessionStats.formatTime(totalMin));
        playtimeLbl.setFont(Font.font("Arial", 11));
        playtimeLbl.setTextFill(Color.web("#6d6d8a"));
        playtimeLbl.setStyle("-fx-background-color: rgba(124,58,237,0.1); -fx-background-radius: 8; -fx-padding: 4 12 4 12;");

        welcome.getChildren().addAll(wLbl, wSub, playtimeLbl);

        // Admin panel in home
        if (AdminSystem.isAdmin()) {
            VBox adminPanel = new VBox(10);
            adminPanel.setPadding(new Insets(14, 18, 14, 18));
            adminPanel.setMaxWidth(600);
            adminPanel.setStyle(
                "-fx-background-color: rgba(124,58,237,0.12);" +
                "-fx-background-radius: 12;" +
                "-fx-border-color: rgba(124,58,237,0.4);" +
                "-fx-border-radius: 12;" +
                "-fx-border-width: 1;"
            );

            Label adminTitle = new Label("👑  Panel Admina");
            adminTitle.setFont(Font.font("Arial", FontWeight.BOLD, 14));
            adminTitle.setTextFill(Color.web("#a78bfa"));

            // Quick action buttons
            HBox btnRow = new HBox(10); btnRow.setAlignment(Pos.CENTER);

            Button addNewsBtn = makeAdminBtn("📰 Dodaj news", "#a78bfa");
            Button delClanBtn = makeAdminBtn("⚔ Usuń klan", "#f87171");
            Button addClanBtn = makeAdminBtn("⚔ Dodaj klan", "#4ade80");

            btnRow.getChildren().addAll(addNewsBtn, delClanBtn, addClanBtn);

            // Dynamic form area
            VBox formArea = new VBox(8);

            addNewsBtn.setOnAction(e -> {
                formArea.getChildren().clear();
                HBox r1 = new HBox(8); r1.setAlignment(Pos.CENTER_LEFT);
                TextField iconF  = new TextField(); iconF.setPromptText("Ikona"); iconF.setPrefWidth(70); iconF.setPrefHeight(32); iconF.setStyle(getFieldStyle());
                TextField titleF = new TextField(); titleF.setPromptText("Tytuł..."); titleF.setPrefHeight(32); titleF.setStyle(getFieldStyle()); HBox.setHgrow(titleF, Priority.ALWAYS);
                r1.getChildren().addAll(iconF, titleF);
                TextField bodyF = new TextField(); bodyF.setPromptText("Treść..."); bodyF.setPrefHeight(32); bodyF.setStyle(getFieldStyle());
                Label statusL = new Label(""); statusL.setFont(Font.font("Arial", 11));
                Button confirmBtn = makeAdminBtn("✅ Dodaj", "#4ade80");
                confirmBtn.setOnAction(ev -> {
                    boolean ok = NewsManager.addNews(iconF.getText().trim(), titleF.getText().trim(), bodyF.getText().trim());
                    statusL.setText(ok ? "✅ Dodano!" : "❌ Błąd!"); statusL.setTextFill(Color.web(ok ? "#4ade80" : "#f87171"));
                    if (ok) { iconF.clear(); titleF.clear(); bodyF.clear(); }
                });
                formArea.getChildren().addAll(r1, bodyF, confirmBtn, statusL);
            });

            delClanBtn.setOnAction(e -> {
                formArea.getChildren().clear();
                HBox r = new HBox(8); r.setAlignment(Pos.CENTER_LEFT);
                TextField tagF = new TextField(); tagF.setPromptText("Tag klanu do usunięcia..."); tagF.setPrefHeight(32); tagF.setStyle(getFieldStyle()); HBox.setHgrow(tagF, Priority.ALWAYS);
                Label statusL = new Label(""); statusL.setFont(Font.font("Arial", 11));
                Button confirmBtn = makeAdminBtn("🗑 Usuń", "#f87171");
                confirmBtn.setOnAction(ev -> {
                    boolean ok = ClanManager.deleteClan(tagF.getText().trim());
                    statusL.setText(ok ? "✅ Usunięto!" : "❌ Nie znaleziono!"); statusL.setTextFill(Color.web(ok ? "#4ade80" : "#f87171"));
                    if (ok) tagF.clear();
                });
                r.getChildren().addAll(tagF, confirmBtn);
                formArea.getChildren().addAll(r, statusL);
            });

            addClanBtn.setOnAction(e -> {
                formArea.getChildren().clear();
                HBox r = new HBox(8); r.setAlignment(Pos.CENTER_LEFT);
                TextField nameF = new TextField(); nameF.setPromptText("Nazwa klanu..."); nameF.setPrefHeight(32); nameF.setStyle(getFieldStyle()); HBox.setHgrow(nameF, Priority.ALWAYS);
                TextField tagF  = new TextField(); tagF.setPromptText("Tag"); tagF.setPrefWidth(80); tagF.setPrefHeight(32); tagF.setStyle(getFieldStyle());
                Label statusL = new Label(""); statusL.setFont(Font.font("Arial", 11));
                Button confirmBtn = makeAdminBtn("✅ Utwórz", "#4ade80");
                confirmBtn.setOnAction(ev -> {
                    boolean ok = ClanManager.createClan(tagF.getText().trim(), nameF.getText().trim(), SafeUtils.safe(loggedInUser, "Admin"));
                    statusL.setText(ok ? "✅ Utworzono!" : "❌ Tag zajęty!"); statusL.setTextFill(Color.web(ok ? "#4ade80" : "#f87171"));
                    if (ok) { nameF.clear(); tagF.clear(); }
                });
                r.getChildren().addAll(nameF, tagF, confirmBtn);
                formArea.getChildren().addAll(r, statusL);
            });

            adminPanel.getChildren().addAll(adminTitle, btnRow, formArea);
            welcome.getChildren().add(adminPanel);
        }

        pane.getChildren().add(welcome);

        // Bottom play bar
        VBox bottomBar = new VBox(12); bottomBar.setAlignment(Pos.CENTER);
        bottomBar.setPadding(new Insets(22, 40, 28, 40));
        bottomBar.setStyle("-fx-background-color: rgba(8,5,20,0.90); -fx-background-radius: 16 16 0 0;");
        bottomBar.setMaxHeight(175);
        StackPane.setAlignment(bottomBar, Pos.BOTTOM_CENTER);

        HBox versionRow = new HBox(14); versionRow.setAlignment(Pos.CENTER);
        Label vLbl = new Label("Wersja:");
        vLbl.setFont(Font.font("Arial", 12)); vLbl.setTextFill(Color.web("#6d6d8a"));

        ComboBox<String> versionCombo = new ComboBox<>();
        versionCombo.getItems().addAll(
            "1.8.9  — PVP Classic",
            "1.12.2 — Stable",
            "1.16.5 — Nether Update",
            "1.18.2 — Caves & Cliffs",
            "1.19.2 — Stable",
            "1.19.4 — The Wild",
            "1.20.4 — Trails & Tales",
            "1.21.1 — Stable",
            "1.21.4 — Bundles of Bravery",
            "1.21.5 — Spring to Life",
            "1.21.7 — Latest",
            "1.21.11 — Latest Patch"
        );
        versionCombo.setValue(savedVersion);
        versionCombo.setPrefWidth(270); versionCombo.setPrefHeight(38);
        versionCombo.setStyle(getComboStyle());
        styleComboBox(versionCombo);

        // Save version on change
        versionCombo.setOnAction(e -> {
            savedVersion = versionCombo.getValue();
            String[] session = AccountManager.loadSession();
            if (session != null) AccountManager.saveSession(session[0], Boolean.parseBoolean(session[1]), savedVersion);
        });

        // RAM slider
        HBox ramRow = new HBox(12); ramRow.setAlignment(Pos.CENTER);
        Label ramLbl = new Label("RAM:");
        ramLbl.setFont(Font.font("Arial", 12)); ramLbl.setTextFill(Color.web("#6d6d8a"));
        Slider ramSlider = new Slider(1, 16, 4);
        ramSlider.setPrefWidth(160);
        ramSlider.setMajorTickUnit(1); ramSlider.setSnapToTicks(true);
        ramSlider.setStyle("-fx-control-inner-background: #1e1040;");
        Label ramVal = new Label("4 GB");
        ramVal.setFont(Font.font("Arial", FontWeight.BOLD, 12)); ramVal.setTextFill(Color.web("#a78bfa"));
        ramSlider.valueProperty().addListener((obs, o, n) -> ramVal.setText((int)Math.round(n.doubleValue()) + " GB"));
        ramRow.getChildren().addAll(ramLbl, ramSlider, ramVal);

        versionRow.getChildren().addAll(vLbl, versionCombo, ramRow);

        Button playBtn = new Button("▶   GRAJ");
        playBtn.setPrefWidth(320); playBtn.setPrefHeight(48);
        playBtn.setFont(Font.font("Arial", FontWeight.BOLD, 15));
        playBtn.setStyle(getBtnStyle()); playBtn.setCursor(Cursor.HAND);
        DropShadow pg = new DropShadow(); pg.setColor(Color.web("#7c3aed",0.6)); pg.setRadius(18);
        playBtn.setEffect(pg);
        playBtn.setOnMouseEntered(e -> playBtn.setStyle(getBtnHoverStyle()));
        playBtn.setOnMouseExited(e -> playBtn.setStyle(getBtnStyle()));

        // Progress bar
        ProgressBar progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(320); progressBar.setPrefHeight(6);
        progressBar.setVisible(false);
        progressBar.setStyle(
            "-fx-accent: #7c3aed;" +
            "-fx-background-color: rgba(255,255,255,0.06);" +
            "-fx-background-radius: 4;" +
            "-fx-border-radius: 4;"
        );

        Label statusLbl = new Label("Zalogowany jako: " + (loggedInUser != null ? loggedInUser : "Gracz") + (isPremium ? "  •  Premium ✓" : "  •  Cracked"));
        statusLbl.setFont(Font.font("Arial", 11)); statusLbl.setTextFill(Color.web("#6d6d8a"));

        playBtn.setOnAction(e -> {
            String rawVer = versionCombo.getValue();
            String ver = rawVer != null ? rawVer.split(" ")[0] : "1.8.9";
            int ram = (int) Math.round(ramSlider.getValue());
            ram = Math.max(1, Math.min(16, ram));
            long[] startTime = {System.currentTimeMillis()};
            GameLauncher.launch(ver, ram, loggedInUser, isPremium, progressBar, statusLbl, playBtn,
                // onSuccess callback - record session
                pid -> {
                    // Monitor process in background
                    Thread.ofVirtual().start(() -> {
                        try {
                            ProcessHandle ph = ProcessHandle.of(pid).orElse(null);
                            if (ph != null) ph.onExit().join();
                            long mins = (System.currentTimeMillis() - startTime[0]) / 60000;
                            SessionStats.recordSession(ver, Math.max(1, mins));
                            // Check for crash
                            javafx.application.Platform.runLater(() -> {
                                if (mins < 1) {
                                    showCrashReport(ver);
                                }
                            });
                        } catch (Exception ignored) {}
                    });
                }
            );
        });

        bottomBar.getChildren().addAll(versionRow, playBtn, progressBar, statusLbl);
        pane.getChildren().add(bottomBar);
        return pane;
    }



    private void applyCustomBackground(String imagePath) {
        try {
            Pane bgPane = (Pane) root.getChildren().get(0);
            if (imagePath != null && !imagePath.isBlank()) {
                bgPane.setStyle("-fx-background-image: url('" + new java.io.File(imagePath).toURI() + "');" +
                               "-fx-background-size: cover; -fx-background-position: center;");
            } else {
                bgPane.setStyle("");
            }
        } catch (Exception e) { System.err.println("[BG] " + e.getMessage()); }
    }

    // ─── CRASH REPORTER ───────────────────────────────────────────────────────

    private void showCrashReport(String version) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initOwner(stage);

        VBox card = new VBox(14);
        card.setPrefWidth(480);
        card.setPadding(new Insets(28, 28, 28, 28));
        card.setStyle("-fx-background-color: rgba(12,8,28,0.97); -fx-background-radius: 16; -fx-border-color: rgba(248,113,113,0.4); -fx-border-width: 1; -fx-border-radius: 16;");
        DropShadow ds = new DropShadow(); ds.setColor(Color.web("#f87171", 0.3)); ds.setRadius(30);
        card.setEffect(ds);

        Label title = new Label("💥  Minecraft się wyłączył");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 18)); title.setTextFill(Color.web("#f87171"));

        Label sub = new Label("Gra zakończyła się zbyt szybko. Możliwe przyczyny:");
        sub.setFont(Font.font("Arial", 12)); sub.setTextFill(Color.web("#6d6d8a"));

        String[] tips = {
            "• Za mało RAM — zwiększ suwak pamięci",
            "• Brakujące natywne biblioteki — uruchom ponownie",
            "• Niekompatybilna wersja Java — sprawdź ustawienia",
            "• Uszkodzone pliki — usuń ~/.onyxclient/minecraft/versions/" + version
        };

        VBox tipBox = new VBox(6);
        for (String tip : tips) {
            Label l = new Label(tip); l.setFont(Font.font("Arial", 11)); l.setTextFill(Color.web("#c4b5fd"));
            tipBox.getChildren().add(l);
        }

        // Show last log lines
        java.nio.file.Path logFile = Paths.get(System.getProperty("user.home"), ".onyxclient", "minecraft.log");
        String lastLog = "(brak logu)";
        try {
            if (java.nio.file.Files.exists(logFile)) {
                java.util.List<String> lines = java.nio.file.Files.readAllLines(logFile);
                int from = Math.max(0, lines.size() - 5);
                lastLog = String.join("\n", lines.subList(from, lines.size()));
            }
        } catch (Exception ignored) {}

        Label logTitle = new Label("Ostatnie linie logu:");
        logTitle.setFont(Font.font("Arial", FontWeight.BOLD, 11)); logTitle.setTextFill(Color.web("#6d6d8a"));

        Label logLbl = new Label(lastLog);
        logLbl.setFont(Font.font("Monospaced", 10)); logLbl.setTextFill(Color.web("#4a4a6a"));
        logLbl.setWrapText(true);

        Button closeBtn = new Button("Zamknij");
        closeBtn.setPrefWidth(120); closeBtn.setPrefHeight(36);
        closeBtn.setStyle(getBtnStyle()); closeBtn.setCursor(Cursor.HAND);
        closeBtn.setOnAction(e -> dialog.close());

        card.getChildren().addAll(title, sub, tipBox, logTitle, logLbl, closeBtn);

        StackPane root2 = new StackPane(card);
        root2.setStyle("-fx-background-color: transparent;");
        Scene scene = new Scene(root2, 480, 380);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.show();
    }

    // ─── HISTORY PANEL ────────────────────────────────────────────────────────

    private VBox createHistoryPanel() {
        VBox content = new VBox(12);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Historia sesji");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));

        long total = SessionStats.getTotalPlaytimeMinutes();
        Label totalLbl = new Label("Łączny czas gry: " + SessionStats.formatTime(total));
        totalLbl.setFont(Font.font("Arial", 13)); totalLbl.setTextFill(Color.web("#a78bfa"));

        content.getChildren().addAll(title, sep, totalLbl);

        java.util.List<String> history = SessionStats.getHistory(20);
        if (history.isEmpty()) {
            Label empty = new Label("Brak historii sesji. Zagraj w Minecraft aby zobaczyć statystyki!");
            empty.setFont(Font.font("Arial", 12)); empty.setTextFill(Color.web("#4a4a6a"));
            content.getChildren().add(empty);
        } else {
            for (String entry : history) {
                String[] parts = entry != null ? entry.split("\\|") : new String[0];
                HBox row = new HBox(16); row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(10, 16, 10, 16));
                row.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 8;");
                Label dateLbl = new Label(SafeUtils.arrayGet(parts, 0, "").trim());
                dateLbl.setFont(Font.font("Arial", 11)); dateLbl.setTextFill(Color.web("#6d6d8a")); dateLbl.setPrefWidth(130);
                Label verLbl = new Label(SafeUtils.arrayGet(parts, 1, "").trim());
                verLbl.setFont(Font.font("Arial", FontWeight.BOLD, 12)); verLbl.setTextFill(Color.web("#c4b5fd")); verLbl.setPrefWidth(100);
                Label timeLbl = new Label(parts.length > 2 ? "⏱ " + parts[2].trim() : "");
                timeLbl.setFont(Font.font("Arial", 11)); timeLbl.setTextFill(Color.web("#a78bfa"));
                row.getChildren().addAll(dateLbl, verLbl, timeLbl);
                content.getChildren().add(row);
            }
        }
        return content;
    }

    // ─── PROFILES PANEL ───────────────────────────────────────────────────────

    private VBox createProfilesPanel() {
        VBox content = new VBox(14);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Profile graczy");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        content.getChildren().addAll(title, sep);

        // Add profile row
        HBox addRow = new HBox(10); addRow.setAlignment(Pos.CENTER_LEFT);
        TextField nameField = new TextField(); nameField.setPromptText("Nick gracza...");
        nameField.setPrefHeight(38); nameField.setStyle(getFieldStyle()); HBox.setHgrow(nameField, Priority.ALWAYS);
        Button addBtn = new Button("+ Dodaj profil");
        addBtn.setPrefHeight(38); addBtn.setStyle(getBtnStyle()); addBtn.setCursor(Cursor.HAND);
        addRow.getChildren().addAll(nameField, addBtn);
        content.getChildren().add(addRow);

        VBox profileList = new VBox(8);
        content.getChildren().add(profileList);

        Runnable refreshProfiles = () -> {
            profileList.getChildren().clear();
            for (String[] p : SessionStats.getProfiles()) {
                HBox row = new HBox(12); row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(10, 16, 10, 16));
                row.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 10; -fx-border-color: rgba(124,58,237,0.15); -fx-border-radius: 10; -fx-border-width: 1;");

                Circle av = new Circle(14); av.setFill(Color.web(themeColor));
                Label nameLbl = new Label(p[0]); nameLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); nameLbl.setTextFill(Color.WHITE);
                HBox.setHgrow(nameLbl, Priority.ALWAYS);
                Label typeLbl = new Label(Boolean.parseBoolean(p[1]) ? "Premium" : "Cracked");
                typeLbl.setFont(Font.font("Arial", 10)); typeLbl.setTextFill(Color.web(Boolean.parseBoolean(p[1]) ? "#4ade80" : "#a78bfa"));
                Label verLbl = new Label(p[2]); verLbl.setFont(Font.font("Arial", 10)); verLbl.setTextFill(Color.web("#6d6d8a"));

                Button useBtn = new Button("Użyj");
                useBtn.setCursor(Cursor.HAND); useBtn.setPrefHeight(28);
                useBtn.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: #a78bfa; -fx-font-size: 11px;");
                useBtn.setOnAction(e -> {
                    loggedInUser = p[0];
                    isPremium = Boolean.parseBoolean(p[1]);
                    savedVersion = p[2];
                    AccountManager.saveSession(loggedInUser, isPremium, savedVersion);
                    showMainScreen();
                });

                Button delBtn = new Button("✕");
                delBtn.setCursor(Cursor.HAND); delBtn.setPrefHeight(28);
                delBtn.setStyle("-fx-background-color: rgba(248,113,113,0.1); -fx-border-color: rgba(248,113,113,0.3); -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: #f87171; -fx-font-size: 11px;");
                delBtn.setOnAction(e -> { SessionStats.deleteProfile(p[0]); switchSection("profiles"); });

                row.getChildren().addAll(av, nameLbl, typeLbl, verLbl, useBtn, delBtn);
                profileList.getChildren().add(row);
            }
            if (SessionStats.getProfiles().isEmpty()) {
                Label empty = new Label("Brak profili. Dodaj profil powyżej.");
                empty.setFont(Font.font("Arial", 12)); empty.setTextFill(Color.web("#4a4a6a"));
                profileList.getChildren().add(empty);
            }
        };

        refreshProfiles.run();

        addBtn.setOnAction(e -> {
            String name = nameField.getText().trim();
            if (!name.isEmpty()) {
                SessionStats.saveProfile(name, isPremium, savedVersion);
                nameField.clear();
                refreshProfiles.run();
            }
        });

        return content;
    }

    // ─── FRIENDS PANEL ────────────────────────────────────────────────────────

    private VBox createFriendsPanel() {
        VBox content = new VBox(14);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("👥  Znajomi & Chat");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        content.getChildren().addAll(title, sep);

        // Main layout: left = friend list, right = chat window
        HBox mainRow = new HBox(12);
        mainRow.setPrefHeight(480);

        // ── LEFT: Friend list ─────────────────────────────────────────────────
        VBox leftPanel = new VBox(8);
        leftPanel.setPrefWidth(260);
        leftPanel.setMinWidth(260);
        leftPanel.setStyle("-fx-background-color: rgba(8,5,20,0.7); -fx-background-radius: 12; -fx-padding: 12;");

        // Search
        TextField searchField = new TextField();
        searchField.setPromptText("🔍 Szukaj znajomych...");
        searchField.setPrefHeight(34); searchField.setStyle(getFieldStyle());

        // Add friend row
        HBox addRow = new HBox(6); addRow.setAlignment(Pos.CENTER_LEFT);
        TextField addField = new TextField(); addField.setPromptText("Nick...");
        addField.setPrefHeight(30); addField.setStyle(getFieldStyle()); HBox.setHgrow(addField, Priority.ALWAYS);
        Button addBtn = new Button("+"); addBtn.setPrefHeight(30); addBtn.setPrefWidth(30);
        addBtn.setStyle(getBtnStyle()); addBtn.setCursor(Cursor.HAND);
        addRow.getChildren().addAll(addField, addBtn);

        // Tabs: Your Friends | Pending Requests
        HBox friendTabs = new HBox(0);
        Button yourFriendsTab = new Button("Znajomi");
        Button pendingTab = new Button("Oczekujące");
        yourFriendsTab.setPrefWidth(120); pendingTab.setPrefWidth(120);
        yourFriendsTab.setPrefHeight(28); pendingTab.setPrefHeight(28);
        yourFriendsTab.setStyle(getTabActiveStyle()); pendingTab.setStyle(getTabInactiveStyle());
        yourFriendsTab.setCursor(Cursor.HAND); pendingTab.setCursor(Cursor.HAND);
        friendTabs.getChildren().addAll(yourFriendsTab, pendingTab);

        // Friend list scroll
        ScrollPane friendScroll = new ScrollPane();
        friendScroll.setFitToWidth(true);
        friendScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        friendScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox friendListBox = new VBox(4);

        // Chat area reference
        VBox[] chatAreaRef = {null};
        Label[] chatTitleRef = {new Label("Wybierz znajomego aby napisać")};

        // Populate friends
        Runnable refreshFriends = () -> {
            friendListBox.getChildren().clear();
            List<String> friends = FriendsList.load();
            if (friends.isEmpty()) {
                Label empty = new Label("Brak znajomych");
                empty.setFont(Font.font("Arial", 11)); empty.setTextFill(Color.web("#4a4a6a"));
                friendListBox.getChildren().add(empty);
                return;
            }
            for (String friend : friends) {
                HBox row = new HBox(10); row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(8, 10, 8, 10));
                row.setCursor(Cursor.HAND);
                row.setStyle("-fx-background-color: transparent; -fx-background-radius: 8;");

                // Avatar
                Circle av = new Circle(16); av.setFill(Color.web(themeColor, 0.6));
                Label avLbl = new Label(friend.substring(0,1).toUpperCase());
                avLbl.setFont(Font.font("Arial", FontWeight.BOLD, 12)); avLbl.setTextFill(Color.WHITE);
                StackPane avPane = new StackPane(av, avLbl);

                VBox nameBox = new VBox(2); HBox.setHgrow(nameBox, Priority.ALWAYS);
                Label nameLbl = new Label(friend); nameLbl.setFont(Font.font("Arial", FontWeight.BOLD, 12)); nameLbl.setTextFill(Color.WHITE);
                Label lastSeen = new Label("Ostatnio widziany: dziś"); lastSeen.setFont(Font.font("Arial", 9)); lastSeen.setTextFill(Color.web("#4a4a6a"));
                nameBox.getChildren().addAll(nameLbl, lastSeen);

                // Online dot
                Circle onlineDot = new Circle(4); onlineDot.setFill(Color.web("#4ade80"));

                row.getChildren().addAll(avPane, nameBox, onlineDot);
                row.setOnMouseEntered(e -> row.setStyle("-fx-background-color: rgba(124,58,237,0.15); -fx-background-radius: 8;"));
                row.setOnMouseExited(e -> row.setStyle("-fx-background-color: transparent; -fx-background-radius: 8;"));
                row.setOnMouseClicked(e -> {
                    if (chatTitleRef[0] != null) chatTitleRef[0].setText("💬 Chat z: " + friend);
                    if (chatAreaRef[0] != null) openChatWith(chatAreaRef[0], friend);
                });

                friendListBox.getChildren().add(row);
            }
        };
        refreshFriends.run();
        friendScroll.setContent(friendListBox);
        VBox.setVgrow(friendScroll, Priority.ALWAYS);

        addBtn.setOnAction(e -> {
            String name = addField.getText().trim();
            if (!name.isEmpty()) { FriendsList.add(name); addField.clear(); refreshFriends.run(); }
        });

        leftPanel.getChildren().addAll(searchField, addRow, friendTabs, friendScroll);

        // ── RIGHT: Chat window ────────────────────────────────────────────────
        VBox rightPanel = new VBox(0);
        HBox.setHgrow(rightPanel, Priority.ALWAYS);
        rightPanel.setStyle("-fx-background-color: rgba(8,5,20,0.7); -fx-background-radius: 12;");

        // Chat header
        HBox chatHeader = new HBox(12); chatHeader.setAlignment(Pos.CENTER_LEFT);
        chatHeader.setPadding(new Insets(12, 16, 12, 16));
        chatHeader.setStyle("-fx-background-color: rgba(0,0,0,0.3); -fx-background-radius: 12 12 0 0;");
        Label chatTitle = new Label("Wybierz znajomego aby napisać");
        chatTitle.setFont(Font.font("Arial", FontWeight.BOLD, 14)); chatTitle.setTextFill(Color.WHITE);
        chatTitleRef[0] = chatTitle;
        chatHeader.getChildren().add(chatTitle);

        // Messages area
        ScrollPane msgScroll = new ScrollPane();
        msgScroll.setFitToWidth(true);
        msgScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        VBox.setVgrow(msgScroll, Priority.ALWAYS);
        VBox msgBox = new VBox(8); msgBox.setPadding(new Insets(12));
        chatAreaRef[0] = msgBox;
        msgScroll.setContent(msgBox);

        Label placeholder = new Label("Wybierz znajomego z listy aby rozpocząć rozmowę");
        placeholder.setFont(Font.font("Arial", 12)); placeholder.setTextFill(Color.web("#4a4a6a"));
        msgBox.getChildren().add(placeholder);

        // Input row
        HBox inputRow = new HBox(8); inputRow.setAlignment(Pos.CENTER);
        inputRow.setPadding(new Insets(10, 12, 10, 12));
        inputRow.setStyle("-fx-background-color: rgba(0,0,0,0.3); -fx-background-radius: 0 0 12 12;");
        TextField msgField = new TextField(); msgField.setPromptText("Napisz wiadomość...");
        msgField.setPrefHeight(36); msgField.setStyle(getFieldStyle()); HBox.setHgrow(msgField, Priority.ALWAYS);
        Button sendBtn = new Button("➤"); sendBtn.setPrefHeight(36); sendBtn.setPrefWidth(40);
        sendBtn.setStyle(getBtnStyle()); sendBtn.setCursor(Cursor.HAND);
        sendBtn.setOnAction(e -> {
            String msg = msgField.getText().trim();
            if (!msg.isEmpty() && chatTitleRef[0].getText().startsWith("💬")) {
                addChatMessage(msgBox, loggedInUser != null ? loggedInUser : "Ty", msg, true);
                msgField.clear();
                msgScroll.setVvalue(1.0);
            }
        });
        msgField.setOnAction(e -> sendBtn.fire());
        inputRow.getChildren().addAll(msgField, sendBtn);

        rightPanel.getChildren().addAll(chatHeader, msgScroll, inputRow);
        mainRow.getChildren().addAll(leftPanel, rightPanel);
        content.getChildren().add(mainRow);
        return content;
    }

    private void openChatWith(VBox msgBox, String friend) {
        msgBox.getChildren().clear();
        // Load chat history (simulated)
        addChatMessage(msgBox, friend, "Hej! Co słychać?", false);
        addChatMessage(msgBox, loggedInUser != null ? loggedInUser : "Ty", "Siema! Grasz dziś?", true);
        addChatMessage(msgBox, friend, "Tak, wchodzę na Hypixel za chwilę", false);
    }

    private void addChatMessage(VBox msgBox, String sender, String text, boolean isMe) {
        HBox row = new HBox(8); row.setAlignment(isMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        VBox bubble = new VBox(2);
        bubble.setPadding(new Insets(8, 12, 8, 12));
        bubble.setMaxWidth(320);
        bubble.setStyle(isMe
            ? "-fx-background-color: " + themeColor + "; -fx-background-radius: 12 12 2 12;"
            : "-fx-background-color: rgba(255,255,255,0.08); -fx-background-radius: 12 12 12 2;");
        if (!isMe) {
            Label senderLbl = new Label(sender); senderLbl.setFont(Font.font("Arial", FontWeight.BOLD, 10)); senderLbl.setTextFill(Color.web("#a78bfa"));
            bubble.getChildren().add(senderLbl);
        }
        Label msgLbl = new Label(text); msgLbl.setFont(Font.font("Arial", 12)); msgLbl.setTextFill(Color.WHITE); msgLbl.setWrapText(true);
        bubble.getChildren().add(msgLbl);
        row.getChildren().add(bubble);
        msgBox.getChildren().add(row);
    }

    // ─── SCREENSHOTS PANEL ────────────────────────────────────────────────────

    private VBox createScreenshotsPanel() {
        VBox content = new VBox(14);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Screenshoty");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        Button openFolderBtn = new Button("📁  Otwórz folder");
        openFolderBtn.setStyle(getBtnStyle()); openFolderBtn.setCursor(Cursor.HAND);
        openFolderBtn.setOnMouseEntered(e -> openFolderBtn.setStyle(getBtnHoverStyle()));
        openFolderBtn.setOnMouseExited(e -> openFolderBtn.setStyle(getBtnStyle()));
        openFolderBtn.setOnAction(e -> ScreenshotManager.openFolder());
        content.getChildren().addAll(title, sep, openFolderBtn);

        List<java.nio.file.Path> screenshots = ScreenshotManager.getScreenshots();
        if (screenshots.isEmpty()) {
            Label empty = new Label("Brak screenshotów. Zrób screenshot w grze (F2)!");
            empty.setFont(Font.font("Arial", 12)); empty.setTextFill(Color.web("#4a4a6a"));
            content.getChildren().add(empty);
        } else {
            javafx.scene.layout.FlowPane grid = new javafx.scene.layout.FlowPane(10, 10);
            for (java.nio.file.Path ss : screenshots) {
                VBox card = new VBox(4); card.setAlignment(Pos.CENTER);
                card.setPadding(new Insets(8));
                card.setStyle("-fx-background-color: rgba(255,255,255,0.04); -fx-background-radius: 8; -fx-cursor: hand;");
                card.setPrefWidth(160);
                try {
                    javafx.scene.image.Image img = new javafx.scene.image.Image(ss.toUri().toString(), 150, 90, true, true);
                    javafx.scene.image.ImageView iv = new javafx.scene.image.ImageView(img);
                    iv.setFitWidth(150); iv.setFitHeight(90);
                    Label nameLbl = new Label(ss.getFileName().toString());
                    nameLbl.setFont(Font.font("Arial", 9)); nameLbl.setTextFill(Color.web("#6d6d8a"));
                    Button delBtn = new Button("Usuń");
                    delBtn.setStyle("-fx-background-color: rgba(248,113,113,0.2); -fx-text-fill: #f87171; -fx-font-size: 10px; -fx-background-radius: 4;");
                    delBtn.setCursor(Cursor.HAND);
                    delBtn.setOnAction(ev -> { ScreenshotManager.delete(ss); switchSection("screenshots"); });
                    card.getChildren().addAll(iv, nameLbl, delBtn);
                } catch (Exception ignored) {
                    Label err = new Label(ss.getFileName().toString());
                    err.setTextFill(Color.web("#6d6d8a")); card.getChildren().add(err);
                }
                grid.getChildren().add(card);
            }
            content.getChildren().add(grid);
        }
        return content;
    }

    // ─── PERFORMANCE MONITOR PANEL ────────────────────────────────────────────

    private VBox createMonitorPanel() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Monitor wydajności");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        content.getChildren().addAll(title, sep);

        PerformanceMonitor.sample();
        double cpu = PerformanceMonitor.getCurrentCpu();
        long ramUsed = PerformanceMonitor.getCurrentRam();
        long ramTotal = PerformanceMonitor.getTotalRam();
        double ramPct = ramTotal > 0 ? (double) ramUsed / ramTotal : 0;

        content.getChildren().add(createMonitorRow("🖥  CPU", String.format("%.1f%%", cpu), cpu / 100.0, cpu > 80 ? "#f87171" : cpu > 50 ? "#fbbf24" : "#4ade80"));
        content.getChildren().add(createMonitorRow("💾  RAM", ramUsed + " MB / " + ramTotal + " MB", ramPct, ramPct > 0.8 ? "#f87171" : ramPct > 0.5 ? "#fbbf24" : "#4ade80"));
        content.getChildren().add(createInfoRow("☕  Java", System.getProperty("java.version")));
        content.getChildren().add(createInfoRow("💻  OS", System.getProperty("os.name") + " " + System.getProperty("os.arch")));
        content.getChildren().add(createInfoRow("📁  Katalog", System.getProperty("user.home") + "/.onyxclient"));

        Button refreshBtn = new Button("🔄  Odśwież");
        refreshBtn.setStyle(getBtnStyle()); refreshBtn.setCursor(Cursor.HAND);
        refreshBtn.setOnMouseEntered(e -> refreshBtn.setStyle(getBtnHoverStyle()));
        refreshBtn.setOnMouseExited(e -> refreshBtn.setStyle(getBtnStyle()));
        refreshBtn.setOnAction(e -> switchSection("monitor"));
        content.getChildren().add(refreshBtn);
        return content;
    }

    private HBox createMonitorRow(String label, String value, double pct, String color) {
        VBox box = new VBox(6); box.setPadding(new Insets(12, 16, 12, 16));
        box.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 10;");
        HBox header = new HBox(); header.setAlignment(Pos.CENTER_LEFT);
        Label lbl = new Label(label); lbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); lbl.setTextFill(Color.WHITE);
        HBox.setHgrow(lbl, Priority.ALWAYS);
        Label val = new Label(value); val.setFont(Font.font("Arial", 12)); val.setTextFill(Color.web(color));
        header.getChildren().addAll(lbl, val);
        javafx.scene.control.ProgressBar bar = new javafx.scene.control.ProgressBar(pct);
        bar.setPrefWidth(860); bar.setPrefHeight(6);
        bar.setStyle("-fx-accent: " + color + "; -fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 4;");
        box.getChildren().addAll(header, bar);
        HBox wrapper = new HBox(box); HBox.setHgrow(box, Priority.ALWAYS);
        return wrapper;
    }

    private HBox createInfoRow(String label, String value) {
        HBox row = new HBox(16); row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 16, 10, 16));
        row.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 8;");
        Label lbl = new Label(label); lbl.setFont(Font.font("Arial", 12)); lbl.setTextFill(Color.web("#a78bfa")); lbl.setPrefWidth(120);
        Label val = new Label(value); val.setFont(Font.font("Arial", 12)); val.setTextFill(Color.web("#c4b5fd"));
        row.getChildren().addAll(lbl, val);
        return row;
    }

    // ─── COSMETICS PANEL ─────────────────────────────────────────────────────

    private ScrollPane createCosmeticsPanel() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("🎭  Kosmetyki");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Label sub = new Label("Personalizuj swojego gracza — jak w Feather Client");
        sub.setFont(Font.font("Arial", 12)); sub.setTextFill(Color.web("#6d6d8a"));
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        content.getChildren().addAll(title, sub, sep);

        // Categories
        String[][] categories = {
            {"🧥", "Płaszcze",    "Kolorowe płaszcze za postacią"},
            {"🪽", "Skrzydła",    "Dekoracyjne skrzydła na plecach"},
            {"🎩", "Nakrycia głowy", "Kapelusze, korony, hełmy"},
            {"🎒", "Plecaki",     "Plecaki i ozdoby na plecach"},
            {"✨", "Efekty cząst.","Cząsteczki wokół gracza"},
            {"🌈", "Ślad gracza", "Kolorowy ślad podczas chodzenia"},
        };

        for (String[] cat : categories) {
            VBox catBox = new VBox(10);
            catBox.setPadding(new Insets(14, 16, 14, 16));
            catBox.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 12; -fx-border-color: rgba(124,58,237,0.15); -fx-border-radius: 12; -fx-border-width: 1;");

            HBox catHeader = new HBox(10); catHeader.setAlignment(Pos.CENTER_LEFT);
            Label catIcon = new Label(cat[0]); catIcon.setFont(Font.font(18));
            Label catName = new Label(cat[1]); catName.setFont(Font.font("Arial", FontWeight.BOLD, 14)); catName.setTextFill(Color.WHITE);
            HBox.setHgrow(catName, Priority.ALWAYS);
            Label catDesc = new Label(cat[2]); catDesc.setFont(Font.font("Arial", 11)); catDesc.setTextFill(Color.web("#6d6d8a"));
            catHeader.getChildren().addAll(catIcon, catName, catDesc);

            // Cosmetic items grid
            HBox itemsRow = new HBox(10);
            String[] itemNames = {"Domyślny", "Fioletowy", "Tęczowy", "Złoty", "Czarny", "+ Więcej"};
            String[] itemColors = {"#555555", "#7c3aed", "#ff6b6b", "#f59e0b", "#1a1a1a", "#333333"};

            for (int i = 0; i < itemNames.length; i++) {
                VBox item = new VBox(6); item.setAlignment(Pos.CENTER);
                item.setPadding(new Insets(8)); item.setCursor(Cursor.HAND);
                item.setPrefWidth(80);

                Rectangle preview = new Rectangle(60, 60);
                preview.setFill(Color.web(itemColors[i]));
                preview.setArcWidth(10); preview.setArcHeight(10);

                // Add visual for each type
                if (cat[1].equals("Płaszcze")) {
                    preview.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web(itemColors[i])),
                        new Stop(1, Color.web(itemColors[i], 0.3))));
                }

                Label itemName = new Label(itemNames[i]);
                itemName.setFont(Font.font("Arial", 9)); itemName.setTextFill(Color.web("#a78bfa"));

                boolean isActive = i == 0;
                item.setStyle(isActive
                    ? "-fx-background-color: rgba(124,58,237,0.2); -fx-background-radius: 8; -fx-border-color: " + themeColor + "; -fx-border-radius: 8; -fx-border-width: 2;"
                    : "-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 8;");

                item.setOnMouseEntered(e -> item.setStyle("-fx-background-color: rgba(124,58,237,0.15); -fx-background-radius: 8;"));
                item.setOnMouseExited(e -> item.setStyle(isActive
                    ? "-fx-background-color: rgba(124,58,237,0.2); -fx-background-radius: 8; -fx-border-color: " + themeColor + "; -fx-border-radius: 8; -fx-border-width: 2;"
                    : "-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 8;"));

                item.getChildren().addAll(preview, itemName);
                itemsRow.getChildren().add(item);
            }

            catBox.getChildren().addAll(catHeader, itemsRow);
            content.getChildren().add(catBox);
        }

        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    // ─── EMOTES PANEL ────────────────────────────────────────────────────────

    private ScrollPane createEmotesPanel() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("💃  Emotki");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Label sub = new Label("Animacje postaci — aktywuj klawiszem B w grze");
        sub.setFont(Font.font("Arial", 12)); sub.setTextFill(Color.web("#6d6d8a"));
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        content.getChildren().addAll(title, sub, sep);

        // Emote grid
        String[][] emotes = {
            {"👋", "Machanie",      "Pomachaj do innych graczy",         "B"},
            {"🕺", "Taniec",        "Klasyczny taniec",                  "N"},
            {"🤝", "Uścisk dłoni",  "Przywitaj się ze znajomym",         "M"},
            {"💪", "Flex",          "Pokaż siłę po wygranej walce",      "H"},
            {"🙌", "Oklaski",       "Klaszcz z radości",                 "J"},
            {"🤸", "Salto",         "Efektowne salto w tył",             "K"},
            {"😴", "Spanie",        "Połóż się i śpij",                  "L"},
            {"🎉", "Świętowanie",   "Rzuć konfetti i świętuj",           "U"},
            {"🫡", "Salut",         "Oddaj honory",                      "I"},
            {"🤣", "Śmiech",        "Śmiej się głośno",                  "O"},
            {"🧎", "Klęczenie",     "Uklęknij przed przeciwnikiem",      "P"},
            {"🏃", "Sprint emote",  "Biegaj w miejscu",                  "Y"},
        };

        javafx.scene.layout.FlowPane grid = new javafx.scene.layout.FlowPane(12, 12);
        for (String[] emote : emotes) {
            VBox card = new VBox(8); card.setAlignment(Pos.CENTER);
            card.setPadding(new Insets(14, 12, 14, 12));
            card.setPrefWidth(160);
            card.setCursor(Cursor.HAND);
            card.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 12; -fx-border-color: rgba(124,58,237,0.15); -fx-border-radius: 12; -fx-border-width: 1;");

            Label icon = new Label(emote[0]); icon.setFont(Font.font(32));
            Label name = new Label(emote[1]); name.setFont(Font.font("Arial", FontWeight.BOLD, 12)); name.setTextFill(Color.WHITE);
            Label desc = new Label(emote[2]); desc.setFont(Font.font("Arial", 9)); desc.setTextFill(Color.web("#6d6d8a")); desc.setWrapText(true); desc.setMaxWidth(140);
            Label key = new Label("Klawisz: " + emote[3]); key.setFont(Font.font("Arial", 9)); key.setTextFill(Color.web(themeColor));

            card.setOnMouseEntered(e -> card.setStyle("-fx-background-color: rgba(124,58,237,0.15); -fx-background-radius: 12; -fx-border-color: " + themeColor + "; -fx-border-radius: 12; -fx-border-width: 1;"));
            card.setOnMouseExited(e -> card.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 12; -fx-border-color: rgba(124,58,237,0.15); -fx-border-radius: 12; -fx-border-width: 1;"));
            card.setOnMouseClicked(e -> {
                // TODO: send emote command to game via socket/file
                System.out.println("[OnyxClient] Emote: " + emote[1]);
            });

            card.getChildren().addAll(icon, name, desc, key);
            grid.getChildren().add(card);
        }
        content.getChildren().add(grid);

        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    // ─── LEADERBOARD PANEL ───────────────────────────────────────────────────

    private VBox createLeaderboardPanel() {
        VBox content = new VBox(12);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");
        Label title = new Label("🏆  Ranking graczy");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        content.getChildren().addAll(title, sep);

        // Build ranking from real local data
        List<String[]> entries = new ArrayList<>();

        // Add current user with real playtime
        long myTime = SessionStats.getTotalPlaytimeMinutes();
        if (loggedInUser != null && myTime > 0) {
            entries.add(new String[]{loggedInUser, SessionStats.formatTime(myTime), String.valueOf(myTime)});
        }

        // Sort by playtime descending
        entries.sort((a, b) -> Long.compare(
            SafeUtils.tryGet(() -> Long.parseLong(b[2]), 0L),
            SafeUtils.tryGet(() -> Long.parseLong(a[2]), 0L)
        ));

        if (entries.isEmpty()) {
            Label empty = new Label("Brak danych. Zagraj w Minecraft aby pojawić się w rankingu!");
            empty.setFont(Font.font("Arial", 12)); empty.setTextFill(Color.web("#4a4a6a"));
            content.getChildren().add(empty);
        } else {
            String[] medals = {"👑", "🥈", "🥉"};
            for (int i = 0; i < entries.size(); i++) {
                String[] e = entries.get(i);
                HBox row = new HBox(16); row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(12, 16, 12, 16));
                String bg = i == 0 ? "rgba(124,58,237,0.2)" : "rgba(255,255,255,0.03)";
                row.setStyle("-fx-background-color: " + bg + "; -fx-background-radius: 10;");

                Label rank = new Label(i < medals.length ? medals[i] : "#" + (i+1));
                rank.setFont(Font.font("Arial", FontWeight.BOLD, 16)); rank.setTextFill(Color.web("#a78bfa")); rank.setPrefWidth(40);
                Label name = new Label(e[0]); name.setFont(Font.font("Arial", FontWeight.BOLD, 14)); name.setTextFill(Color.WHITE);
                HBox.setHgrow(name, Priority.ALWAYS);
                Label time = new Label("⏱ " + e[1]); time.setFont(Font.font("Arial", 12)); time.setTextFill(Color.web("#6d6d8a"));
                row.getChildren().addAll(rank, name, time);
                content.getChildren().add(row);
            }
        }

        // Admin: reset button
        if (AdminSystem.isAdmin()) {
            Button resetBtn = makeAdminBtn("🗑  Wyzeruj ranking", "#f87171");
            resetBtn.setOnAction(e -> {
                SessionStats.resetStats();
                switchSection("leaderboard");
            });
            content.getChildren().add(resetBtn);
        }

        return content;
    }

    // ─── CLANS PANEL ─────────────────────────────────────────────────────────

    private VBox createClansPanel() {
        VBox content = new VBox(14);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");
        Label title = new Label("⚔  Klany");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        content.getChildren().addAll(title, sep);

        // Create clan row
        Label createLbl = new Label("Utwórz klan");
        createLbl.setFont(Font.font("Arial", FontWeight.BOLD, 14)); createLbl.setTextFill(Color.web("#a78bfa"));
        HBox createRow = new HBox(10); createRow.setAlignment(Pos.CENTER_LEFT);
        TextField clanName = new TextField(); clanName.setPromptText("Nazwa klanu...");
        clanName.setPrefHeight(38); clanName.setStyle(getFieldStyle()); HBox.setHgrow(clanName, Priority.ALWAYS);
        TextField clanTag = new TextField(); clanTag.setPromptText("Tag [max 5]");
        clanTag.setPrefHeight(38); clanTag.setPrefWidth(100); clanTag.setStyle(getFieldStyle());
        Button createBtn = new Button("Utwórz");
        createBtn.setPrefHeight(38); createBtn.setStyle(getBtnStyle()); createBtn.setCursor(Cursor.HAND);
        createBtn.setOnMouseEntered(e -> createBtn.setStyle(getBtnHoverStyle()));
        createBtn.setOnMouseExited(e -> createBtn.setStyle(getBtnStyle()));
        createRow.getChildren().addAll(clanName, clanTag, createBtn);

        Label statusLbl = new Label("");
        statusLbl.setFont(Font.font("Arial", 11)); statusLbl.setTextFill(Color.web("#f87171"));

        content.getChildren().addAll(createLbl, createRow, statusLbl);

        // Clan list
        VBox clanListBox = new VBox(8);
        content.getChildren().add(clanListBox);

        Runnable[] refreshClansRef = {null};
        Runnable refreshClans = () -> {
            clanListBox.getChildren().clear();
            List<String[]> clans = ClanManager.loadClans();
            if (clans.isEmpty()) {
                Label empty = new Label("Brak klanów. Bądź pierwszy!");
                empty.setFont(Font.font("Arial", 12)); empty.setTextFill(Color.web("#4a4a6a"));
                clanListBox.getChildren().add(empty);
                return;
            }
            String[] tagColors = {"#f87171", "#a78bfa", "#4ade80", "#60a5fa", "#fbbf24", "#f472b6"};
            int colorIdx = 0;
            for (String[] c : clans) {
                String tag     = SafeUtils.arrayGet(c, 0, "???");
                String name    = SafeUtils.arrayGet(c, 1, "Nieznany");
                String members = SafeUtils.arrayGet(c, 2, "1");
                String owner   = SafeUtils.arrayGet(c, 3, "");
                String color   = tagColors[colorIdx % tagColors.length];
                colorIdx++;

                HBox row = new HBox(14); row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(12, 16, 12, 16));
                row.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 10; -fx-border-color: rgba(124,58,237,0.15); -fx-border-radius: 10; -fx-border-width: 1;");

                Label tagLbl = new Label("[" + tag + "]");
                tagLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); tagLbl.setTextFill(Color.web(color)); tagLbl.setPrefWidth(70);
                Label nameLbl = new Label(name);
                nameLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); nameLbl.setTextFill(Color.WHITE); HBox.setHgrow(nameLbl, Priority.ALWAYS);
                Label membersLbl = new Label("👥 " + members + " członków");
                membersLbl.setFont(Font.font("Arial", 11)); membersLbl.setTextFill(Color.web("#6d6d8a"));

                Button joinBtn = new Button("Dołącz"); joinBtn.setCursor(Cursor.HAND); joinBtn.setPrefHeight(28);
                joinBtn.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: #a78bfa; -fx-font-size: 11px;");
                joinBtn.setOnAction(ev -> {
                    ClanManager.joinClan(tag, loggedInUser);
                    if (refreshClansRef[0] != null) refreshClansRef[0].run();
                });

                row.getChildren().addAll(tagLbl, nameLbl, membersLbl, joinBtn);

                if (AdminSystem.isAdmin()) {
                    Button delBtn = new Button("🗑");
                    delBtn.setCursor(Cursor.HAND); delBtn.setPrefHeight(28);
                    delBtn.setStyle("-fx-background-color: rgba(248,113,113,0.15); -fx-border-color: rgba(248,113,113,0.4); -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: #f87171;");
                    delBtn.setOnAction(ev -> { ClanManager.deleteClan(tag); if (refreshClansRef[0] != null) refreshClansRef[0].run(); });
                    row.getChildren().add(delBtn);
                }

                clanListBox.getChildren().add(row);
            }
        };
        refreshClansRef[0] = refreshClans;

        refreshClans.run();

        createBtn.setOnAction(e -> {
            String name = clanName.getText().trim();
            String tag  = clanTag.getText().trim();
            if (SafeUtils.isBlank(name) || SafeUtils.isBlank(tag)) {
                statusLbl.setText("⚠ Wpisz nazwę i tag klanu!");
                return;
            }
            boolean ok = ClanManager.createClan(tag, name, SafeUtils.safe(loggedInUser, "Unknown"));
            if (ok) {
                clanName.clear(); clanTag.clear();
                statusLbl.setText("✅ Klan utworzony!");
                statusLbl.setTextFill(Color.web("#4ade80"));
                refreshClans.run();
            } else {
                statusLbl.setText("❌ Tag już zajęty lub błąd!");
                statusLbl.setTextFill(Color.web("#f87171"));
            }
        });

        return content;
    }

    // ─── MOD MANAGER PANEL ───────────────────────────────────────────────────

    private ScrollPane createModManagerPanel() {
        VBox content = new VBox(12);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("📦  Menedżer modów");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        content.getChildren().addAll(title, sep);

        // Source tabs: Modrinth | CurseForge | Zainstalowane
        HBox tabRow = new HBox(0); tabRow.setAlignment(Pos.CENTER_LEFT);
        String[] tabNames = {"🟢  Modrinth", "🔥  CurseForge", "✅  Zainstalowane"};
        int[] activeTab = {0};
        List<Button> tabBtns = new ArrayList<>();
        VBox modListBox = new VBox(8);

        for (int i = 0; i < tabNames.length; i++) {
            final int idx = i;
            Button tb = new Button(tabNames[i]);
            tb.setPrefHeight(34); tb.setCursor(Cursor.HAND);
            tb.setStyle(idx == 0 ? getTabActiveStyle() : getTabInactiveStyle());
            tb.setOnAction(e -> {
                activeTab[0] = idx;
                tabBtns.forEach(b -> b.setStyle(getTabInactiveStyle()));
                tb.setStyle(getTabActiveStyle());
                refreshModList(modListBox, idx, "");
            });
            tabBtns.add(tb);
            tabRow.getChildren().add(tb);
        }
        content.getChildren().add(tabRow);

        // Search bar
        HBox searchRow = new HBox(10); searchRow.setAlignment(Pos.CENTER_LEFT);
        TextField searchField = new TextField();
        searchField.setPromptText("Szukaj modów...");
        searchField.setPrefHeight(38); searchField.setStyle(getFieldStyle());
        HBox.setHgrow(searchField, Priority.ALWAYS);

        ComboBox<String> categoryCombo = new ComboBox<>();
        categoryCombo.getItems().addAll("Wszystkie", "FPS/Optymalizacja", "PVP", "Utility", "Shadery", "HUD");
        categoryCombo.setValue("Wszystkie");
        categoryCombo.setPrefHeight(38); categoryCombo.setStyle(getComboStyle());

        Button searchBtn = new Button("🔍 Szukaj");
        searchBtn.setPrefHeight(38); searchBtn.setStyle(getBtnStyle()); searchBtn.setCursor(Cursor.HAND);
        searchBtn.setOnMouseEntered(e -> searchBtn.setStyle(getBtnHoverStyle()));
        searchBtn.setOnMouseExited(e -> searchBtn.setStyle(getBtnStyle()));
        searchBtn.setOnAction(e -> {
            refreshModList(modListBox, activeTab[0], searchField.getText().trim());
        });
        searchRow.getChildren().addAll(searchField, categoryCombo, searchBtn);
        content.getChildren().add(searchRow);

        // Mod list
        content.getChildren().add(modListBox);
        refreshModList(modListBox, 0, "");

        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private String getTabActiveStyle() {
        return "-fx-background-color: " + themeColor + "; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 6 18 6 18; -fx-background-radius: 0; -fx-cursor: hand;";
    }
    private String getTabInactiveStyle() {
        return "-fx-background-color: rgba(255,255,255,0.05); -fx-text-fill: #6d6d8a; -fx-font-size: 12px; -fx-padding: 6 18 6 18; -fx-background-radius: 0; -fx-cursor: hand; -fx-border-color: rgba(124,58,237,0.2); -fx-border-width: 1;";
    }

    private void refreshModList(VBox box, int source, String query) {
        box.getChildren().clear();

        // Modrinth mods
        String[][][] allMods = {
            // Modrinth
            {
                {"Sodium",          "Drastycznie zwiększa FPS — zamiennik OptiFine",         "FPS/Optymalizacja", "✅"},
                {"Lithium",         "Optymalizacja logiki gry i ticków",                     "FPS/Optymalizacja", "✅"},
                {"Iris Shaders",    "Shadery z minimalnym wpływem na FPS",                   "Shadery",           "⬇"},
                {"FerriteCore",     "Redukcja zużycia RAM nawet o 40%",                      "FPS/Optymalizacja", "✅"},
                {"EntityCulling",   "Nie renderuje niewidocznych bytów",                     "FPS/Optymalizacja", "✅"},
                {"Krypton",         "Optymalizacja stosu sieciowego — lepszy ping",          "PVP",               "✅"},
                {"Starlight",       "Przepisany silnik oświetlenia",                         "FPS/Optymalizacja", "✅"},
                {"ModMenu",         "Przeglądarka zainstalowanych modów",                    "Utility",           "⬇"},
                {"Continuity",      "Połączone tekstury jak OptiFine",                       "Utility",           "⬇"},
                {"BetterF3",        "Ładniejszy ekran debugowania F3",                       "HUD",               "⬇"},
                {"Xaero's Minimap", "Minimapa z waypoints",                                  "HUD",               "⬇"},
                {"AppleSkin",       "Pokazuje sytość i regenerację",                         "HUD",               "⬇"},
            },
            // CurseForge
            {
                {"OptiFine",        "Klasyczna optymalizacja grafiki i shadery",             "FPS/Optymalizacja", "⬇"},
                {"JourneyMap",      "Pełna mapa świata z waypoints",                         "HUD",               "⬇"},
                {"Just Enough Items","Przeglądarka receptur i itemów",                       "Utility",           "⬇"},
                {"Waystones",       "Teleportacja przez kamienie",                           "Utility",           "⬇"},
                {"Inventory Tweaks","Automatyczne sortowanie ekwipunku",                     "Utility",           "⬇"},
                {"Damage Indicators","Pokazuje HP wrogów",                                   "PVP",               "⬇"},
                {"ArmorStatusHUD",  "Status zbroi w HUD",                                   "HUD",               "⬇"},
                {"StatusEffectHUD", "Efekty mikstur w HUD",                                 "HUD",               "⬇"},
            },
            // Installed
            {
                {"Sodium",          "Drastycznie zwiększa FPS",                              "FPS/Optymalizacja", "✅"},
                {"Lithium",         "Optymalizacja logiki gry",                              "FPS/Optymalizacja", "✅"},
                {"FerriteCore",     "Redukcja zużycia RAM",                                  "FPS/Optymalizacja", "✅"},
                {"EntityCulling",   "Nie renderuje niewidocznych bytów",                     "FPS/Optymalizacja", "✅"},
                {"Krypton",         "Optymalizacja sieci",                                   "PVP",               "✅"},
                {"Starlight",       "Silnik oświetlenia",                                    "FPS/Optymalizacja", "✅"},
                {"OnyxClient Mod",  "HUD, ESP, Kosmetyki, Emotki",                          "Utility",           "✅"},
            }
        };

        String[] sourceMods_names = {};
        String[][] mods = source < allMods.length ? allMods[source] : new String[0][];

        for (String[] m : mods) {
            if (!query.isEmpty() && !m[0].toLowerCase().contains(query.toLowerCase())
                && !m[1].toLowerCase().contains(query.toLowerCase())) continue;

            HBox row = new HBox(14); row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(12, 16, 12, 16));
            row.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 10; -fx-border-color: rgba(124,58,237,0.12); -fx-border-radius: 10; -fx-border-width: 1;");

            // Icon placeholder
            Rectangle icon = new Rectangle(36, 36);
            icon.setFill(Color.web(themeColor, 0.3));
            icon.setArcWidth(8); icon.setArcHeight(8);

            VBox info = new VBox(3); HBox.setHgrow(info, Priority.ALWAYS);
            Label nameLbl = new Label(m[0]); nameLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); nameLbl.setTextFill(Color.WHITE);
            Label descLbl = new Label(m[1]); descLbl.setFont(Font.font("Arial", 11)); descLbl.setTextFill(Color.web("#6d6d8a"));
            Label catLbl  = new Label(m[2]);  catLbl.setFont(Font.font("Arial", 10));  catLbl.setTextFill(Color.web(themeColor));
            info.getChildren().addAll(nameLbl, descLbl, catLbl);

            boolean installed = m[3].equals("✅");
            Button actionBtn = new Button(installed ? "✅ Zainstalowany" : "⬇ Pobierz");
            actionBtn.setCursor(Cursor.HAND); actionBtn.setPrefHeight(32);
            actionBtn.setStyle(installed
                ? "-fx-background-color: rgba(74,222,128,0.15); -fx-border-color: rgba(74,222,128,0.4); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #4ade80; -fx-font-size: 11px;"
                : "-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #a78bfa; -fx-font-size: 11px;");

            if (!installed) {
                actionBtn.setOnAction(e -> {
                    actionBtn.setText("⏳ Pobieranie...");
                    actionBtn.setDisable(true);
                    // TODO: actual download from Modrinth/CurseForge API
                    javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(javafx.util.Duration.seconds(2));
                    pause.setOnFinished(ev -> {
                        actionBtn.setText("✅ Zainstalowany");
                        actionBtn.setStyle("-fx-background-color: rgba(74,222,128,0.15); -fx-border-color: rgba(74,222,128,0.4); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #4ade80; -fx-font-size: 11px;");
                        actionBtn.setDisable(false);
                    });
                    pause.play();
                });
            }

            row.getChildren().addAll(icon, info, actionBtn);
            box.getChildren().add(row);
        }

        if (box.getChildren().isEmpty()) {
            Label empty = new Label("Brak wyników dla: \"" + query + "\"");
            empty.setFont(Font.font("Arial", 12)); empty.setTextFill(Color.web("#4a4a6a"));
            box.getChildren().add(empty);
        }
    }

    // ─── RESOURCE PACKS PANEL ────────────────────────────────────────────────

    private VBox createResourcePacksPanel() {
        VBox content = new VBox(14);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");
        Label title = new Label("🎨  Paczki zasobów");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));

        Button openFolderBtn = new Button("📁  Otwórz folder resource packs");
        openFolderBtn.setStyle(getBtnStyle()); openFolderBtn.setCursor(Cursor.HAND);
        openFolderBtn.setOnMouseEntered(e -> openFolderBtn.setStyle(getBtnHoverStyle()));
        openFolderBtn.setOnMouseExited(e -> openFolderBtn.setStyle(getBtnStyle()));
        openFolderBtn.setOnAction(e -> {
            try {
                java.nio.file.Path rpDir = java.nio.file.Paths.get(System.getProperty("user.home"), ".onyxclient", "minecraft", "resourcepacks");
                java.nio.file.Files.createDirectories(rpDir);
                java.awt.Desktop.getDesktop().open(rpDir.toFile());
            } catch (Exception ignored) {}
        });

        content.getChildren().addAll(title, sep, openFolderBtn);

        // Scan resource packs folder
        java.nio.file.Path rpDir = java.nio.file.Paths.get(System.getProperty("user.home"), ".onyxclient", "minecraft", "resourcepacks");
        try {
            if (java.nio.file.Files.exists(rpDir)) {
                java.nio.file.Files.list(rpDir).forEach(p -> {
                    HBox row = new HBox(14); row.setAlignment(Pos.CENTER_LEFT);
                    row.setPadding(new Insets(10, 16, 10, 16));
                    row.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 10;");
                    Label nameLbl = new Label("🎨 " + p.getFileName()); nameLbl.setFont(Font.font("Arial", 13)); nameLbl.setTextFill(Color.web("#c4b5fd")); HBox.setHgrow(nameLbl, Priority.ALWAYS);
                    content.getChildren().add(row);
                    row.getChildren().add(nameLbl);
                });
            }
        } catch (Exception ignored) {}

        if (content.getChildren().size() <= 3) {
            Label empty = new Label("Brak paczek zasobów. Dodaj pliki .zip do folderu resource packs.");
            empty.setFont(Font.font("Arial", 12)); empty.setTextFill(Color.web("#4a4a6a"));
            content.getChildren().add(empty);
        }
        return content;
    }

    // ─── WORLD BACKUP PANEL ──────────────────────────────────────────────────

    private VBox createWorldBackupPanel() {
        VBox content = new VBox(14);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");
        Label title = new Label("💾  Backup światów");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        content.getChildren().addAll(title, sep);

        java.nio.file.Path savesDir = java.nio.file.Paths.get(System.getProperty("user.home"), ".onyxclient", "minecraft", "saves");
        java.nio.file.Path backupDir = java.nio.file.Paths.get(System.getProperty("user.home"), ".onyxclient", "backups");

        Button backupAllBtn = new Button("💾  Zrób backup wszystkich światów");
        backupAllBtn.setStyle(getBtnStyle()); backupAllBtn.setCursor(Cursor.HAND);
        backupAllBtn.setOnMouseEntered(e -> backupAllBtn.setStyle(getBtnHoverStyle()));
        backupAllBtn.setOnMouseExited(e -> backupAllBtn.setStyle(getBtnStyle()));
        backupAllBtn.setOnAction(e -> {
            Thread.ofVirtual().start(() -> {
                try {
                    java.nio.file.Files.createDirectories(backupDir);
                    if (java.nio.file.Files.exists(savesDir)) {
                        String timestamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
                        java.nio.file.Path dest = backupDir.resolve("backup_" + timestamp);
                        copyDir(savesDir, dest);
                        javafx.application.Platform.runLater(() -> switchSection("worldbackup"));
                    }
                } catch (Exception ex) { System.err.println("[Backup] " + ex.getMessage()); }
            });
        });

        Button openBackupBtn = new Button("📁  Otwórz folder backupów");
        openBackupBtn.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #a78bfa;");
        openBackupBtn.setCursor(Cursor.HAND);
        openBackupBtn.setOnAction(e -> {
            try { java.nio.file.Files.createDirectories(backupDir); java.awt.Desktop.getDesktop().open(backupDir.toFile()); } catch (Exception ignored) {}
        });

        HBox btnRow = new HBox(10, backupAllBtn, openBackupBtn);
        content.getChildren().add(btnRow);

        // List worlds
        Label worldsLbl = new Label("Światy singleplayer:");
        worldsLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); worldsLbl.setTextFill(Color.web("#a78bfa"));
        content.getChildren().add(worldsLbl);

        try {
            if (java.nio.file.Files.exists(savesDir)) {
                java.nio.file.Files.list(savesDir).filter(p -> java.nio.file.Files.isDirectory(p)).forEach(world -> {
                    HBox row = new HBox(14); row.setAlignment(Pos.CENTER_LEFT);
                    row.setPadding(new Insets(10, 16, 10, 16));
                    row.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 10;");
                    Label nameLbl = new Label("🌍 " + world.getFileName()); nameLbl.setFont(Font.font("Arial", 13)); nameLbl.setTextFill(Color.web("#c4b5fd")); HBox.setHgrow(nameLbl, Priority.ALWAYS);
                    Button backupBtn = new Button("Backup"); backupBtn.setCursor(Cursor.HAND); backupBtn.setPrefHeight(28);
                    backupBtn.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: #a78bfa; -fx-font-size: 11px;");
                    backupBtn.setOnAction(ev -> {
                        Thread.ofVirtual().start(() -> {
                            try {
                                java.nio.file.Files.createDirectories(backupDir);
                                String ts = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
                                copyDir(world, backupDir.resolve(world.getFileName() + "_" + ts));
                            } catch (Exception ex) { System.err.println("[Backup] " + ex.getMessage()); }
                        });
                    });
                    row.getChildren().addAll(nameLbl, backupBtn);
                    content.getChildren().add(row);
                });
            } else {
                Label empty = new Label("Brak światów. Zagraj w trybie singleplayer aby zobaczyć światy.");
                empty.setFont(Font.font("Arial", 12)); empty.setTextFill(Color.web("#4a4a6a"));
                content.getChildren().add(empty);
            }
        } catch (Exception ignored) {}

        // List backups
        Label backupsLbl = new Label("Istniejące backupy:");
        backupsLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); backupsLbl.setTextFill(Color.web("#a78bfa"));
        content.getChildren().add(backupsLbl);
        try {
            if (java.nio.file.Files.exists(backupDir)) {
                java.nio.file.Files.list(backupDir).sorted(java.util.Comparator.reverseOrder()).limit(5).forEach(b -> {
                    HBox row = new HBox(14); row.setAlignment(Pos.CENTER_LEFT);
                    row.setPadding(new Insets(8, 16, 8, 16));
                    row.setStyle("-fx-background-color: rgba(255,255,255,0.02); -fx-background-radius: 8;");
                    Label nameLbl = new Label("📦 " + b.getFileName()); nameLbl.setFont(Font.font("Arial", 11)); nameLbl.setTextFill(Color.web("#6d6d8a"));
                    row.getChildren().add(nameLbl);
                    content.getChildren().add(row);
                });
            }
        } catch (Exception ignored) {}

        return content;
    }

    private void copyDir(java.nio.file.Path src, java.nio.file.Path dest) throws Exception {
        java.nio.file.Files.walk(src).forEach(s -> {
            try {
                java.nio.file.Path d = dest.resolve(src.relativize(s));
                if (java.nio.file.Files.isDirectory(s)) java.nio.file.Files.createDirectories(d);
                else java.nio.file.Files.copy(s, d, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignored) {}
        });
    }

    private ScrollPane createModsPanel() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Mody FPS & Ping");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        title.setTextFill(Color.WHITE);

        Label sub = new Label("Zainstalowane automatycznie na każdej wersji — zoptymalizowane pod PVP");
        sub.setFont(Font.font("Arial", 12)); sub.setTextFill(Color.web("#6d6d8a"));

        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web("#7c3aed", 0.25));

        // Mod list
        String[][] mods = {
            {"⚡", "Sodium",         "Drastycznie zwiększa FPS — zamiennik OptiFine",          "ON",  "Wszystkie"},
            {"⚡", "Lithium",        "Optymalizacja logiki gry i ticków",                       "ON",  "Wszystkie"},
            {"⚡", "Phosphor",       "Optymalizacja silnika oświetlenia",                       "ON",  "Wszystkie"},
            {"🌐", "FerriteCore",    "Redukcja zużycia RAM",                                    "ON",  "1.16+"},
            {"🌐", "Krypton",        "Optymalizacja stosu sieciowego — lepszy ping",            "ON",  "Wszystkie"},
            {"🎯", "EntityCulling",  "Nie renderuje niewidocznych bytów — więcej FPS",          "ON",  "Wszystkie"},
            {"🎯", "ImmediatelyFast","Szybsze renderowanie UI i ekwipunku",                     "ON",  "1.18+"},
            {"🔧", "Starlight",      "Przepisany silnik oświetlenia — szybszy chunk load",      "ON",  "Wszystkie"},
            {"🔧", "LazyDFU",        "Szybszy start gry",                                       "ON",  "Wszystkie"},
            {"🎨", "Iris Shaders",   "Shadery z minimalnym wpływem na FPS",                     "OFF", "1.16+"},
        };

        for (String[] mod : mods) {
            content.getChildren().add(createModRow(mod[0], mod[1], mod[2], mod[3], mod[4]));
        }

        content.getChildren().addAll(0, java.util.List.of(title, sub, sep));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private HBox createModRow(String icon, String name, String desc, String state, String versions) {
        HBox row = new HBox(14); row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 16, 12, 16));
        row.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 10; -fx-border-color: rgba(124,58,237,0.15); -fx-border-radius: 10; -fx-border-width: 1;");

        Label iconLbl = new Label(icon); iconLbl.setFont(Font.font(18));

        VBox info = new VBox(3); HBox.setHgrow(info, Priority.ALWAYS);
        Label nameLbl = new Label(name); nameLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); nameLbl.setTextFill(Color.WHITE);
        Label descLbl = new Label(desc); descLbl.setFont(Font.font("Arial", 11)); descLbl.setTextFill(Color.web("#6d6d8a"));
        info.getChildren().addAll(nameLbl, descLbl);

        Label verLbl = new Label(versions); verLbl.setFont(Font.font("Arial", 10)); verLbl.setTextFill(Color.web("#4a4a6a"));

        // Toggle switch
        boolean[] on = {state.equals("ON")};
        Button toggle = new Button(on[0] ? "ON" : "OFF");
        toggle.setPrefWidth(52); toggle.setPrefHeight(26);
        toggle.setFont(Font.font("Arial", FontWeight.BOLD, 10));
        toggle.setCursor(Cursor.HAND);
        toggle.setStyle(on[0] ? getToggleOnStyle() : getToggleOffStyle());
        toggle.setOnAction(e -> {
            on[0] = !on[0];
            toggle.setText(on[0] ? "ON" : "OFF");
            toggle.setStyle(on[0] ? getToggleOnStyle() : getToggleOffStyle());
        });

        row.getChildren().addAll(iconLbl, info, verLbl, toggle);
        return row;
    }

    private String getToggleOnStyle()  { return "-fx-background-color: " + themeColor + "; -fx-text-fill: white; -fx-background-radius: 6;"; }
    private String getToggleOffStyle() { return "-fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #6d6d8a; -fx-background-radius: 6;"; }

    private Button makeAdminBtn(String text, String color) {
        Button btn = new Button(text);
        btn.setCursor(Cursor.HAND); btn.setPrefHeight(30);
        btn.setStyle("-fx-background-color: rgba(0,0,0,0.2); -fx-border-color: " + color + "; -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: " + color + "; -fx-font-size: 11px;");
        btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: " + color + "22; -fx-border-color: " + color + "; -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 11px;"));
        btn.setOnMouseExited(e  -> btn.setStyle("-fx-background-color: rgba(0,0,0,0.2); -fx-border-color: " + color + "; -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: " + color + "; -fx-font-size: 11px;"));
        return btn;
    }

    private String getThemeBtnStyle(String color, boolean active) {
        return "-fx-background-color: " + color + ";" +
               "-fx-text-fill: white;" +
               "-fx-background-radius: 8;" +
               "-fx-font-size: 11px;" +
               "-fx-padding: 6 14 6 14;" +
               (active ? "-fx-border-color: white; -fx-border-width: 2; -fx-border-radius: 8;" : "-fx-opacity: 0.55;");
    }

    private void applyTheme(String color) {
        themeColor = color;
        // Refresh glow blobs
        try {
            Pane bgPane = (Pane) root.getChildren().get(0);
            bgPane.getChildren().stream()
                .filter(n -> n instanceof Rectangle && ((Rectangle)n).getEffect() instanceof GaussianBlur)
                .forEach(n -> ((Rectangle)n).setFill(Color.web(color, 0.13)));
        } catch (Exception ignored) {}
        // Refresh top bar logo color
        try {
            HBox bar = (HBox) mainLayout.getTop();
            bar.getChildren().stream()
                .filter(n -> n instanceof Label)
                .map(n -> (Label) n)
                .findFirst()
                .ifPresent(lbl -> lbl.setTextFill(Color.web(color)));
        } catch (Exception ignored) {}
        // Refresh settings panel so active button updates
        switchSection("settings");
    }
    // ─── SETTINGS PANEL ───────────────────────────────────────────────────────

    private VBox createSettingsPanel() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Ustawienia");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web("#7c3aed", 0.25));
        content.getChildren().addAll(title, sep);

        // Custom background
        content.getChildren().add(createSettingsSection("🖼  Własne tło launchera"));
        HBox bgRow = new HBox(10); bgRow.setAlignment(Pos.CENTER_LEFT);
        Label bgPath = new Label(AccountManager.loadBackground() != null ? AccountManager.loadBackground() : "Domyślne tło (gradient)");
        bgPath.setFont(Font.font("Arial", 11)); bgPath.setTextFill(Color.web("#6d6d8a")); HBox.setHgrow(bgPath, Priority.ALWAYS);
        Button bgBtn = new Button("Wybierz obraz");
        bgBtn.setPrefHeight(36); bgBtn.setCursor(Cursor.HAND);
        bgBtn.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #a78bfa;");
        Button bgClearBtn = new Button("Resetuj");
        bgClearBtn.setPrefHeight(36); bgClearBtn.setCursor(Cursor.HAND);
        bgClearBtn.setStyle("-fx-background-color: rgba(248,113,113,0.1); -fx-border-color: rgba(248,113,113,0.3); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #f87171;");
        bgBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Wybierz tło");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Obrazy", "*.png", "*.jpg", "*.jpeg", "*.gif"));
            java.io.File file = fc.showOpenDialog(stage);
            if (file != null) {
                AccountManager.saveBackground(file.getAbsolutePath());
                bgPath.setText(file.getName());
                applyCustomBackground(file.getAbsolutePath());
            }
        });
        bgClearBtn.setOnAction(e -> {
            AccountManager.saveBackground(null);
            bgPath.setText("Domyślne tło (gradient)");
            applyCustomBackground(null);
        });
        bgRow.getChildren().addAll(bgPath, bgBtn, bgClearBtn);
        content.getChildren().add(bgRow);

        // Theme selector
        content.getChildren().add(createSettingsSection("🎨  Motyw kolorystyczny"));
        HBox themes = new HBox(10); themes.setPadding(new Insets(0, 0, 0, 16));
        String[][] themeColors = {
            {"Fioletowy", "#7c3aed"},
            {"Niebieski", "#2563eb"},
            {"Zielony",   "#059669"},
            {"Czerwony",  "#dc2626"},
            {"Różowy",    "#db2777"}
        };
        List<Button> themeBtns = new ArrayList<>();
        for (String[] t : themeColors) {
            Button tb = new Button(t[0]);
            tb.setCursor(Cursor.HAND);
            tb.setPrefHeight(34);
            String color = t[1];
            // Active state if matches current theme
            boolean active = color.equals(themeColor);
            tb.setStyle(getThemeBtnStyle(color, active));
            themeBtns.add(tb);
            themes.getChildren().add(tb);

            tb.setOnAction(e -> {
                themeColor = color;
                // Update all buttons
                for (int i = 0; i < themeBtns.size(); i++) {
                    themeBtns.get(i).setStyle(getThemeBtnStyle(themeColors[i][1], themeColors[i][1].equals(themeColor)));
                }
                // Apply theme to whole UI
                applyTheme(themeColor);
                AccountManager.saveTheme(themeColor);
            });
        }
        content.getChildren().add(themes);

        // JVM args
        content.getChildren().add(createSettingsSection("⚙  Własne argumenty JVM"));
        TextField jvmField = new TextField("-XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=200");
        jvmField.setPrefHeight(40); jvmField.setStyle(getFieldStyle());
        content.getChildren().add(jvmField);

        // Java path
        content.getChildren().add(createSettingsSection("☕  Ścieżka do Java"));
        HBox javaRow = new HBox(10); javaRow.setAlignment(Pos.CENTER_LEFT);
        TextField javaField = new TextField(System.getProperty("java.home"));
        javaField.setPrefHeight(40); javaField.setStyle(getFieldStyle()); HBox.setHgrow(javaField, Priority.ALWAYS);
        Button browseBtn = new Button("Przeglądaj");
        browseBtn.setPrefHeight(40); browseBtn.setCursor(Cursor.HAND);
        browseBtn.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #a78bfa;");
        javaRow.getChildren().addAll(javaField, browseBtn);
        content.getChildren().add(javaRow);

        // Toggles
        content.getChildren().add(createSettingsSection("🔧  Opcje"));
        content.getChildren().addAll(
            createSettingsToggle("Automatyczne aktualizacje launchera", true),
            createSettingsToggle("Powiadomienia o nowych wersjach MC", true),
            createSettingsToggle("Zamknij launcher po uruchomieniu gry", false),
            createSettingsToggle("Tryb developerski (logi)", false)
        );

        // ── Dark/Light mode ──────────────────────────────────────────────────
        content.getChildren().add(createSettingsSection("🌙  Tryb wyświetlania"));
        HBox modeRow = new HBox(10); modeRow.setPadding(new Insets(0, 0, 0, 16));
        Button darkBtn  = new Button("🌙 Ciemny");
        Button lightBtn = new Button("☀ Jasny");
        for (Button b : new Button[]{darkBtn, lightBtn}) {
            b.setPrefHeight(34); b.setCursor(Cursor.HAND);
            b.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #a78bfa;");
        }
        darkBtn.setStyle(getBtnStyle()); // dark is default/active
        darkBtn.setOnAction(e -> { /* dark mode already default */ });
        lightBtn.setOnAction(e -> {
            // Apply light mode - change background colors
            root.setStyle("-fx-background-color: #f0f0f5;");
        });
        modeRow.getChildren().addAll(darkBtn, lightBtn);
        content.getChildren().add(modeRow);

        // ── Window size ───────────────────────────────────────────────────────
        content.getChildren().add(createSettingsSection("📐  Rozmiar okna launchera"));
        HBox sizeRow = new HBox(10); sizeRow.setPadding(new Insets(0, 0, 0, 16));
        String[][] sizes = {{"Małe", "900x550"}, {"Normalne", "1100x660"}, {"Duże", "1280x760"}};
        for (String[] s : sizes) {
            Button sBtn = new Button(s[0] + " (" + s[1] + ")");
            sBtn.setPrefHeight(34); sBtn.setCursor(Cursor.HAND);
            sBtn.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #a78bfa;");
            String[] parts = s[1].split("x");
            sBtn.setOnAction(e -> {
                stage.setWidth(Integer.parseInt(parts[0]));
                stage.setHeight(Integer.parseInt(parts[1]));
            });
            sizeRow.getChildren().add(sBtn);
        }
        content.getChildren().add(sizeRow);

        // ── Auto-update ───────────────────────────────────────────────────────
        content.getChildren().add(createSettingsSection("🔄  Aktualizacje"));
        content.getChildren().addAll(
            createSettingsToggle("Auto-aktualizacja launchera", true),
            createSettingsToggle("Powiadomienia o nowych wersjach MC", true),
            createSettingsToggle("Tryb offline (bez internetu)", false)
        );

        // ── Multi-instance ────────────────────────────────────────────────────
        content.getChildren().add(createSettingsSection("🖥  Wiele instancji"));
        content.getChildren().add(createSettingsToggle("Zezwól na wiele instancji MC jednocześnie", false));

        // ── Java Auto-Installer ───────────────────────────────────────────────
        content.getChildren().add(createSettingsSection("☕  Java Auto-Installer"));
        HBox javaAutoRow = new HBox(10); javaAutoRow.setAlignment(Pos.CENTER_LEFT);
        javaAutoRow.setPadding(new Insets(0, 0, 0, 16));
        Label javaVerLbl = new Label("Zainstalowana: Java " + System.getProperty("java.version"));
        javaVerLbl.setFont(Font.font("Arial", 12)); javaVerLbl.setTextFill(Color.web("#4ade80")); HBox.setHgrow(javaVerLbl, Priority.ALWAYS);
        Button javaDownloadBtn = new Button("⬇ Pobierz Java 21");
        javaDownloadBtn.setPrefHeight(34); javaDownloadBtn.setCursor(Cursor.HAND);
        javaDownloadBtn.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #a78bfa;");
        javaDownloadBtn.setOnAction(e -> {
            try { java.awt.Desktop.getDesktop().browse(new java.net.URI("https://adoptium.net/temurin/releases/?version=21")); }
            catch (Exception ignored) {}
        });
        javaAutoRow.getChildren().addAll(javaVerLbl, javaDownloadBtn);
        content.getChildren().add(javaAutoRow);

        // ── Crash Analyzer ────────────────────────────────────────────────────
        content.getChildren().add(createSettingsSection("🔍  Analizator crashy"));
        Button analyzeCrashBtn = new Button("🔍  Analizuj ostatni crash");
        analyzeCrashBtn.setPrefHeight(36); analyzeCrashBtn.setCursor(Cursor.HAND);
        analyzeCrashBtn.setStyle(getBtnStyle());
        analyzeCrashBtn.setOnMouseEntered(e -> analyzeCrashBtn.setStyle(getBtnHoverStyle()));
        analyzeCrashBtn.setOnMouseExited(e -> analyzeCrashBtn.setStyle(getBtnStyle()));
        analyzeCrashBtn.setOnAction(e -> showCrashReport("ostatnia wersja"));
        content.getChildren().add(analyzeCrashBtn);

        // Save button
        Button saveBtn = new Button("Zapisz ustawienia");
        saveBtn.setPrefWidth(200); saveBtn.setPrefHeight(40);
        saveBtn.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        saveBtn.setStyle(getBtnStyle()); saveBtn.setCursor(Cursor.HAND);
        saveBtn.setOnMouseEntered(e -> saveBtn.setStyle(getBtnHoverStyle()));
        saveBtn.setOnMouseExited(e -> saveBtn.setStyle(getBtnStyle()));
        content.getChildren().add(saveBtn);

        return content;
    }

    private Label createSettingsSection(String text) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        lbl.setTextFill(Color.web("#a78bfa"));
        lbl.setPadding(new Insets(8, 0, 0, 0));
        return lbl;
    }

    private HBox createSettingsToggle(String label, boolean defaultOn) {
        HBox row = new HBox(12); row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(8, 16, 8, 16));
        row.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 8;");

        Label lbl = new Label(label); lbl.setFont(Font.font("Arial", 12)); lbl.setTextFill(Color.web("#c4b5fd"));
        HBox.setHgrow(lbl, Priority.ALWAYS);

        boolean[] on = {defaultOn};
        Button toggle = new Button(on[0] ? "ON" : "OFF");
        toggle.setPrefWidth(52); toggle.setPrefHeight(26);
        toggle.setFont(Font.font("Arial", FontWeight.BOLD, 10)); toggle.setCursor(Cursor.HAND);
        toggle.setStyle(on[0] ? getToggleOnStyle() : getToggleOffStyle());
        toggle.setOnAction(e -> {
            on[0] = !on[0];
            toggle.setText(on[0] ? "ON" : "OFF");
            toggle.setStyle(on[0] ? getToggleOnStyle() : getToggleOffStyle());
        });

        row.getChildren().addAll(lbl, toggle);
        return row;
    }

    // ─── SERVERS PANEL ────────────────────────────────────────────────────────

    private VBox createServersPanel() {
        VBox content = new VBox(14);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Ulubione Serwery");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web("#7c3aed", 0.25));

        // Add server row
        HBox addRow = new HBox(10); addRow.setAlignment(Pos.CENTER_LEFT);
        TextField ipField = new TextField(); ipField.setPromptText("IP serwera (np. hypixel.net)");
        ipField.setPrefHeight(40); ipField.setStyle(getFieldStyle()); HBox.setHgrow(ipField, Priority.ALWAYS);
        Button addBtn = new Button("+ Dodaj");
        addBtn.setPrefHeight(40); addBtn.setCursor(Cursor.HAND);
        addBtn.setStyle(getBtnStyle());
        addBtn.setOnMouseEntered(e -> addBtn.setStyle(getBtnHoverStyle()));
        addBtn.setOnMouseExited(e -> addBtn.setStyle(getBtnStyle()));
        addRow.getChildren().addAll(ipField, addBtn);

        content.getChildren().addAll(title, sep, addRow);

        // Default popular servers
        String[][] servers = {
            {"⚔", "Hypixel",       "mc.hypixel.net",      "1.8 - 1.21"},
            {"🏹", "CubeCraft",     "play.cubecraft.net",  "1.8 - 1.21"},
            {"💎", "Mineplex",      "us.mineplex.com",     "1.8 - 1.21"},
            {"🔥", "PvPLegacy",     "pvplegacy.net",       "1.8.9"},
            {"🌍", "Aternos Demo",  "demo.aternos.me",     "Wszystkie"},
        };

        for (String[] s : servers) {
            content.getChildren().add(createServerRow(s[0], s[1], s[2], s[3]));
        }

        return content;
    }

    private HBox createServerRow(String icon, String name, String ip, String versions) {
        HBox row = new HBox(14); row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 16, 12, 16));
        row.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 10; -fx-border-color: rgba(124,58,237,0.15); -fx-border-radius: 10; -fx-border-width: 1;");

        Label iconLbl = new Label(icon); iconLbl.setFont(Font.font(18));
        VBox info = new VBox(3); HBox.setHgrow(info, Priority.ALWAYS);
        Label nameLbl = new Label(name); nameLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); nameLbl.setTextFill(Color.WHITE);
        Label ipLbl = new Label(ip); ipLbl.setFont(Font.font("Arial", 11)); ipLbl.setTextFill(Color.web("#6d6d8a"));
        info.getChildren().addAll(nameLbl, ipLbl);

        Label verLbl = new Label(versions); verLbl.setFont(Font.font("Arial", 10)); verLbl.setTextFill(Color.web("#4a4a6a"));

        Button joinBtn = new Button("Dołącz");
        joinBtn.setCursor(Cursor.HAND); joinBtn.setPrefHeight(30);
        joinBtn.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: #a78bfa; -fx-font-size: 11px;");
        joinBtn.setOnMouseEntered(e -> joinBtn.setStyle("-fx-background-color: rgba(124,58,237,0.4); -fx-border-color: rgba(124,58,237,0.7); -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: white; -fx-font-size: 11px;"));
        joinBtn.setOnMouseExited(e -> joinBtn.setStyle("-fx-background-color: rgba(124,58,237,0.2); -fx-border-color: rgba(124,58,237,0.4); -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: #a78bfa; -fx-font-size: 11px;"));

        row.getChildren().addAll(iconLbl, info, verLbl, joinBtn);
        return row;
    }

    // ─── NEWS PANEL ───────────────────────────────────────────────────────────

    private VBox createNewsPanel() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setStyle("-fx-background-color: transparent;");

        Label title = new Label("📰  Aktualności");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 22)); title.setTextFill(Color.WHITE);
        Rectangle sep = new Rectangle(900, 1); sep.setFill(Color.web(themeColor, 0.25));
        content.getChildren().addAll(title, sep);

        // Admin panel
        if (AdminSystem.isAdmin()) {
            VBox adminBox = new VBox(8);
            adminBox.setPadding(new Insets(12, 16, 12, 16));
            adminBox.setStyle("-fx-background-color: rgba(124,58,237,0.1); -fx-background-radius: 10; -fx-border-color: rgba(124,58,237,0.3); -fx-border-radius: 10; -fx-border-width: 1;");
            Label adminLbl = new Label("👑  Panel admina — Dodaj news");
            adminLbl.setFont(Font.font("Arial", FontWeight.BOLD, 12)); adminLbl.setTextFill(Color.web("#a78bfa"));

            HBox row1 = new HBox(8); row1.setAlignment(Pos.CENTER_LEFT);
            TextField iconField  = new TextField(); iconField.setPromptText("Ikona"); iconField.setPrefWidth(70); iconField.setPrefHeight(34); iconField.setStyle(getFieldStyle());
            TextField titleField = new TextField(); titleField.setPromptText("Tytuł..."); titleField.setPrefHeight(34); titleField.setStyle(getFieldStyle()); HBox.setHgrow(titleField, Priority.ALWAYS);
            row1.getChildren().addAll(iconField, titleField);

            TextField bodyField = new TextField(); bodyField.setPromptText("Treść newsa..."); bodyField.setPrefHeight(34); bodyField.setStyle(getFieldStyle());

            HBox row2 = new HBox(8); row2.setAlignment(Pos.CENTER_LEFT);
            Button addBtn = new Button("+ Dodaj news"); addBtn.setStyle(getBtnStyle()); addBtn.setCursor(Cursor.HAND);
            addBtn.setOnMouseEntered(e -> addBtn.setStyle(getBtnHoverStyle()));
            addBtn.setOnMouseExited(e -> addBtn.setStyle(getBtnStyle()));
            Label statusLbl = new Label(""); statusLbl.setFont(Font.font("Arial", 11));
            row2.getChildren().addAll(addBtn, statusLbl);

            addBtn.setOnAction(e -> {
                boolean ok = NewsManager.addNews(iconField.getText().trim(), titleField.getText().trim(), bodyField.getText().trim());
                if (ok) { iconField.clear(); titleField.clear(); bodyField.clear(); switchSection("news"); }
                else { statusLbl.setText("❌ Błąd!"); statusLbl.setTextFill(Color.web("#f87171")); }
            });

            adminBox.getChildren().addAll(adminLbl, row1, bodyField, row2);
            content.getChildren().add(adminBox);
        }

        // News list from NewsManager
        for (String[] n : NewsManager.loadNews()) {
            String date   = SafeUtils.arrayGet(n, 0, "");
            String icon   = SafeUtils.arrayGet(n, 1, "📢");
            String ntitle = SafeUtils.arrayGet(n, 2, "");
            String body   = SafeUtils.arrayGet(n, 3, "");

            VBox card = new VBox(8);
            card.setPadding(new Insets(16, 18, 16, 18));
            card.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 12; -fx-border-color: rgba(124,58,237,0.18); -fx-border-radius: 12; -fx-border-width: 1;");

            HBox header = new HBox(10); header.setAlignment(Pos.CENTER_LEFT);
            Label iconLbl  = new Label(icon); iconLbl.setFont(Font.font(16));
            Label titleLbl = new Label(ntitle); titleLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); titleLbl.setTextFill(Color.WHITE); HBox.setHgrow(titleLbl, Priority.ALWAYS);
            Label dateLbl  = new Label(date); dateLbl.setFont(Font.font("Arial", 10)); dateLbl.setTextFill(Color.web("#4a4a6a"));
            header.getChildren().addAll(iconLbl, titleLbl, dateLbl);

            if (AdminSystem.isAdmin()) {
                Button delBtn = new Button("🗑"); delBtn.setCursor(Cursor.HAND);
                delBtn.setStyle("-fx-background-color: rgba(248,113,113,0.1); -fx-border-color: rgba(248,113,113,0.3); -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: #f87171;");
                delBtn.setOnAction(e -> { NewsManager.deleteNews(ntitle); switchSection("news"); });
                header.getChildren().add(delBtn);
            }

            Label bodyLbl = new Label(body); bodyLbl.setFont(Font.font("Arial", 12)); bodyLbl.setTextFill(Color.web("#6d6d8a")); bodyLbl.setWrapText(true);
            card.getChildren().addAll(header, bodyLbl);
            content.getChildren().add(card);
        }

        return content;
    }

    private VBox createNewsCard(String icon, String title, String body, String date) {
        // Legacy method kept for compatibility
        VBox card = new VBox(8);
        card.setPadding(new Insets(16, 18, 16, 18));
        card.setStyle("-fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 12; -fx-border-color: rgba(124,58,237,0.18); -fx-border-radius: 12; -fx-border-width: 1;");
        HBox header = new HBox(10); header.setAlignment(Pos.CENTER_LEFT);
        Label iconLbl = new Label(icon); iconLbl.setFont(Font.font(16));
        Label titleLbl = new Label(title); titleLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13)); titleLbl.setTextFill(Color.WHITE); HBox.setHgrow(titleLbl, Priority.ALWAYS);
        Label dateLbl = new Label(date); dateLbl.setFont(Font.font("Arial", 10)); dateLbl.setTextFill(Color.web("#4a4a6a"));
        header.getChildren().addAll(iconLbl, titleLbl, dateLbl);
        Label bodyLbl = new Label(body); bodyLbl.setFont(Font.font("Arial", 12)); bodyLbl.setTextFill(Color.web("#6d6d8a")); bodyLbl.setWrapText(true);
        card.getChildren().addAll(header, bodyLbl);
        return card;
    }

    // ─── WINDOW CONTROLS ──────────────────────────────────────────────────────

    private HBox createWindowControls() {
        HBox controls = new HBox(8);
        controls.setAlignment(Pos.CENTER_RIGHT);
        controls.setPadding(new Insets(10, 14, 0, 14));
        StackPane.setAlignment(controls, Pos.TOP_RIGHT);

        Button minimizeBtn = createControlBtn("—", "#6d6d8a", "#a78bfa");
        Button closeBtn    = createControlBtn("✕", "#6d6d8a", "#f87171");
        minimizeBtn.setOnAction(e -> stage.setIconified(true));
        closeBtn.setOnAction(e -> stage.close());

        controls.getChildren().addAll(minimizeBtn, closeBtn);
        return controls;
    }

    private Button createControlBtn(String text, String normal, String hover) {
        Button btn = new Button(text);
        btn.setPrefSize(28, 28); btn.setCursor(Cursor.HAND);
        btn.setFont(Font.font("Arial", 11));
        btn.setStyle("-fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 6; -fx-text-fill: " + normal + "; -fx-border-color: transparent;");
        btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: rgba(255,255,255,0.12); -fx-background-radius: 6; -fx-text-fill: " + hover + "; -fx-border-color: transparent;"));
        btn.setOnMouseExited(e  -> btn.setStyle("-fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 6; -fx-text-fill: " + normal + "; -fx-border-color: transparent;"));
        return btn;
    }

    // ─── HELPERS ──────────────────────────────────────────────────────────────

    private HBox createToggle() {
        HBox box = new HBox(0); box.setAlignment(Pos.CENTER);
        Button premium = new Button("Premium");
        Button cracked  = new Button("Cracked");
        premium.setPrefWidth(155); cracked.setPrefWidth(155);
        premium.setPrefHeight(36); cracked.setPrefHeight(36);
        premium.setCursor(Cursor.HAND); cracked.setCursor(Cursor.HAND);
        premium.setStyle(getToggleInactiveStyle() + "-fx-background-radius: 8 0 0 8;");
        cracked.setStyle(getToggleActiveStyle()  + "-fx-background-radius: 0 8 8 0;");
        box.getChildren().addAll(premium, cracked);
        return box;
    }

    private void styleComboBox(ComboBox<String> combo) {
        combo.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-font-size: 12px;");
                setText(empty ? "" : item);
            }
        });
        combo.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle("-fx-background-color: #0f0a1e;"); }
                else {
                    setText(item);
                    setStyle("-fx-background-color: #0f0a1e; -fx-text-fill: #c4b5fd; -fx-font-size: 12px; -fx-padding: 7 12 7 12;");
                    setOnMouseEntered(e -> setStyle("-fx-background-color: #1e1040; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 7 12 7 12;"));
                    setOnMouseExited(e  -> setStyle("-fx-background-color: #0f0a1e; -fx-text-fill: #c4b5fd; -fx-font-size: 12px; -fx-padding: 7 12 7 12;"));
                }
            }
        });
    }

    private String getComboStyle() {
        return "-fx-background-color: rgba(255,255,255,0.05); -fx-border-color: rgba(124,58,237,0.35); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 12px; -fx-cursor: hand;";
    }

    private String getFieldStyle() {
        return "-fx-background-color: rgba(255,255,255,0.05); -fx-border-color: rgba(124,58,237,0.35); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: white; -fx-prompt-text-fill: #4a4a6a; -fx-font-size: 13px; -fx-padding: 0 12 0 12;";
    }

    private String getBtnStyle() {
        return "-fx-background-color: linear-gradient(to right, " + themeColor + ", #4f46e5); -fx-text-fill: white; -fx-background-radius: 10; -fx-cursor: hand;";
    }

    private String getBtnHoverStyle() {
        return "-fx-background-color: linear-gradient(to right, #6d28d9, #4338ca); -fx-text-fill: white; -fx-background-radius: 10; -fx-cursor: hand;";
    }

    private String getToggleActiveStyle() {
        return "-fx-background-color: " + themeColor + "; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: bold; -fx-cursor: hand;";
    }

    private String getToggleInactiveStyle() {
        return "-fx-background-color: rgba(255,255,255,0.05); -fx-text-fill: #6d6d8a; -fx-font-size: 12px; -fx-cursor: hand; -fx-border-color: rgba(124,58,237,0.3); -fx-border-width: 1;";
    }

    // ─── BACKGROUND ───────────────────────────────────────────────────────────

    private Pane createAnimatedBackground() {
        Pane pane = new Pane(); pane.setPrefSize(1100, 660);
        Rectangle base = new Rectangle(1100, 660); base.setFill(Color.web("#0a0a0f"));
        pane.getChildren().add(base);
        Rectangle grad = new Rectangle(1100, 660); pane.getChildren().add(grad);
        Timeline anim = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(grad.fillProperty(),
                new LinearGradient(0,0,1,1,true,CycleMethod.NO_CYCLE, new Stop(0,Color.web("#0d0d2b",0.95)), new Stop(0.5,Color.web("#1a0a2e",0.9)), new Stop(1,Color.web("#0a1628",0.95))))),
            new KeyFrame(Duration.seconds(5), new KeyValue(grad.fillProperty(),
                new LinearGradient(1,0,0,1,true,CycleMethod.NO_CYCLE, new Stop(0,Color.web("#0a1628",0.95)), new Stop(0.5,Color.web("#0d0d2b",0.9)), new Stop(1,Color.web("#1a0a2e",0.95)))))
        );
        anim.setCycleCount(Timeline.INDEFINITE); anim.setAutoReverse(true); anim.play();
        addGlowBlob(pane, 180, 130, 280, Color.web("#5b21b6", 0.14));
        addGlowBlob(pane, 820, 420, 240, Color.web("#1d4ed8", 0.10));
        addGlowBlob(pane, 550, 520, 200, Color.web("#7c3aed", 0.09));
        return pane;
    }

    private void addGlowBlob(Pane pane, double x, double y, double r, Color color) {
        Rectangle blob = new Rectangle(x-r, y-r, r*2, r*2);
        blob.setFill(color); blob.setArcWidth(r*2); blob.setArcHeight(r*2);
        blob.setEffect(new GaussianBlur(80)); pane.getChildren().add(blob);
        Timeline pulse = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(blob.opacityProperty(), 0.55)),
            new KeyFrame(Duration.seconds(3.5), new KeyValue(blob.opacityProperty(), 1.0))
        );
        pulse.setCycleCount(Timeline.INDEFINITE); pulse.setAutoReverse(true); pulse.play();
    }

    private Pane createParticleOverlay() {
        Pane pane = new Pane(); pane.setPrefSize(1100, 660); pane.setMouseTransparent(true);

        // Subtle grid lines
        for (int i = 0; i < 1100; i += 80) { Rectangle v = new Rectangle(i,0,1,660); v.setFill(Color.web("#ffffff",0.018)); pane.getChildren().add(v); }
        for (int i = 0; i < 660;  i += 80) { Rectangle h = new Rectangle(0,i,1100,1); h.setFill(Color.web("#ffffff",0.018)); pane.getChildren().add(h); }

        // Animated floating particles
        java.util.Random rnd = new java.util.Random(42);
        for (int i = 0; i < 38; i++) {
            double size   = 1.5 + rnd.nextDouble() * 2.5;
            double startX = rnd.nextDouble() * 1100;
            double startY = rnd.nextDouble() * 660;
            double dur    = 6 + rnd.nextDouble() * 10;
            double endX   = startX + (rnd.nextDouble() - 0.5) * 120;
            double endY   = startY - 80 - rnd.nextDouble() * 160;

            Circle particle = new Circle(size);
            particle.setCenterX(startX); particle.setCenterY(startY);
            particle.setFill(Color.web(rnd.nextBoolean() ? "#7c3aed" : "#4f46e5", 0.35 + rnd.nextDouble() * 0.3));

            pane.getChildren().add(particle);

            Timeline tl = new Timeline(
                new KeyFrame(Duration.ZERO,
                    new KeyValue(particle.centerXProperty(), startX),
                    new KeyValue(particle.centerYProperty(), startY),
                    new KeyValue(particle.opacityProperty(), 0)),
                new KeyFrame(Duration.seconds(dur * 0.15),
                    new KeyValue(particle.opacityProperty(), 0.7)),
                new KeyFrame(Duration.seconds(dur),
                    new KeyValue(particle.centerXProperty(), endX),
                    new KeyValue(particle.centerYProperty(), endY < 0 ? 680 : endY),
                    new KeyValue(particle.opacityProperty(), 0))
            );
            tl.setCycleCount(Timeline.INDEFINITE);
            tl.setDelay(Duration.seconds(rnd.nextDouble() * dur));
            tl.play();
        }

        return pane;
    }
}
