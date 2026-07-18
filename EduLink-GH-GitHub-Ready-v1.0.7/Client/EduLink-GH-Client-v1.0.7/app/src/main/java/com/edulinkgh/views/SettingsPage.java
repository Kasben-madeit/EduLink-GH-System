package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.ClientUpdateService;
import com.edulinkgh.utils.ReleaseInfo;
import com.edulinkgh.utils.ThemeManager;
import com.edulinkgh.utils.UIFactory;
import com.edulinkgh.utils.UserPreferences;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.function.Consumer;

public class SettingsPage {

    private ToggleButton pushToggle;
    private ToggleButton emailToggle;
    private ToggleButton reminderToggle;
    private boolean loadingPreferences;

    public Parent getView(String role, Runnable onBack) {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color:" + AppColors.BG + ";");

        VBox root = new VBox();
        root.setMinWidth(760);
        root.setStyle("-fx-background-color:" + AppColors.BG + ";");

        VBox header = buildHeader(onBack);
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        StackPane contentShell = new StackPane();
        contentShell.setAlignment(Pos.TOP_CENTER);
        contentShell.setPadding(new Insets(0, 24, 60, 24));

        VBox content = new VBox(16);
        content.setMaxWidth(920);
        content.setTranslateY(-22);
        content.getChildren().addAll(
            buildAccountCard(role),
            buildNotificationsCard(overlay),
            buildAppearanceCard(overlay),
            buildUpdatesCard(overlay),
            buildSecurityCard(),
            buildSupportCard(role),
            buildDangerCard(),
            buildVersionLabel()
        );

        contentShell.getChildren().add(content);
        scrollPane.setContent(contentShell);
        root.getChildren().addAll(header, scrollPane);
        overlay.getChildren().add(root);

        refreshPreferences();
        return overlay;
    }

    private VBox buildHeader(Runnable onBack) {
        VBox header = new VBox(4);
        header.setPadding(new Insets(38, 34, 54, 34));
        Stop[] stops = {
            new Stop(0, Color.web(AppColors.NAVY)),
            new Stop(1, Color.web(AppColors.NAVY2))
        };
        header.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE, stops),
            CornerRadii.EMPTY,
            Insets.EMPTY
        )));
        Button back = new Button("← Back");
        back.setStyle("-fx-background-color:rgba(255,255,255,0.14);-fx-text-fill:white;-fx-background-radius:10;-fx-padding:8 14;-fx-font-size:13px;");
        back.setOnAction(event -> { if (onBack != null) onBack.run(); });
        Label title = new Label("Settings");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 28));
        title.setStyle("-fx-text-fill:white;");
        Label subtitle = new Label("Account, security, notifications and appearance");
        subtitle.setStyle("-fx-text-fill:#B8C7D8;-fx-font-size:13px;");
        VBox.setMargin(back, new Insets(0, 0, 18, 0));
        header.getChildren().addAll(back, title, subtitle);
        return header;
    }

    private VBox buildAccountCard(String role) {
        VBox card = buildCard("Account", "Profile and payment information");
        card.getChildren().addAll(
            buildNavRow("Edit Profile", "Update your profile and choose a profile picture", AppColors.GREEN, () -> {
                if ("teacher".equalsIgnoreCase(role)) {
                    MainApp.setScene(
                        new TeacherProfilePage()
                            .getView(MainApp.backAction())
                    );
                } else if ("admin".equalsIgnoreCase(role)) {
                    MainApp.setScene(
                        new AdminProfilePage()
                            .getView(MainApp.backAction())
                    );
                } else {
                    MainApp.setScene(
                        new StudentProfilePage()
                            .getView(MainApp.backAction())
                    );
                }
            }),
            buildNavRow("Payment History", "View session payments, receipts and withdrawals", AppColors.GOLD, () ->
                MainApp.setScene(new PaymentHistoryPage().getView(role, MainApp.backAction()))
            )
        );
        return card;
    }

    private VBox buildNotificationsCard(StackPane overlay) {
        VBox card = buildCard("Notifications", "Choose the updates you want to receive");
        HBox pushRow = buildToggleRow(
            "Push Notifications",
            "Booking, payment and account updates inside the app",
            UserPreferences.pushNotificationsEnabled(),
            enabled -> {
                UserPreferences.setPushNotifications(enabled);
                savePreferences(overlay);
            }
        );
        HBox emailRow = buildToggleRow(
            "Email Alerts",
            "Receive important account and session updates by email",
            UserPreferences.emailAlertsEnabled(),
            enabled -> {
                UserPreferences.setEmailAlerts(enabled);
                savePreferences(overlay);
            }
        );
        HBox reminderRow = buildToggleRow(
            "Session Reminders",
            "Receive a reminder before upcoming lessons",
            UserPreferences.sessionRemindersEnabled(),
            enabled -> {
                UserPreferences.setSessionReminders(enabled);
                savePreferences(overlay);
            }
        );
        pushToggle = (ToggleButton) pushRow.getChildren().get(1);
        emailToggle = (ToggleButton) emailRow.getChildren().get(1);
        reminderToggle = (ToggleButton) reminderRow.getChildren().get(1);
        card.getChildren().addAll(pushRow, emailRow, reminderRow);
        return card;
    }

    private VBox buildAppearanceCard(StackPane overlay) {
        VBox card = buildCard("Appearance", "Personalise how EduLink GH looks");
        HBox themeRow = buildToggleRow(
            "Dark Mode",
            "Switch between light and dark appearance",
            ThemeManager.isDarkMode(),
            enabled -> {
                if (ThemeManager.isDarkMode() != enabled) {
                    ThemeManager.setDarkMode(enabled);
                    AlertUtil.showInline(
                        overlay,
                        enabled ? "Dark mode is active." : "Light mode is active.",
                        AlertUtil.Type.SUCCESS
                    );
                }
            }
        );
        ToggleButton themeToggle = (ToggleButton) themeRow.getChildren().get(1);
        ThemeManager.darkModeProperty().addListener((observable, oldValue, dark) -> {
            if (themeToggle.isSelected() != dark) {
                themeToggle.setSelected(dark);
            }
        });
        card.getChildren().add(themeRow);
        return card;
    }

    private VBox buildUpdatesCard(
        StackPane overlay
    ) {
        VBox card = buildCard(
            "Application Updates",
            "Installed client v" +
                ReleaseInfo.CLIENT_BUILD
        );

        Label status = new Label(
            "Check for a newer EduLink GH client at any time."
        );
        status.setWrapText(true);
        status.setStyle(
            "-fx-text-fill:#718096;" +
            "-fx-font-size:12px;"
        );

        Button action = UIFactory.smallBtn(
            "Check for Updates",
            AppColors.SKY,
            "white"
        );

        action.setOnAction(
            event ->
                checkForUpdates(
                    overlay,
                    status,
                    action
                )
        );

        HBox row = new HBox(
            18,
            status,
            action
        );
        row.setAlignment(
            Pos.CENTER_LEFT
        );
        row.setPadding(
            new Insets(
                14,
                20,
                18,
                20
            )
        );
        HBox.setHgrow(
            status,
            Priority.ALWAYS
        );

        card.getChildren().add(row);
        return card;
    }

    private void checkForUpdates(
        StackPane overlay,
        Label status,
        Button action
    ) {
        action.setDisable(true);
        action.setText("Checking...");
        status.setText(
            "Checking the EduLink GH update server..."
        );

        ClientUpdateService.checkAsync(
            updateInfo -> {
                status.setText(
                    "Version " +
                    updateInfo.version() +
                    " is available. " +
                    (
                        updateInfo.notes() == null ||
                        updateInfo.notes().isBlank()
                            ? ""
                            : updateInfo.notes()
                    )
                );

                action.setDisable(false);
                action.setText(
                    "Download v" +
                    updateInfo.version()
                );
                action.setOnAction(
                    event ->
                        downloadUpdate(
                            overlay,
                            status,
                            action,
                            updateInfo
                        )
                );
            },
            () -> {
                status.setText(
                    "You are using the latest version: v" +
                    ReleaseInfo.CLIENT_BUILD
                );
                action.setDisable(false);
                action.setText(
                    "Check Again"
                );
                action.setOnAction(
                    event ->
                        checkForUpdates(
                            overlay,
                            status,
                            action
                        )
                );
            },
            error -> {
                status.setText(
                    "The update check could not be completed."
                );
                action.setDisable(false);
                action.setText(
                    "Try Again"
                );
                action.setOnAction(
                    event ->
                        checkForUpdates(
                            overlay,
                            status,
                            action
                        )
                );

                AlertUtil.showInline(
                    overlay,
                    error,
                    AlertUtil.Type.WARNING
                );
            }
        );
    }

    private void downloadUpdate(
        StackPane overlay,
        Label status,
        Button action,
        ClientUpdateService.UpdateInfo updateInfo
    ) {
        action.setDisable(true);
        action.setText(
            "Downloading..."
        );
        status.setText(
            "Downloading EduLink GH v" +
            updateInfo.version() +
            " to your Downloads folder..."
        );

        ClientUpdateService.downloadAsync(
            updateInfo,
            downloadedFile -> {
                action.setText(
                    "Downloaded"
                );
                status.setText(
                    "Downloaded to " +
                    downloadedFile +
                    ". Close EduLink GH, extract the ZIP, and open the folder EduLink-GH-Client-v" +
                    updateInfo.version() +
                    "."
                );

                AlertUtil.showInline(
                    overlay,
                    "Update downloaded successfully.",
                    AlertUtil.Type.SUCCESS
                );
            },
            error -> {
                action.setDisable(false);
                action.setText(
                    "Try Download Again"
                );
                status.setText(
                    "The update download did not finish."
                );
                action.setOnAction(
                    event ->
                        downloadUpdate(
                            overlay,
                            status,
                            action,
                            updateInfo
                        )
                );

                AlertUtil.showInline(
                    overlay,
                    error,
                    AlertUtil.Type.ERROR
                );
            }
        );
    }

    private VBox buildSecurityCard() {
        VBox card = buildCard("Security", "Keep your EduLink GH account protected");
        card.getChildren().addAll(
            buildNavRow(
                "Change Password",
                "Verify by email code or your current password",
                AppColors.NAVY,
                () -> MainApp.setScene(new ChangePasswordPage().getView(MainApp.backAction()))
            ),
            buildNavRow(
                "Two-Factor Authentication",
                "Require an email code whenever you sign in",
                AppColors.SKY,
                () -> MainApp.setScene(new TwoFactorPage().getView(MainApp.backAction()))
            )
        );
        return card;
    }

    private VBox buildSupportCard(String role) {
        VBox card = buildCard("Support", "Guides, product information and feedback");
        card.getChildren().addAll(
            buildNavRow(
                "Help Center",
                "Read quick guides for students and tutors",
                AppColors.SKY,
                () -> MainApp.setScene(new HelpCenterPage().getView(role, MainApp.backAction()))
            ),
            buildNavRow(
                "About EduLink GH",
                "Mission, features, technology and release information",
                AppColors.GREEN,
                () -> MainApp.setScene(new AboutPage().getView(MainApp.backAction()))
            ),
            buildNavRow(
                "Send Feedback",
                "Send a suggestion or report a problem",
                AppColors.GOLD,
                () -> MainApp.setScene(new FeedbackPage().getView(MainApp.backAction()))
            )
        );
        return card;
    }

    private VBox buildDangerCard() {
        VBox card = buildCard("Session", "Account access controls");
        Button logout = UIFactory.primaryBtn("Log Out", AppColors.CORAL, "white");
        logout.setOnAction(event -> {
            ApiClient.clearSession();
            MainApp.replaceScene(new SplashScreen().getView());
        });
        VBox box = new VBox(logout);
        box.setPadding(new Insets(14, 20, 18, 20));
        card.getChildren().add(box);
        return card;
    }

    private Label buildVersionLabel() {
        Label version = new Label(ReleaseInfo.footerText());
        version.setFont(Font.font(11));
        version.setStyle("-fx-text-fill:#8B9BAB;");
        version.setAlignment(Pos.CENTER);
        version.setMaxWidth(Double.MAX_VALUE);
        version.setPadding(new Insets(8, 0, 0, 0));
        return version;
    }

    private void refreshPreferences() {
        UserPreferences.refreshAsync(() -> {
            loadingPreferences = true;
            setToggle(pushToggle, UserPreferences.pushNotificationsEnabled());
            setToggle(emailToggle, UserPreferences.emailAlertsEnabled());
            setToggle(reminderToggle, UserPreferences.sessionRemindersEnabled());
            loadingPreferences = false;
        });
    }

    private void setToggle(ToggleButton toggle, boolean value) {
        if (toggle != null) {
            toggle.setSelected(value);
            styleToggle(toggle, value);
        }
    }

    private void savePreferences(StackPane overlay) {
        if (loadingPreferences) {
            return;
        }
        UserPreferences.saveAsync(
            null,
            message -> AlertUtil.showInline(overlay, message, AlertUtil.Type.WARNING)
        );
    }

    private VBox buildCard(String title, String subtitle) {
        VBox card = new VBox();
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle("-fx-background-color:white;-fx-background-radius:18;-fx-border-color:#E6ECF2;-fx-border-width:1;-fx-border-radius:18;-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.07),18,0,0,4);");
        VBox heading = new VBox(2);
        heading.setPadding(new Insets(18, 20, 12, 20));
        heading.getChildren().addAll(
            UIFactory.boldLabel(title, AppColors.NAVY, 15),
            UIFactory.subLabel(subtitle, "#718096", 11)
        );
        card.getChildren().add(heading);
        return card;
    }

    private HBox buildToggleRow(
        String title,
        String subtitle,
        boolean initial,
        Consumer<Boolean> onChange
    ) {
        HBox row = new HBox(16);
        row.setPadding(new Insets(13, 20, 13, 20));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-border-color:#EEF2F6;-fx-border-width:1 0 0 0;");
        VBox text = new VBox(2);
        HBox.setHgrow(text, Priority.ALWAYS);
        text.getChildren().addAll(
            UIFactory.boldLabel(title, AppColors.NAVY, 14),
            UIFactory.subLabel(subtitle, "#718096", 11)
        );
        ToggleButton toggle = new ToggleButton();
        toggle.setSelected(initial);
        styleToggle(toggle, initial);
        toggle.selectedProperty().addListener((observable, oldValue, enabled) -> {
            styleToggle(toggle, enabled);
            if (!loadingPreferences) {
                onChange.accept(enabled);
            }
        });
        row.getChildren().addAll(text, toggle);
        return row;
    }

    private void styleToggle(ToggleButton toggle, boolean enabled) {
        toggle.setText(enabled ? "ON" : "OFF");
        toggle.setStyle(
            "-fx-background-color:" + (enabled ? AppColors.GREEN : "#CBD5DF") + ";" +
            "-fx-text-fill:white;-fx-font-size:11px;-fx-font-weight:bold;" +
            "-fx-background-radius:18;-fx-padding:6 14;"
        );
    }

    private HBox buildNavRow(
        String title,
        String subtitle,
        String accent,
        Runnable action
    ) {
        HBox row = new HBox(14);
        row.setPadding(new Insets(13, 20, 13, 20));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-border-color:#EEF2F6;-fx-border-width:1 0 0 0;-fx-cursor:hand;");
        StackPane dot = new StackPane();
        dot.setMinSize(9, 9);
        dot.setPrefSize(9, 9);
        dot.setMaxSize(9, 9);
        dot.setStyle("-fx-background-color:" + accent + ";-fx-background-radius:10;");
        VBox text = new VBox(2);
        HBox.setHgrow(text, Priority.ALWAYS);
        text.getChildren().addAll(
            UIFactory.boldLabel(title, AppColors.NAVY, 14),
            UIFactory.subLabel(subtitle, "#718096", 11)
        );
        Label chevron = new Label("›");
        chevron.setFont(Font.font("System", FontWeight.BOLD, 21));
        chevron.setStyle("-fx-text-fill:#A7B4C1;");
        row.getChildren().addAll(dot, text, chevron);
        row.setOnMouseClicked(event -> action.run());
        return row;
    }
}
