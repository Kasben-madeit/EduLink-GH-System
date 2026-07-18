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
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.http.HttpResponse;

/** Password change flow for an already authenticated account. */
public class ChangePasswordPage {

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
        Label title = new Label("Change Password");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 28));
        title.setStyle("-fx-text-fill:white;");
        Label subtitle = new Label("Choose how to verify the change, then create a new secure password.");
        subtitle.setStyle("-fx-text-fill:#D2DEE7;-fx-font-size:13px;");
        VBox.setMargin(back, new Insets(0, 0, 14, 0));
        header.getChildren().addAll(back, title, subtitle);

        VBox card = UIFactory.card(26, 28);
        card.setSpacing(14);
        card.setMaxWidth(700);

        Label destination = new Label(
            "Registered email: " + mask(ApiClient.getCurrentEmail())
        );
        destination.setWrapText(true);
        destination.setPadding(new Insets(13));
        destination.setMaxWidth(Double.MAX_VALUE);
        destination.setStyle(
            "-fx-background-color:" + AppColors.MINT + ";" +
            "-fx-background-radius:12;" +
            "-fx-text-fill:" + AppColors.GREEN + ";" +
            "-fx-font-weight:bold;"
        );

        ToggleGroup method =
            new ToggleGroup();

        RadioButton emailCode =
            new RadioButton(
                "Send a security code to the registered email"
            );

        RadioButton currentPassword =
            new RadioButton(
                "Verify with the current password instead"
            );

        emailCode.setToggleGroup(method);
        currentPassword.setToggleGroup(method);

        VBox currentPasswordBox = UIFactory.labeledField(
            "Current Password",
            "Enter current password",
            true
        );
        PasswordField currentField = (PasswordField) currentPasswordBox.getChildren().get(1);
        currentPasswordBox.setVisible(false);
        currentPasswordBox.setManaged(false);

        VBox newPasswordBox = UIFactory.labeledField(
            "New Password",
            "At least 8 characters, uppercase, number and symbol",
            true
        );
        PasswordField newField = (PasswordField) newPasswordBox.getChildren().get(1);
        VBox confirmBox = UIFactory.labeledField(
            "Confirm New Password",
            "Repeat the new password",
            true
        );
        PasswordField confirmField = (PasswordField) confirmBox.getChildren().get(1);

        Runnable selectEmailMethod =
            () -> applyVerificationMethod(
                method,
                emailCode,
                currentPassword,
                currentPasswordBox,
                false
            );

        Runnable selectPasswordMethod =
            () -> applyVerificationMethod(
                method,
                emailCode,
                currentPassword,
                currentPasswordBox,
                true
            );

        emailCode.setOnAction(
            event -> selectEmailMethod.run()
        );

        currentPassword.setOnAction(
            event -> selectPasswordMethod.run()
        );

        method.selectedToggleProperty()
            .addListener(
                (
                    observable,
                    oldValue,
                    newValue
                ) -> {
                    boolean useCurrent =
                        newValue == currentPassword;

                    currentPasswordBox.setVisible(
                        useCurrent
                    );
                    currentPasswordBox.setManaged(
                        useCurrent
                    );

                    styleVerificationChoice(
                        emailCode,
                        !useCurrent
                    );
                    styleVerificationChoice(
                        currentPassword,
                        useCurrent
                    );
                }
            );

        selectEmailMethod.run();

        Button change = UIFactory.primaryBtn("Continue", AppColors.GREEN, "white");
        change.setOnAction(event -> {
            String validation = validate(newField.getText(), confirmField.getText());
            if (validation != null) {
                AlertUtil.showInline(overlay, validation, AlertUtil.Type.WARNING);
                return;
            }
            if (currentPassword.isSelected()) {
                changeWithCurrentPassword(
                    overlay,
                    currentField.getText(),
                    newField.getText(),
                    change
                );
            } else {
                requestEmailCode(overlay, newField.getText(), change);
            }
        });

        card.getChildren().addAll(
            destination,
            UIFactory.boldLabel("Verification method", AppColors.NAVY, 12),
            emailCode,
            currentPassword,
            currentPasswordBox,
            newPasswordBox,
            confirmBox,
            change
        );

        StackPane content = new StackPane(card);
        content.setAlignment(Pos.TOP_CENTER);
        content.setPadding(new Insets(32, 24, 60, 24));
        VBox.setVgrow(content, Priority.ALWAYS);
        root.getChildren().addAll(header, content);
        overlay.getChildren().add(root);
        return overlay;
    }

    private void requestEmailCode(StackPane overlay, String newPassword, Button button) {
        button.setDisable(true);
        button.setText("Sending code...");
        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.post("/users/me/password-code", "{}");
                Platform.runLater(() -> {
                    button.setDisable(false);
                    button.setText("Continue");
                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(overlay, JsonParser.getError(response.body()), AlertUtil.Type.ERROR);
                        return;
                    }
                    String challengeId = JsonParser.getString(response.body(), "challengeId");
                    String maskedEmail = JsonParser.getString(response.body(), "maskedEmail");
                    OtpDialog.Result result = OtpDialog.show(
                        MainApp.primaryStage,
                        "Confirm password change",
                        "Verify your identity",
                        maskedEmail,
                        "Change Password"
                    );
                    if (result.action() == OtpDialog.Action.RESEND) {
                        requestEmailCode(overlay, newPassword, button);
                    } else if (result.action() == OtpDialog.Action.VERIFY) {
                        confirmEmailCode(overlay, challengeId, result.code(), newPassword, button);
                    }
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    button.setDisable(false);
                    button.setText("Continue");
                    AlertUtil.showInline(overlay, "The security code could not be sent.", AlertUtil.Type.ERROR);
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private void confirmEmailCode(
        StackPane overlay,
        String challengeId,
        String code,
        String newPassword,
        Button button
    ) {
        button.setDisable(true);
        button.setText("Changing password...");
        String body = JsonParser.buildJson(
            "challengeId", challengeId,
            "otp", code,
            "newPassword", newPassword
        );
        sendChange(overlay, button, "/users/me/password-code/confirm", body);
    }

    private void changeWithCurrentPassword(
        StackPane overlay,
        String currentPassword,
        String newPassword,
        Button button
    ) {
        if (currentPassword == null || currentPassword.isBlank()) {
            AlertUtil.showInline(overlay, "Enter the current password.", AlertUtil.Type.WARNING);
            return;
        }
        button.setDisable(true);
        button.setText("Changing password...");
        String body = JsonParser.buildJson(
            "currentPassword", currentPassword,
            "newPassword", newPassword
        );
        sendChange(overlay, button, "/users/me/change-password", body);
    }

    private void sendChange(
        StackPane overlay,
        Button button,
        String path,
        String body
    ) {
        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.post(path, body);
                Platform.runLater(() -> {
                    button.setDisable(false);
                    button.setText("Continue");
                    if (ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            "Password changed successfully. Other trusted computers have been signed out.",
                            AlertUtil.Type.SUCCESS
                        );
                    } else {
                        AlertUtil.showInline(overlay, JsonParser.getError(response.body()), AlertUtil.Type.ERROR);
                    }
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    button.setDisable(false);
                    button.setText("Continue");
                    AlertUtil.showInline(overlay, "The password could not be changed.", AlertUtil.Type.ERROR);
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private void applyVerificationMethod(
        ToggleGroup method,
        RadioButton emailCode,
        RadioButton currentPassword,
        VBox currentPasswordBox,
        boolean useCurrentPassword
    ) {
        method.selectToggle(
            useCurrentPassword
                ? currentPassword
                : emailCode
        );

        emailCode.setSelected(
            !useCurrentPassword
        );
        currentPassword.setSelected(
            useCurrentPassword
        );

        currentPasswordBox.setVisible(
            useCurrentPassword
        );
        currentPasswordBox.setManaged(
            useCurrentPassword
        );

        styleVerificationChoice(
            emailCode,
            !useCurrentPassword
        );
        styleVerificationChoice(
            currentPassword,
            useCurrentPassword
        );

        Platform.runLater(() -> {
            emailCode.applyCss();
            currentPassword.applyCss();
        });
    }

    private void styleVerificationChoice(
        RadioButton option,
        boolean selected
    ) {
        option.setMaxWidth(Double.MAX_VALUE);
        option.setPadding(
            new Insets(12, 14, 12, 14)
        );

        option.setStyle(
            "-fx-background-color:" +
            (
                selected
                    ? AppColors.MINT
                    : "transparent"
            ) +
            ";" +
            "-fx-border-color:" +
            (
                selected
                    ? AppColors.GREEN
                    : "#D8E1EA"
            ) +
            ";" +
            "-fx-border-radius:11;" +
            "-fx-background-radius:11;" +
            "-fx-text-fill:" +
            (
                selected
                    ? AppColors.GREEN
                    : AppColors.NAVY
            ) +
            ";" +
            "-fx-font-weight:" +
            (
                selected
                    ? "bold"
                    : "normal"
            ) +
            ";" +
            "-fx-cursor:hand;"
        );
    }

    private String validate(String password, String confirmation) {
        if (password == null || password.length() < 8 ||
            !password.matches(".*[A-Z].*") ||
            !password.matches(".*[0-9].*") ||
            !password.matches(".*[^a-zA-Z0-9].*")) {
            return "Use at least 8 characters with an uppercase letter, a number and a symbol.";
        }
        if (!password.equals(confirmation)) {
            return "The new passwords do not match.";
        }
        return null;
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
