package com.edulinkgh.views;

import com.edulinkgh.utils.OtpDialog;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.DeviceIdentity;
import com.edulinkgh.utils.FormSubmitUtil;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.PageTransitions;
import com.edulinkgh.utils.RegistrationDraft;
import com.edulinkgh.utils.UIFactory;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.http.HttpResponse;
import java.util.Optional;

/** Responsive desktop login page for every EduLink GH account type. */
public class LoginPage {

    private String selectedRole = "student";

    public Parent getView() {
        StackPane overlay = new StackPane();
        overlay.setMinSize(900, 650);
        overlay.setStyle(
            "-fx-background-color:" + AppColors.BG + ";"
        );

        HBox panel = new HBox(0);
        panel.setMinWidth(760);
        panel.setPrefWidth(1020);
        panel.setMaxWidth(1080);
        panel.setMinHeight(590);
        panel.setPrefHeight(650);
        panel.setMaxHeight(700);
        panel.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:24;" +
            "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.17),28,0,0,9);"
        );

        VBox brandPanel = buildBrandPanel();
        VBox formPanel = new VBox(16);
        formPanel.setAlignment(Pos.CENTER_LEFT);
        formPanel.setPadding(new Insets(42, 46, 42, 46));
        formPanel.setPrefWidth(570);
        formPanel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(formPanel, Priority.ALWAYS);

        Label eyebrow = new Label("WELCOME BACK");
        eyebrow.setFont(
            Font.font("System", FontWeight.BOLD, 10)
        );
        eyebrow.setStyle(
            "-fx-text-fill:" + AppColors.GREEN + ";"
        );

        Label title = new Label("Sign in to EduLink GH");
        title.setFont(
            Font.font("Georgia", FontWeight.BOLD, 27)
        );
        title.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );

        Label subtitle = new Label(
            "Access your learning, tutoring or administration workspace."
        );
        subtitle.setFont(Font.font(12));
        subtitle.setStyle("-fx-text-fill:#718096;");
        subtitle.setWrapText(true);

        Label roleLabel = sectionLabel("ACCOUNT TYPE");

        HBox roleRow = new HBox(9);
        roleRow.setMaxWidth(Double.MAX_VALUE);
        ToggleGroup roleGroup = new ToggleGroup();

        for (String[] role : new String[][]{
            {"student", "Student", "S"},
            {"teacher", "Tutor", "T"},
            {"admin", "Admin", "A"}
        }) {
            ToggleButton toggle = buildRoleToggle(
                role[0],
                role[1],
                role[2],
                roleGroup
            );
            toggle.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(toggle, Priority.ALWAYS);
            roleRow.getChildren().add(toggle);
        }

        ((ToggleButton) roleGroup.getToggles().get(0))
            .setSelected(true);

        roleGroup.selectedToggleProperty().addListener(
            (observable, oldToggle, selectedToggle) -> {
                if (selectedToggle instanceof ToggleButton toggle) {
                    selectedRole = String.valueOf(toggle.getUserData());
                }
            }
        );

        VBox emailBox = UIFactory.labeledField(
            "Email Address",
            "you@email.com",
            false
        );
        emailBox.setMaxWidth(Double.MAX_VALUE);
        TextField emailField =
            (TextField) emailBox.getChildren().get(1);
        emailField.setMaxWidth(Double.MAX_VALUE);

        VBox passwordBox = UIFactory.labeledField(
            "Password",
            "Enter your password",
            true
        );
        passwordBox.setMaxWidth(Double.MAX_VALUE);
        PasswordField passwordField =
            (PasswordField) passwordBox.getChildren().get(1);
        passwordField.setMaxWidth(Double.MAX_VALUE);

        HBox forgotRow = new HBox();
        forgotRow.setAlignment(Pos.CENTER_RIGHT);
        Button forgot = new Button("Forgot password?");
        forgot.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-text-fill:" + AppColors.GREEN + ";" +
            "-fx-font-size:12px;" +
            "-fx-font-weight:bold;" +
            "-fx-padding:0;" +
            "-fx-cursor:hand;"
        );
        forgot.setOnAction(event ->
            MainApp.setScene(
                new ForgotPasswordPage().getView()
            )
        );
        forgotRow.getChildren().add(forgot);

        Button signInButton = UIFactory.primaryBtn(
            "Sign In",
            AppColors.GREEN,
            "white"
        );
        signInButton.setMaxWidth(Double.MAX_VALUE);

        signInButton.setOnAction(event ->
            signIn(
                overlay,
                emailField,
                passwordField,
                signInButton
            )
        );

        FormSubmitUtil.bind(
            formPanel,
            signInButton
        );

        HBox registerRow = new HBox(4);
        registerRow.setAlignment(Pos.CENTER);

        Label noAccount = new Label(
            "New to EduLink GH?"
        );
        noAccount.setFont(Font.font(12));
        noAccount.setStyle("-fx-text-fill:#718096;");

        Button register = new Button(
            RegistrationDraft.get().hasAnyDetails()
                ? "Continue account setup"
                : "Create an account"
        );
        register.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-text-fill:" + AppColors.GREEN + ";" +
            "-fx-font-size:12px;" +
            "-fx-font-weight:bold;" +
            "-fx-padding:0;" +
            "-fx-cursor:hand;"
        );
        register.setOnAction(event ->
            MainApp.setScene(new RegisterPage().getView())
        );
        registerRow.getChildren().addAll(
            noAccount,
            register
        );

        formPanel.getChildren().addAll(
            eyebrow,
            title,
            subtitle,
            roleLabel,
            roleRow,
            emailBox,
            passwordBox,
            forgotRow,
            signInButton,
            registerRow
        );

        VBox.setMargin(subtitle, new Insets(0, 0, 8, 0));
        VBox.setMargin(roleLabel, new Insets(5, 0, -7, 0));

        panel.getChildren().addAll(
            brandPanel,
            formPanel
        );
        overlay.getChildren().add(panel);

        PageTransitions.playEntrance(
            panel,
            55
        );

        return overlay;
    }

    private VBox buildBrandPanel() {
        VBox panel = new VBox(18);
        panel.setAlignment(Pos.CENTER_LEFT);
        panel.setPadding(new Insets(46, 38, 46, 38));
        panel.setPrefWidth(430);
        panel.setMinWidth(350);

        Stop[] stops = {
            new Stop(0, Color.web(AppColors.NAVY)),
            new Stop(1, Color.web(AppColors.GREEN))
        };

        panel.setBackground(
            new Background(
                new BackgroundFill(
                    new LinearGradient(
                        0,
                        0,
                        1,
                        1,
                        true,
                        CycleMethod.NO_CYCLE,
                        stops
                    ),
                    new CornerRadii(24, 0, 0, 24, false),
                    Insets.EMPTY
                )
            )
        );

        HBox brand = new HBox(11);
        brand.setAlignment(Pos.CENTER_LEFT);

        StackPane logo = new StackPane();
        logo.setMinSize(50, 50);
        logo.setPrefSize(50, 50);
        logo.setMaxSize(50, 50);
        logo.setStyle(
            "-fx-background-color:" + AppColors.GOLD + ";" +
            "-fx-background-radius:15;"
        );
        Label logoText = new Label("EL");
        logoText.setFont(
            Font.font("System", FontWeight.EXTRA_BOLD, 16)
        );
        logoText.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );
        logo.getChildren().add(logoText);

        VBox brandCopy = new VBox(1);
        Label appName = new Label("EduLink GH");
        appName.setFont(
            Font.font("System", FontWeight.BOLD, 17)
        );
        appName.setStyle("-fx-text-fill:white;");
        Label tagline = new Label("Ghana's Learning Platform");
        tagline.setFont(Font.font(10));
        tagline.setStyle("-fx-text-fill:#C8D7E2;");
        brandCopy.getChildren().addAll(appName, tagline);
        brand.getChildren().addAll(logo, brandCopy);

        Label heading = new Label(
            "Learning support, organised around you."
        );
        heading.setFont(
            Font.font("Georgia", FontWeight.BOLD, 29)
        );
        heading.setStyle("-fx-text-fill:white;");
        heading.setWrapText(true);

        Label description = new Label(
            "Find verified tutors, schedule sessions, complete payments " +
            "and monitor progress from one secure system."
        );
        description.setFont(Font.font(13));
        description.setStyle("-fx-text-fill:#D2DEE7;");
        description.setWrapText(true);

        VBox features = new VBox(10);
        features.getChildren().addAll(
            benefit("01", "Qualified tutor discovery"),
            benefit("02", "Smart recommendations"),
            benefit("03", "Session and payment management"),
            benefit("04", "Student and tutor dashboards")
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label security = new Label(
            "Accounts are protected using JWT authentication."
        );
        security.setFont(Font.font(10));
        security.setStyle("-fx-text-fill:#B8CBD7;");
        security.setWrapText(true);

        panel.getChildren().addAll(
            brand,
            heading,
            description,
            features,
            spacer,
            security
        );
        VBox.setMargin(brand, new Insets(0, 0, 22, 0));
        return panel;
    }

    private HBox benefit(String number, String text) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        StackPane numberBox = new StackPane();
        numberBox.setMinSize(28, 28);
        numberBox.setPrefSize(28, 28);
        numberBox.setMaxSize(28, 28);
        numberBox.setStyle(
            "-fx-background-color:rgba(255,255,255,0.12);" +
            "-fx-background-radius:9;"
        );

        Label numberLabel = new Label(number);
        numberLabel.setFont(
            Font.font("System", FontWeight.BOLD, 9)
        );
        numberLabel.setStyle(
            "-fx-text-fill:" + AppColors.GOLD + ";"
        );
        numberBox.getChildren().add(numberLabel);

        Label label = new Label(text);
        label.setFont(
            Font.font("System", FontWeight.SEMI_BOLD, 11)
        );
        label.setStyle("-fx-text-fill:#E9F1F5;");
        label.setWrapText(true);

        row.getChildren().addAll(numberBox, label);
        return row;
    }

    private Label sectionLabel(String text) {
        Label label = new Label(text);
        label.setFont(
            Font.font("System", FontWeight.BOLD, 10)
        );
        label.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );
        return label;
    }

    private ToggleButton buildRoleToggle(
        String id,
        String label,
        String letter,
        ToggleGroup group
    ) {
        ToggleButton toggle = new ToggleButton();
        toggle.setUserData(id);
        toggle.setToggleGroup(group);
        toggle.setPadding(new Insets(10, 7, 10, 7));

        VBox content = new VBox(4);
        content.setAlignment(Pos.CENTER);

        StackPane icon = new StackPane();
        icon.setMinSize(27, 27);
        icon.setPrefSize(27, 27);
        icon.setMaxSize(27, 27);
        icon.setStyle(
            "-fx-background-color:#EEF2F6;" +
            "-fx-background-radius:9;"
        );

        Label letterLabel = new Label(letter);
        letterLabel.setFont(
            Font.font("System", FontWeight.BOLD, 10)
        );
        letterLabel.setStyle("-fx-text-fill:#718096;");
        icon.getChildren().add(letterLabel);

        Label nameLabel = new Label(label);
        nameLabel.setFont(
            Font.font("System", FontWeight.BOLD, 11)
        );

        content.getChildren().addAll(icon, nameLabel);
        toggle.setGraphic(content);

        String unselected =
            "-fx-background-color:#FAFCFD;" +
            "-fx-border-color:#E5ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:12;" +
            "-fx-background-radius:12;" +
            "-fx-cursor:hand;";

        String selected =
            "-fx-background-color:" + AppColors.MINT + ";" +
            "-fx-border-color:" + AppColors.GREEN + ";" +
            "-fx-border-width:1.5;" +
            "-fx-border-radius:12;" +
            "-fx-background-radius:12;" +
            "-fx-cursor:hand;";

        toggle.setStyle(unselected);
        nameLabel.setStyle("-fx-text-fill:#718096;");

        toggle.addEventFilter(
            MouseEvent.MOUSE_PRESSED,
            event -> {
                if (!toggle.isSelected()) {
                    toggle.setSelected(true);
                }
                selectedRole = id;
                event.consume();
            }
        );

        toggle.setOnAction(event -> {
            toggle.setSelected(true);
            selectedRole = id;
        });

        toggle.selectedProperty().addListener(
            (observable, oldValue, isSelected) -> {
                toggle.setStyle(
                    isSelected ? selected : unselected
                );
                nameLabel.setStyle(
                    "-fx-text-fill:" +
                    (isSelected
                        ? AppColors.GREEN
                        : "#718096") +
                    ";"
                );
                icon.setStyle(
                    "-fx-background-color:" +
                    (isSelected
                        ? "#D2ECDD"
                        : "#EEF2F6") +
                    ";" +
                    "-fx-background-radius:9;"
                );
                letterLabel.setStyle(
                    "-fx-text-fill:" +
                    (isSelected
                        ? AppColors.GREEN
                        : "#718096") +
                    ";"
                );
            }
        );

        return toggle;
    }

    private void signIn(
        StackPane overlay,
        TextField emailField,
        PasswordField passwordField,
        Button signInButton
    ) {
        String email =
            emailField.getText().trim();

        String password =
            passwordField.getText();

        if (email.isBlank()) {
            AlertUtil.showInline(
                overlay,
                "Enter your email address.",
                AlertUtil.Type.WARNING
            );
            emailField.requestFocus();
            return;
        }

        if (password.isBlank()) {
            AlertUtil.showInline(
                overlay,
                "Enter your password.",
                AlertUtil.Type.WARNING
            );
            passwordField.requestFocus();
            return;
        }

        signInButton.setText("Signing in...");
        signInButton.setDisable(true);

        Thread requestThread = new Thread(() -> {
            try {
                String body = JsonParser.buildJson(
                    "email",
                    email,
                    "password",
                    password,
                    "deviceId",
                    DeviceIdentity.getDeviceId(),
                    "deviceName",
                    DeviceIdentity.getDeviceName()
                );

                HttpResponse<String> response =
                    ApiClient.postPublic(
                        "/auth/login",
                        body
                    );

                Platform.runLater(() -> {
                    signInButton.setText("Sign In");
                    signInButton.setDisable(false);

                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(
                                response.body()
                            ),
                            AlertUtil.Type.ERROR
                        );
                        return;
                    }

                    String responseBody =
                        response.body();

                    if (
                        JsonParser.getBoolean(
                            responseBody,
                            "requiresOtp"
                        )
                    ) {
                        String challengeId =
                            JsonParser.getString(
                                responseBody,
                                "challengeId"
                            );

                        String maskedEmail =
                            JsonParser.getString(
                                responseBody,
                                "maskedEmail"
                            );

                        String verificationType =
                            JsonParser.getString(
                                responseBody,
                                "verificationType"
                            );

                        if (
                            "REGISTRATION".equalsIgnoreCase(
                                verificationType
                            )
                        ) {
                            showPendingRegistrationVerification(
                                overlay,
                                challengeId,
                                email,
                                maskedEmail,
                                signInButton
                            );
                        } else {
                            showDeviceVerification(
                                overlay,
                                challengeId,
                                email,
                                maskedEmail,
                                signInButton
                            );
                        }

                        return;
                    }

                    completeSignIn(
                        overlay,
                        responseBody,
                        email
                    );
                });

            } catch (Exception exception) {
                Platform.runLater(() -> {
                    signInButton.setText("Sign In");
                    signInButton.setDisable(false);

                    AlertUtil.showInline(
                        overlay,
                        "EduLink is temporarily unavailable. Please try again shortly.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        requestThread.setDaemon(true);
        requestThread.start();
    }

    private void showPendingRegistrationVerification(
        StackPane overlay,
        String challengeId,
        String email,
        String maskedEmail,
        Button signInButton
    ) {
        String destination =
            maskedEmail == null ||
            maskedEmail.isBlank()
                ? "the email address used for registration"
                : maskedEmail;

        OtpDialog.Result result = OtpDialog.show(
            overlay.getScene() == null
                ? null
                : overlay.getScene().getWindow(),
            "Verify your email",
            "Complete your saved account application",
            destination,
            "Complete Registration"
        );

        if (
            result.action() ==
            OtpDialog.Action.RESEND
        ) {
            resendPendingRegistrationCode(
                overlay,
                challengeId,
                email,
                maskedEmail,
                signInButton
            );
        } else if (
            result.action() ==
            OtpDialog.Action.VERIFY
        ) {
            verifyPendingRegistration(
                overlay,
                challengeId,
                result.code(),
                email,
                maskedEmail,
                signInButton
            );
        } else {
            AlertUtil.showInline(
                overlay,
                "Your account application is saved. Sign in again whenever you are ready to verify the email.",
                AlertUtil.Type.INFO
            );
        }
    }

    private void resendPendingRegistrationCode(
        StackPane overlay,
        String challengeId,
        String email,
        String maskedEmail,
        Button signInButton
    ) {
        signInButton.setText(
            "Sending new code..."
        );
        signInButton.setDisable(true);

        Thread thread = new Thread(() -> {
            try {
                String body =
                    JsonParser.buildJson(
                        "challengeId",
                        challengeId
                    );

                HttpResponse<String> response =
                    ApiClient.postPublic(
                        "/auth/resend-registration-code",
                        body
                    );

                Platform.runLater(() -> {
                    signInButton.setText("Sign In");
                    signInButton.setDisable(false);

                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(
                                response.body()
                            ),
                            AlertUtil.Type.ERROR
                        );
                        return;
                    }

                    AlertUtil.showInline(
                        overlay,
                        JsonParser.getString(
                            response.body(),
                            "message"
                        ),
                        AlertUtil.Type.SUCCESS
                    );

                    showPendingRegistrationVerification(
                        overlay,
                        challengeId,
                        email,
                        maskedEmail,
                        signInButton
                    );
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    signInButton.setText("Sign In");
                    signInButton.setDisable(false);

                    AlertUtil.showInline(
                        overlay,
                        "The new verification code could not be sent. Try signing in again.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        thread.setName(
            "edulink-pending-registration-resend"
        );
        thread.setDaemon(true);
        thread.start();
    }

    private void verifyPendingRegistration(
        StackPane overlay,
        String challengeId,
        String code,
        String email,
        String maskedEmail,
        Button signInButton
    ) {
        signInButton.setText(
            "Completing account..."
        );
        signInButton.setDisable(true);

        Thread thread = new Thread(() -> {
            try {
                String body = JsonParser.buildJson(
                    "challengeId",
                    challengeId,
                    "otp",
                    code
                );

                HttpResponse<String> response =
                    ApiClient.postPublic(
                        "/auth/verify-registration",
                        body
                    );

                Platform.runLater(() -> {
                    signInButton.setText("Sign In");
                    signInButton.setDisable(false);

                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(
                                response.body()
                            ),
                            AlertUtil.Type.ERROR
                        );

                        showPendingRegistrationVerification(
                            overlay,
                            challengeId,
                            email,
                            maskedEmail,
                            signInButton
                        );
                        return;
                    }

                    RegistrationDraft.get().clear();

                    completeSignIn(
                        overlay,
                        response.body(),
                        email
                    );
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    signInButton.setText("Sign In");
                    signInButton.setDisable(false);

                    AlertUtil.showInline(
                        overlay,
                        "EduLink is temporarily unavailable. Please try again shortly.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        thread.setName(
            "edulink-pending-registration-verify"
        );
        thread.setDaemon(true);
        thread.start();
    }

    private void showDeviceVerification(
        StackPane overlay,
        String challengeId,
        String email,
        String maskedEmail,
        Button signInButton
    ) {
        String destination =
            maskedEmail == null || maskedEmail.isBlank()
                ? "your registered email address"
                : maskedEmail;

        OtpDialog.Result result = OtpDialog.show(
            overlay.getScene() == null
                ? null
                : overlay.getScene().getWindow(),
            "Security verification",
            "Confirm this sign-in",
            destination,
            "Verify Sign-In"
        );

        if (result.action() == OtpDialog.Action.RESEND) {
            resendDeviceCode(
                overlay,
                challengeId,
                email,
                maskedEmail,
                signInButton
            );
        } else if (result.action() == OtpDialog.Action.VERIFY) {
            verifyDevice(
                overlay,
                challengeId,
                result.code(),
                email,
                maskedEmail,
                signInButton
            );
        }
    }

    private void resendDeviceCode(
        StackPane overlay,
        String challengeId,
        String email,
        String maskedEmail,
        Button signInButton
    ) {
        signInButton.setText(
            "Sending new code..."
        );
        signInButton.setDisable(true);

        Thread thread = new Thread(() -> {
            try {
                String body =
                    JsonParser.buildJson(
                        "challengeId",
                        challengeId
                    );

                HttpResponse<String> response =
                    ApiClient.postPublic(
                        "/auth/resend-device-code",
                        body
                    );

                Platform.runLater(() -> {
                    signInButton.setText("Sign In");
                    signInButton.setDisable(false);

                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(
                                response.body()
                            ),
                            AlertUtil.Type.ERROR
                        );
                        return;
                    }

                    AlertUtil.showInline(
                        overlay,
                        JsonParser.getString(
                            response.body(),
                            "message"
                        ),
                        AlertUtil.Type.SUCCESS
                    );

                    showDeviceVerification(
                        overlay,
                        challengeId,
                        email,
                        maskedEmail,
                        signInButton
                    );
                });

            } catch (Exception exception) {
                Platform.runLater(() -> {
                    signInButton.setText("Sign In");
                    signInButton.setDisable(false);

                    AlertUtil.showInline(
                        overlay,
                        "The new code could not be sent. Check your internet connection and try again.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    private void verifyDevice(
        StackPane overlay,
        String challengeId,
        String code,
        String email,
        String maskedEmail,
        Button signInButton
    ) {
        signInButton.setText("Verifying...");
        signInButton.setDisable(true);

        Thread thread = new Thread(() -> {
            try {
                String body = JsonParser.buildJson(
                    "challengeId",
                    challengeId,
                    "otp",
                    code
                );

                HttpResponse<String> response =
                    ApiClient.postPublic(
                        "/auth/verify-device",
                        body
                    );

                Platform.runLater(() -> {
                    signInButton.setText("Sign In");
                    signInButton.setDisable(false);

                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(
                                response.body()
                            ),
                            AlertUtil.Type.ERROR
                        );

                        showDeviceVerification(
                            overlay,
                            challengeId,
                            email,
                            maskedEmail,
                            signInButton
                        );
                        return;
                    }

                    completeSignIn(
                        overlay,
                        response.body(),
                        email
                    );
                });

            } catch (Exception exception) {
                Platform.runLater(() -> {
                    signInButton.setText("Sign In");
                    signInButton.setDisable(false);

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

    private void completeSignIn(
        StackPane overlay,
        String responseBody,
        String email
    ) {
        String token =
            JsonParser.getString(
                responseBody,
                "token"
            );

        String role =
            JsonParser.getString(
                responseBody,
                "role"
            );

        long userId =
            JsonParser.getLong(
                responseBody,
                "userId"
            );

        String name =
            JsonParser.getString(
                responseBody,
                "fullName"
            );

        ApiClient.setToken(token);

        ApiClient.setCurrentUser(
            role,
            userId,
            name,
            email
        );

        String dashboardRole;

        if (
            "TEACHER".equalsIgnoreCase(role)
        ) {
            dashboardRole = "teacher";
        } else if (
            "ADMIN".equalsIgnoreCase(role)
        ) {
            dashboardRole = "admin";
        } else {
            dashboardRole = "student";
        }

        if (
            !selectedRole.equals(
                dashboardRole
            )
        ) {
            AlertUtil.showInline(
                overlay,
                "This account is registered as " +
                    dashboardRole +
                    ". Opening the correct workspace.",
                AlertUtil.Type.INFO
            );
        }

        MainApp.replaceScene(
            new AppShell(
                dashboardRole
            ).getView()
        );
    }

}
