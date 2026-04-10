package launcher;

import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.Rectangle;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class SplashScreen {

    private Stage splashStage;

    public void show(Runnable onFinished) {
        splashStage = new Stage();
        splashStage.initStyle(StageStyle.TRANSPARENT);

        StackPane root = new StackPane();
        root.setPrefSize(500, 300);

        Rectangle bg = new Rectangle(500, 300);
        bg.setFill(Color.web("#0a0a0f"));
        bg.setArcWidth(20); bg.setArcHeight(20);

        Rectangle blob = new Rectangle(-50, -50, 300, 300);
        blob.setFill(Color.web("#7c3aed", 0.18));
        blob.setArcWidth(300); blob.setArcHeight(300);
        blob.setEffect(new GaussianBlur(60));

        Rectangle blob2 = new Rectangle(250, 100, 250, 250);
        blob2.setFill(Color.web("#4f46e5", 0.12));
        blob2.setArcWidth(250); blob2.setArcHeight(250);
        blob2.setEffect(new GaussianBlur(60));

        Rectangle border = new Rectangle(500, 300);
        border.setFill(Color.TRANSPARENT);
        border.setStroke(Color.web("#7c3aed", 0.3));
        border.setStrokeWidth(1);
        border.setArcWidth(20); border.setArcHeight(20);

        VBox content = new VBox(12);
        content.setAlignment(Pos.CENTER);

        Label logo = new Label("ONYXCLIENT");
        logo.setFont(Font.font("Arial", FontWeight.BOLD, 48));
        logo.setTextFill(Color.WHITE);
        DropShadow glow = new DropShadow();
        glow.setColor(Color.web("#7c3aed", 0.9));
        glow.setRadius(25);
        logo.setEffect(glow);

        Label sub = new Label("MINECRAFT CLIENT");
        sub.setFont(Font.font("Arial", FontWeight.NORMAL, 12));
        sub.setTextFill(Color.web("#a78bfa"));

        Label version = new Label("v1.0.0");
        version.setFont(Font.font("Arial", 10));
        version.setTextFill(Color.web("#4a4a6a"));

        ProgressBar bar = new ProgressBar(0);
        bar.setPrefWidth(280); bar.setPrefHeight(4);
        bar.setStyle("-fx-accent: #7c3aed; -fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 4; -fx-border-radius: 4;");

        Label statusLbl = new Label("Ładowanie...");
        statusLbl.setFont(Font.font("Arial", 10));
        statusLbl.setTextFill(Color.web("#6d6d8a"));

        content.getChildren().addAll(logo, sub, version, bar, statusLbl);
        root.getChildren().addAll(bg, blob, blob2, border, content);

        Scene scene = new Scene(root, 500, 300);
        scene.setFill(Color.TRANSPARENT);
        splashStage.setScene(scene);
        splashStage.centerOnScreen();
        splashStage.show();

        // Fade in logo
        logo.setOpacity(0);
        FadeTransition logoFade = new FadeTransition(Duration.millis(600), logo);
        logoFade.setFromValue(0); logoFade.setToValue(1); logoFade.play();

        // Pulse glow
        Timeline pulse = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(blob.opacityProperty(), 0.6)),
            new KeyFrame(Duration.seconds(1.5), new KeyValue(blob.opacityProperty(), 1.0))
        );
        pulse.setCycleCount(Timeline.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();

        // Phase 1: animate to 30%
        Timeline phase1 = new Timeline(
            new KeyFrame(Duration.millis(0),   new KeyValue(bar.progressProperty(), 0.0)),
            new KeyFrame(Duration.millis(600), new KeyValue(bar.progressProperty(), 0.3))
        );

        phase1.setOnFinished(e -> {
            // Check admin in background (max 3s), then continue
            CompletableFuture
                .runAsync(AdminSystem::initSync)
                .orTimeout(3, TimeUnit.SECONDS)
                .exceptionally(ex -> null)
                .thenRun(() -> javafx.application.Platform.runLater(() -> finishSplash(bar, statusLbl, root, onFinished)));
        });

        phase1.play();
    }

    private void finishSplash(ProgressBar bar, Label statusLbl, StackPane root, Runnable onFinished) {
        Timeline phase2 = new Timeline(
            new KeyFrame(Duration.millis(0),   new KeyValue(bar.progressProperty(), 0.3)),
            new KeyFrame(Duration.millis(400), new KeyValue(bar.progressProperty(), 0.7)),
            new KeyFrame(Duration.millis(700), new KeyValue(bar.progressProperty(), 1.0))
        );
        phase2.getKeyFrames().add(new KeyFrame(Duration.millis(300),
            ev -> statusLbl.setText("Inicjalizacja...")));
        phase2.getKeyFrames().add(new KeyFrame(Duration.millis(600),
            ev -> statusLbl.setText("Gotowe!")));

        phase2.setOnFinished(ev -> {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(400), root);
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(evv -> {
                splashStage.close();
                onFinished.run();
            });
            fadeOut.play();
        });

        phase2.play();
    }
}
