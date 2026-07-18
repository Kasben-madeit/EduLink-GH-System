package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.FormSubmitUtil;
import com.edulinkgh.utils.UIFactory;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.net.http.HttpResponse;

public class ForgotPasswordPage {

    private VBox cardContent;
    private StackPane overlay;
    private String enteredEmail = "";
    private String enteredOtp = "";

    public Parent getView() {
        overlay = new StackPane();

        VBox root = new VBox(0);
        root.setPrefSize(480, 820);
        root.setMaxWidth(Double.MAX_VALUE);
        root.setMaxHeight(Double.MAX_VALUE);
        root.setStyle("-fx-background-color:" + AppColors.BG + ";");

        VBox header = buildHeader();

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-background:transparent;" +
            "-fx-border-color:transparent;"
        );
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        cardContent = new VBox(18);
        cardContent.setPadding(new Insets(32, 24, 48, 24));
        cardContent.setMaxWidth(Double.MAX_VALUE);
        cardContent.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:28 28 0 0;"
        );
        cardContent.setTranslateY(-24);

        buildEmailStep();

        scrollPane.setContent(cardContent);
        root.getChildren().addAll(header, scrollPane);

        overlay.getChildren().add(root);
        StackPane.setAlignment(root, Pos.TOP_LEFT);
        return overlay;
    }

    private VBox buildHeader() {
        VBox header = new VBox(0);
        header.setPadding(new Insets(44, 28, 60, 28));
        header.setMaxWidth(Double.MAX_VALUE);

        Stop[] stops = {
            new Stop(0, Color.web(AppColors.NAVY)),
            new Stop(1, Color.web("#1a2d6b"))
        };

        header.setBackground(
            new Background(
                new BackgroundFill(
                    new LinearGradient(
                        0, 0, 1, 1, true,
                        CycleMethod.NO_CYCLE,
                        stops
                    ),
                    CornerRadii.EMPTY,
                    Insets.EMPTY
                )
            )
        );

        Button back = new Button("← Back to Login");
        back.setStyle(
            "-fx-background-color:rgba(255,255,255,0.15);" +
            "-fx-text-fill:white;" +
            "-fx-background-radius:10;" +
            "-fx-padding:8 14 8 14;" +
            "-fx-font-size:13px;" +
            "-fx-cursor:hand;"
        );
        back.setOnAction(event ->
            MainApp.setScene(new LoginPage().getView())
        );

        Label icon = new Label("🔐");
        icon.setFont(Font.font(42));

        Label title = new Label("Forgot Password?");
        title.setFont(
            Font.font("Georgia", FontWeight.BOLD, 26)
        );
        title.setStyle("-fx-text-fill:white;");

        Label subtitle = new Label(
            "No worries, we'll help you reset it."
        );
        subtitle.setFont(Font.font(13));
        subtitle.setStyle("-fx-text-fill:#9BAAC7;");

        VBox.setMargin(back, new Insets(0, 0, 20, 0));
        VBox.setMargin(icon, new Insets(0, 0, 10, 0));
        VBox.setMargin(title, new Insets(0, 0, 6, 0));

        header.getChildren().addAll(
            back,
            icon,
            title,
            subtitle
        );
        return header;
    }

    private void buildEmailStep() {
        cardContent.getChildren().clear();

        Label heading = heading("Enter your email");
        Label description = description(
            "A 6-digit reset code will be sent to your registered email address."
        );

        VBox emailBox = UIFactory.labeledField(
            "Email Address",
            "you@email.com",
            false
        );
        TextField emailField =
            (TextField) emailBox.getChildren().get(1);

        Button sendButton = UIFactory.primaryBtn(
            "Send Reset Code  →",
            AppColors.GREEN,
            "white"
        );
        sendButton.setMaxWidth(Double.MAX_VALUE);

        sendButton.setOnAction(event -> {
            String email = emailField.getText().trim();

            if (!email.matches(
                "^[\\w._%+\\-]+@[\\w.\\-]+\\.[a-zA-Z]{2,}$"
            )) {
                AlertUtil.showInline(
                    overlay,
                    "Enter a valid email address.",
                    AlertUtil.Type.ERROR
                );
                return;
            }

            enteredEmail = email;
            requestResetCode(sendButton);
        });

        cardContent.getChildren().addAll(
            heading,
            description,
            emailBox,
            sendButton
        );

        FormSubmitUtil.bind(
            cardContent,
            sendButton
        );
    }

    private void requestResetCode(Button button) {
        setLoading(button, "Sending...");

        Thread thread = new Thread(() -> {
            try {
                String json = JsonParser.buildJson(
                    "email",
                    enteredEmail
                );

                HttpResponse<String> response =
                    ApiClient.postPublic(
                        "/auth/forgot-password",
                        json
                    );

                Platform.runLater(() -> {
                    resetButton(button, "Send Reset Code  →");

                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(response.body()),
                            AlertUtil.Type.ERROR
                        );
                        return;
                    }

                    buildOtpStep();
                });

            } catch (Exception exception) {
                Platform.runLater(() -> {
                    resetButton(button, "Send Reset Code  →");
                    AlertUtil.showInline(
                        overlay,
                        "EduLink is temporarily unavailable. Please try again shortly.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    private void buildOtpStep() {
        cardContent.getChildren().clear();

        Label heading = heading("Enter reset code");
        Label description = description(
            "Enter the 6-digit security code sent to your registered email address."
        );

        cardContent.getChildren().addAll(
            heading,
            description
        );

        TextField otpField = new TextField();
        otpField.setPromptText("6-digit code");
        otpField.setAlignment(Pos.CENTER);
        otpField.setMaxWidth(Double.MAX_VALUE);
        otpField.setStyle(
            "-fx-background-color:white;" +
            "-fx-border-color:#E8EDF5;" +
            "-fx-border-radius:12;" +
            "-fx-background-radius:12;" +
            "-fx-border-width:2;" +
            "-fx-font-size:20px;" +
            "-fx-font-weight:bold;" +
            "-fx-padding:14;" +
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );

        otpField.textProperty().addListener((obs, oldValue, newValue) -> {
            String digits = newValue.replaceAll("[^0-9]", "");
            if (digits.length() > 6) {
                digits = digits.substring(0, 6);
            }
            if (!newValue.equals(digits)) {
                otpField.setText(digits);
            }
        });

        Button verifyButton = UIFactory.primaryBtn(
            "Continue  →",
            AppColors.GREEN,
            "white"
        );
        verifyButton.setMaxWidth(Double.MAX_VALUE);
        verifyButton.setOnAction(event -> {
            if (otpField.getText().length() != 6) {
                AlertUtil.showInline(
                    overlay,
                    "Enter the complete 6-digit reset code.",
                    AlertUtil.Type.ERROR
                );
                return;
            }

            enteredOtp = otpField.getText();
            buildPasswordStep();
        });

        Button resendButton = new Button("Create a new code");
        resendButton.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-text-fill:" + AppColors.SKY + ";" +
            "-fx-font-size:13px;" +
            "-fx-font-weight:600;" +
            "-fx-cursor:hand;"
        );
        resendButton.setOnAction(event ->
            requestResetCode(resendButton)
        );

        HBox resendRow = new HBox(resendButton);
        resendRow.setAlignment(Pos.CENTER);

        cardContent.getChildren().addAll(
            otpField,
            verifyButton,
            resendRow
        );

        FormSubmitUtil.bind(
            cardContent,
            verifyButton
        );
    }

    private void buildPasswordStep() {
        cardContent.getChildren().clear();

        Label heading = heading("Set a new password");
        Label description = description(
            "Use at least 8 characters with an uppercase letter, a number and a symbol."
        );

        VBox passwordBox = UIFactory.labeledField(
            "New Password",
            "Create a strong password",
            true
        );
        VBox confirmBox = UIFactory.labeledField(
            "Confirm Password",
            "Repeat your password",
            true
        );

        PasswordField passwordField =
            (PasswordField) passwordBox.getChildren().get(1);
        PasswordField confirmField =
            (PasswordField) confirmBox.getChildren().get(1);

        HBox strengthRow = new HBox(6);
        strengthRow.setMaxWidth(Double.MAX_VALUE);

        for (int i = 0; i < 4; i++) {
            Region bar = new Region();
            bar.setMinHeight(4);
            bar.setPrefHeight(4);
            bar.setMaxHeight(4);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setStyle(
                "-fx-background-color:#E8E8E8;" +
                "-fx-background-radius:4;"
            );
            HBox.setHgrow(bar, Priority.ALWAYS);
            strengthRow.getChildren().add(bar);
        }

        Label strengthLabel = new Label("Password strength");
        strengthLabel.setFont(Font.font(11));
        strengthLabel.setStyle("-fx-text-fill:#888;");

        passwordField.textProperty().addListener(
            (obs, oldValue, newValue) ->
                updateStrength(newValue, strengthRow, strengthLabel)
        );

        Button resetButton = UIFactory.primaryBtn(
            "Reset Password  →",
            AppColors.GOLD,
            AppColors.NAVY
        );
        resetButton.setMaxWidth(Double.MAX_VALUE);
        resetButton.setOnAction(event -> {
            String password = passwordField.getText();

            if (passwordStrength(password) < 4) {
                AlertUtil.showInline(
                    overlay,
                    "Use a stronger password with uppercase, number and symbol.",
                    AlertUtil.Type.ERROR
                );
                return;
            }

            if (!password.equals(confirmField.getText())) {
                AlertUtil.showInline(
                    overlay,
                    "The passwords do not match.",
                    AlertUtil.Type.ERROR
                );
                return;
            }

            resetPassword(resetButton, password);
        });

        cardContent.getChildren().addAll(
            heading,
            description,
            passwordBox,
            strengthRow,
            strengthLabel,
            confirmBox,
            resetButton
        );

        FormSubmitUtil.bind(
            cardContent,
            resetButton
        );
    }

    private void resetPassword(
        Button button,
        String newPassword
    ) {
        setLoading(button, "Resetting...");

        Thread thread = new Thread(() -> {
            try {
                String json = JsonParser.buildJson(
                    "email", enteredEmail,
                    "otp", enteredOtp,
                    "newPassword", newPassword
                );

                HttpResponse<String> response =
                    ApiClient.postPublic(
                        "/auth/reset-password",
                        json
                    );

                Platform.runLater(() -> {
                    resetButton(button, "Reset Password  →");

                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(response.body()),
                            AlertUtil.Type.ERROR
                        );
                        return;
                    }

                    buildSuccessStep();
                });

            } catch (Exception exception) {
                Platform.runLater(() -> {
                    resetButton(button, "Reset Password  →");
                    AlertUtil.showInline(
                        overlay,
                        "Cannot connect to the server.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    private void buildSuccessStep() {
        cardContent.getChildren().clear();

        VBox center = new VBox(16);
        center.setAlignment(Pos.CENTER);
        center.setPadding(new Insets(40, 0, 0, 0));

        Label icon = new Label("🎉");
        icon.setFont(Font.font(56));

        Label title = heading("Password reset!");

        Label message = description(
            "Your password has been changed successfully. You can now sign in with your new password."
        );
        message.setAlignment(Pos.CENTER);

        Button loginButton = UIFactory.primaryBtn(
            "Back to Login  →",
            AppColors.GREEN,
            "white"
        );
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setOnAction(event ->
            MainApp.setScene(new LoginPage().getView())
        );

        center.getChildren().addAll(
            icon,
            title,
            message,
            loginButton
        );

        ScaleTransition transition =
            new ScaleTransition(Duration.millis(500), icon);
        transition.setFromX(0.5);
        transition.setToX(1);
        transition.setFromY(0.5);
        transition.setToY(1);
        transition.setInterpolator(Interpolator.EASE_OUT);
        transition.play();

        cardContent.getChildren().add(center);
    }

    private void updateStrength(
        String password,
        HBox row,
        Label label
    ) {
        int strength = passwordStrength(password);

        String[] colors = {
            "#E8E8E8",
            "#E8533A",
            "#F5A623",
            "#3BA8D8",
            "#1A7A4A"
        };

        String[] labels = {
            "Password strength",
            "Weak",
            "Fair",
            "Good",
            "Strong"
        };

        for (int i = 0; i < row.getChildren().size(); i++) {
            Region bar = (Region) row.getChildren().get(i);
            bar.setStyle(
                "-fx-background-color:" +
                (i < strength ? colors[strength] : "#E8E8E8") +
                ";-fx-background-radius:4;"
            );
        }

        label.setText(labels[strength]);
        label.setStyle(
            "-fx-text-fill:" + colors[strength] + ";" +
            "-fx-font-size:11px;"
        );
    }

    private int passwordStrength(String password) {
        if (password == null || password.isEmpty()) {
            return 0;
        }

        int score = 0;
        if (password.length() >= 8) score++;
        if (password.matches(".*[A-Z].*")) score++;
        if (password.matches(".*[0-9].*")) score++;
        if (password.matches(".*[^a-zA-Z0-9].*")) score++;
        return score;
    }

    private Label heading(String text) {
        Label label = new Label(text);
        label.setFont(
            Font.font("Georgia", FontWeight.BOLD, 20)
        );
        label.setStyle("-fx-text-fill:" + AppColors.NAVY + ";");
        return label;
    }

    private Label description(String text) {
        Label label = new Label(text);
        label.setFont(Font.font(13));
        label.setStyle("-fx-text-fill:#888;");
        label.setWrapText(true);
        return label;
    }

    private void setLoading(Button button, String text) {
        button.setText(text);
        button.setDisable(true);
    }

    private void resetButton(Button button, String text) {
        button.setText(text);
        button.setDisable(false);
    }
}
