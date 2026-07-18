package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.OtpDialog;
import com.edulinkgh.utils.UIFactory;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.http.HttpResponse;

/** Email-based two-factor authentication controls. */
public class TwoFactorPage {

    private boolean enabled;

    public Parent getView(Runnable onBack) {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color:" + AppColors.BG + ";");

        VBox root = new VBox();
        VBox header = new VBox(5);
        header.setPadding(new Insets(34, 34, 44, 34));
        header.setStyle("-fx-background-color:linear-gradient(to right," + AppColors.NAVY + "," + AppColors.NAVY2 + ");");
        Button back = new Button("← Back");
        back.setStyle("-fx-background-color:rgba(255,255,255,0.14);-fx-text-fill:white;-fx-background-radius:10;-fx-padding:8 14;");
        back.setOnAction(event -> { if (onBack != null) onBack.run(); });
        Label title = new Label("Two-Factor Authentication");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 28));
        title.setStyle("-fx-text-fill:white;");
        Label subtitle = new Label("Require an email security code whenever your account signs in.");
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-text-fill:#D2DEE7;-fx-font-size:13px;");
        VBox.setMargin(back, new Insets(0, 0, 14, 0));
        header.getChildren().addAll(back, title, subtitle);

        VBox card = UIFactory.card(28, 30);
        card.setSpacing(14);
        card.setMaxWidth(650);
        Label shield = new Label("✓");
        shield.setAlignment(Pos.CENTER);
        shield.setMinSize(58, 58);
        shield.setPrefSize(58, 58);
        shield.setFont(Font.font("System", FontWeight.BOLD, 26));
        shield.setStyle("-fx-background-color:" + AppColors.MINT + ";-fx-background-radius:30;-fx-text-fill:" + AppColors.GREEN + ";");
        Label status = UIFactory.heading("Loading security status...", 19);
        Label explanation = new Label(
            "When enabled, a six-digit code is sent to your registered email after the password is accepted."
        );
        explanation.setWrapText(true);
        explanation.setStyle("-fx-text-fill:#64748B;-fx-font-size:13px;");
        Label email = new Label("Registered email: " + mask(ApiClient.getCurrentEmail()));
        email.setStyle("-fx-text-fill:" + AppColors.NAVY + ";-fx-font-weight:bold;-fx-font-size:12px;");
        Button action = UIFactory.primaryBtn("Loading...", AppColors.GREEN, "white");
        action.setDisable(true);
        action.setOnAction(event -> requestChange(overlay, status, action));
        card.getChildren().addAll(shield, status, explanation, email, action);

        StackPane content = new StackPane(card);
        content.setAlignment(Pos.TOP_CENTER);
        content.setPadding(new Insets(34, 24, 60, 24));
        VBox.setVgrow(content, Priority.ALWAYS);
        root.getChildren().addAll(header, content);
        overlay.getChildren().add(root);

        loadStatus(overlay, status, action);
        return overlay;
    }

    private void loadStatus(StackPane overlay, Label status, Button action) {
        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.get("/users/me");
                Platform.runLater(() -> {
                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(overlay, JsonParser.getError(response.body()), AlertUtil.Type.ERROR);
                        return;
                    }
                    enabled = JsonParser.getBoolean(response.body(), "twoFactorEnabled");
                    updateStatus(status, action);
                });
            } catch (Exception exception) {
                Platform.runLater(() -> AlertUtil.showInline(
                    overlay,
                    "Security settings could not be loaded.",
                    AlertUtil.Type.ERROR
                ));
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private void requestChange(StackPane overlay, Label status, Button action) {
        boolean target = !enabled;
        action.setDisable(true);
        action.setText("Sending code...");
        String body = JsonParser.buildJson("enabled", String.valueOf(target));

        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.post("/users/me/two-factor/request", body);
                Platform.runLater(() -> {
                    action.setDisable(false);
                    updateStatus(status, action);
                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(overlay, JsonParser.getError(response.body()), AlertUtil.Type.ERROR);
                        return;
                    }
                    String challengeId = JsonParser.getString(response.body(), "challengeId");
                    String maskedEmail = JsonParser.getString(response.body(), "maskedEmail");
                    OtpDialog.Result result = OtpDialog.show(
                        MainApp.primaryStage,
                        target ? "Enable two-factor authentication" : "Disable two-factor authentication",
                        "Confirm this security change",
                        maskedEmail,
                        "Confirm Change"
                    );
                    if (result.action() == OtpDialog.Action.RESEND) {
                        requestChange(overlay, status, action);
                    } else if (result.action() == OtpDialog.Action.VERIFY) {
                        confirmChange(overlay, status, action, challengeId, result.code());
                    }
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    action.setDisable(false);
                    updateStatus(status, action);
                    AlertUtil.showInline(overlay, "The security code could not be sent.", AlertUtil.Type.ERROR);
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private void confirmChange(
        StackPane overlay,
        Label status,
        Button action,
        String challengeId,
        String code
    ) {
        action.setDisable(true);
        action.setText("Confirming...");
        String body = JsonParser.buildJson("challengeId", challengeId, "otp", code);
        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.post("/users/me/two-factor/confirm", body);
                Platform.runLater(() -> {
                    action.setDisable(false);
                    if (ApiClient.isSuccess(response)) {
                        enabled = JsonParser.getBoolean(response.body(), "twoFactorEnabled");
                        updateStatus(status, action);
                        AlertUtil.showInline(
                            overlay,
                            enabled ? "Two-factor authentication is now enabled." : "Two-factor authentication is now disabled.",
                            AlertUtil.Type.SUCCESS
                        );
                    } else {
                        updateStatus(status, action);
                        AlertUtil.showInline(overlay, JsonParser.getError(response.body()), AlertUtil.Type.ERROR);
                    }
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    action.setDisable(false);
                    updateStatus(status, action);
                    AlertUtil.showInline(overlay, "The security change could not be confirmed.", AlertUtil.Type.ERROR);
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private void updateStatus(Label status, Button action) {
        status.setText(enabled ? "Two-factor authentication is ON" : "Two-factor authentication is OFF");
        action.setText(enabled ? "Disable Two-Factor Authentication" : "Enable Two-Factor Authentication");
        action.setStyle(
            action.getStyle() + "-fx-background-color:" +
            (enabled ? AppColors.CORAL : AppColors.GREEN) + ";"
        );
        action.setDisable(false);
    }

    private static String mask(String email) {
        if (email == null || !email.contains("@")) {
            return "registered email";
        }
        int at = email.indexOf('@');
        String local = email.substring(0, at);
        String domain = email.substring(at);
        if (local.length() <= 2) {
            return local.charAt(0) + "*" + domain;
        }
        return local.substring(0, 2) + "*".repeat(Math.min(6, local.length() - 2)) + domain;
    }
}
