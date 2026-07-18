package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.NotificationCenter;
import com.edulinkgh.utils.ProfessionalDialog;
import com.edulinkgh.utils.SkeletonLoader;
import com.edulinkgh.utils.UIFactory;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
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

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Optional;

public class BookSessionPage {

    private final String teacherId;
    private final String teacherName;
    private final String teacherSubject;
    private final String teacherQual;
    private final AppShell shell;

    public BookSessionPage(
        String teacherId,
        String teacherName,
        String teacherSubject,
        String teacherQual
    ) {
        this(
            teacherId,
            teacherName,
            teacherSubject,
            teacherQual,
            null
        );
    }

    public BookSessionPage(
        String teacherId,
        String teacherName,
        String teacherSubject,
        String teacherQual,
        AppShell shell
    ) {
        this.teacherId = teacherId;
        this.teacherName = teacherName;
        this.teacherSubject = teacherSubject;
        this.teacherQual = teacherQual;
        this.shell = shell;
    }

    public Parent getView(Runnable onBack) {
        StackPane overlay = new StackPane();

        VBox root = new VBox(0);
        root.setPrefSize(480, 820);
        root.setMaxWidth(Double.MAX_VALUE);
        root.setMaxHeight(Double.MAX_VALUE);
        root.setStyle("-fx-background-color:" + AppColors.BG + ";");

        VBox header = new VBox(4);
        header.setPadding(new Insets(40, 28, 56, 28));
        header.setMaxWidth(Double.MAX_VALUE);

        Stop[] stops = {
            new Stop(0, Color.web(AppColors.SKY)),
            new Stop(1, Color.web("#1a6fa8"))
        };

        header.setBackground(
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
                    CornerRadii.EMPTY,
                    Insets.EMPTY
                )
            )
        );

        Button back = new Button("← Back");
        back.setStyle(
            "-fx-background-color:rgba(255,255,255,0.18);" +
            "-fx-text-fill:white;" +
            "-fx-background-radius:10;" +
            "-fx-padding:8 14 8 14;" +
            "-fx-font-size:13px;" +
            "-fx-cursor:hand;"
        );
        back.setOnAction(event -> {
            if (onBack != null) {
                onBack.run();
            }
        });

        Label title = new Label("Book a Session");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 26));
        title.setStyle("-fx-text-fill:white;");

        HBox teacherChip = new HBox(10);
        teacherChip.setPadding(new Insets(10, 14, 10, 14));
        teacherChip.setStyle(
            "-fx-background-color:rgba(255,255,255,0.2);" +
            "-fx-background-radius:12;"
        );
        teacherChip.setAlignment(Pos.CENTER_LEFT);
        teacherChip.setMaxWidth(Double.MAX_VALUE);

        String safeTeacherName =
            teacherName == null || teacherName.isBlank()
                ? "Teacher"
                : teacherName;

        String initials =
            safeTeacherName.length() >= 2
                ? safeTeacherName.substring(0, 2).toUpperCase()
                : safeTeacherName.substring(0, 1).toUpperCase();

        StackPane avatar = UIFactory.avatar(
            initials,
            "rgba(255,255,255,0.5)",
            38
        );

        VBox teacherInfo = new VBox(2);
        HBox.setHgrow(teacherInfo, Priority.ALWAYS);

        Label teacherNameLabel = new Label(safeTeacherName);
        teacherNameLabel.setFont(
            Font.font("System", FontWeight.BOLD, 14)
        );
        teacherNameLabel.setStyle("-fx-text-fill:white;");

        String subjectText =
            teacherSubject == null ? "" : teacherSubject;

        String qualificationText =
            teacherQual == null ? "" : teacherQual;

        String detailText;
        if (!subjectText.isBlank() && !qualificationText.isBlank()) {
            detailText = subjectText + " · " + qualificationText;
        } else if (!subjectText.isBlank()) {
            detailText = subjectText;
        } else {
            detailText = qualificationText;
        }

        Label teacherDetailsLabel = new Label(detailText);
        teacherDetailsLabel.setFont(Font.font(11));
        teacherDetailsLabel.setStyle(
            "-fx-text-fill:rgba(255,255,255,0.8);"
        );
        teacherDetailsLabel.setWrapText(true);

        teacherInfo.getChildren().addAll(
            teacherNameLabel,
            teacherDetailsLabel
        );

        teacherChip.getChildren().addAll(
            avatar,
            teacherInfo
        );

        VBox.setMargin(back, new Insets(0, 0, 16, 0));
        VBox.setMargin(title, new Insets(0, 0, 12, 0));

        header.getChildren().addAll(
            back,
            title,
            teacherChip
        );

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(
            ScrollPane.ScrollBarPolicy.NEVER
        );
        scrollPane.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-background:transparent;" +
            "-fx-border-color:transparent;"
        );
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        VBox sessionsContainer = new VBox(16);
        sessionsContainer.setPadding(
            new Insets(28, 24, 56, 24)
        );
        sessionsContainer.setMaxWidth(Double.MAX_VALUE);
        sessionsContainer.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:28 28 0 0;"
        );
        sessionsContainer.setTranslateY(-24);

        Label sectionTitle =
            UIFactory.heading("Available Sessions", 16);

        VBox loadingSkeleton =
            SkeletonLoader.dashboardSkeleton();

        sessionsContainer.getChildren().addAll(
            sectionTitle,
            loadingSkeleton
        );

        scrollPane.setContent(sessionsContainer);
        root.getChildren().addAll(header, scrollPane);

        overlay.getChildren().add(root);
        StackPane.setAlignment(root, Pos.TOP_LEFT);

        loadSessions(
            sessionsContainer,
            loadingSkeleton,
            overlay
        );

        return overlay;
    }

    private void loadSessions(
        VBox sessionsContainer,
        VBox loadingSkeleton,
        StackPane overlay
    ) {
        Thread loadThread = new Thread(() -> {
            try {
                /*
                 * /api/sessions is protected by Spring Security.
                 * The logged-in user's JWT must therefore be included.
                 */
                HttpResponse<String> response =
                    ApiClient.get("/sessions");

                Platform.runLater(() -> {
                    sessionsContainer
                        .getChildren()
                        .remove(loadingSkeleton);

                    if (!ApiClient.isSuccess(response)) {
                        showLoadError(
                            response,
                            sessionsContainer,
                            overlay
                        );
                        return;
                    }

                    List<String> sessions =
                        JsonParser.parseArray(response.body());

                    List<String> teacherSessions =
                        sessions.stream()
                            .filter(this::belongsToSelectedTeacher)
                            .filter(this::isAvailableSession)
                            .toList();

                    if (teacherSessions.isEmpty()) {
                        showEmptyState(sessionsContainer);
                        return;
                    }

                    teacherSessions.forEach(session ->
                        sessionsContainer
                            .getChildren()
                            .add(
                                buildSessionCard(
                                    session,
                                    overlay
                                )
                            )
                    );
                });

            } catch (Exception exception) {
                exception.printStackTrace();

                Platform.runLater(() -> {
                    sessionsContainer
                        .getChildren()
                        .remove(loadingSkeleton);

                    AlertUtil.showInline(
                        overlay,
                        "We could not connect to the server. " +
                        "Check that the backend is running and try again.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        loadThread.setDaemon(true);
        loadThread.start();
    }

    private boolean belongsToSelectedTeacher(
        String sessionJson
    ) {
        if (sessionJson == null || sessionJson.isBlank()) {
            return false;
        }

        int teacherIndex =
            sessionJson.indexOf("\"teacher\"");

        if (teacherIndex == -1) {
            return false;
        }

        String teacherPart =
            sessionJson.substring(teacherIndex);

        boolean nameMatches =
            teacherName != null &&
            !teacherName.isBlank() &&
            teacherPart.contains(teacherName);

        boolean idMatches =
            teacherId != null &&
            !teacherId.isBlank() &&
            (
                teacherPart.contains(
                    "\"id\":" + teacherId
                ) ||
                teacherPart.contains(
                    "\"id\":\"" + teacherId + "\""
                )
            );

        return nameMatches || idMatches;
    }

    private boolean isAvailableSession(
        String sessionJson
    ) {
        String status =
            JsonParser.getString(sessionJson, "status");

        return "UPCOMING".equalsIgnoreCase(status) ||
               "LIVE".equalsIgnoreCase(status);
    }

    private void showLoadError(
        HttpResponse<String> response,
        VBox sessionsContainer,
        StackPane overlay
    ) {
        int statusCode = response.statusCode();

        String message;
        if (statusCode == 401 || statusCode == 403) {
            message =
                "Your login session could not be verified. " +
                "Please sign in again.";
        } else {
            String backendMessage =
                JsonParser.getError(response.body());

            message =
                backendMessage == null ||
                backendMessage.isBlank()
                    ? "Sessions could not be loaded right now."
                    : backendMessage;
        }

        showRetryState(
            sessionsContainer,
            overlay,
            message
        );
    }

    private void showRetryState(
        VBox sessionsContainer,
        StackPane overlay,
        String message
    ) {
        VBox state = new VBox(12);
        state.setAlignment(Pos.CENTER);
        state.setPadding(new Insets(36, 16, 36, 16));

        Label icon = new Label("📡");
        icon.setFont(Font.font(38));

        Label heading = UIFactory.boldLabel(
            "Unable to load sessions",
            AppColors.NAVY,
            16
        );

        Label description = new Label(message);
        description.setFont(Font.font(13));
        description.setStyle("-fx-text-fill:#777777;");
        description.setWrapText(true);
        description.setAlignment(Pos.CENTER);
        description.setMaxWidth(360);

        Button retryButton = UIFactory.primaryBtn(
            "Try Again",
            AppColors.SKY,
            "white"
        );
        retryButton.setPrefWidth(150);

        retryButton.setOnAction(event -> {
            sessionsContainer.getChildren().remove(state);

            VBox skeleton =
                SkeletonLoader.dashboardSkeleton();

            sessionsContainer
                .getChildren()
                .add(skeleton);

            loadSessions(
                sessionsContainer,
                skeleton,
                overlay
            );
        });

        state.getChildren().addAll(
            icon,
            heading,
            description,
            retryButton
        );

        sessionsContainer.getChildren().add(state);

        AlertUtil.showInline(
            overlay,
            message,
            AlertUtil.Type.ERROR
        );
    }

    private void showEmptyState(
        VBox sessionsContainer
    ) {
        VBox emptyState = new VBox(10);
        emptyState.setAlignment(Pos.CENTER);
        emptyState.setPadding(
            new Insets(40, 0, 40, 0)
        );

        Label icon = new Label("📅");
        icon.setFont(Font.font(44));

        Label heading = UIFactory.boldLabel(
            "No sessions available",
            AppColors.NAVY,
            16
        );

        Label description = UIFactory.subLabel(
            "This teacher has no upcoming sessions yet.",
            "#AAAAAA",
            13
        );
        description.setWrapText(true);

        emptyState.getChildren().addAll(
            icon,
            heading,
            description
        );

        sessionsContainer
            .getChildren()
            .add(emptyState);
    }

    private VBox buildSessionCard(
        String sessionJson,
        StackPane overlay
    ) {
        long id =
            JsonParser.getLong(sessionJson, "id");

        String subject =
            safeText(
                JsonParser.getString(
                    sessionJson,
                    "subject"
                )
            );

        String description =
            safeText(
                JsonParser.getString(
                    sessionJson,
                    "description"
                )
            );

        String scheduledAt =
            safeText(
                JsonParser.getString(
                    sessionJson,
                    "scheduledAt"
                )
            );

        String status =
            safeText(
                JsonParser.getString(
                    sessionJson,
                    "status"
                )
            );

        long enrolledCount =
            JsonParser.getLong(
                sessionJson,
                "enrolledCount"
            );

        double fee =
            JsonParser.getDouble(
                sessionJson,
                "feeGhc"
            );

        int duration =
            (int) JsonParser.getLong(
                sessionJson,
                "durationMinutes"
            );

        String dateDisplay =
            scheduledAt.length() > 10
                ? scheduledAt.substring(0, 10)
                : scheduledAt;

        String timeDisplay =
            scheduledAt.length() > 16
                ? scheduledAt.substring(11, 16)
                : "";

        VBox card = new VBox(12);
        card.setPadding(new Insets(18));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:16;" +
            "-fx-border-color:#F0F0F0;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:16;" +
            "-fx-effect:dropshadow(" +
            "gaussian,rgba(0,0,0,0.08),16,0,0,3" +
            ");"
        );

        HBox topRow = new HBox(12);
        topRow.setAlignment(Pos.CENTER_LEFT);

        VBox info = new VBox(3);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label subjectLabel = UIFactory.boldLabel(
            subject,
            AppColors.NAVY,
            15
        );

        Label dateLabel = UIFactory.subLabel(
            "📅 " + dateDisplay +
            "  🕐 " + timeDisplay +
            "  ⏱ " + duration + " min",
            "#666666",
            12
        );
        dateLabel.setWrapText(true);

        Label enrolledLabel = UIFactory.subLabel(
            "👩‍🎓 " + enrolledCount +
            " students enrolled",
            "#888888",
            11
        );

        info.getChildren().addAll(
            subjectLabel,
            dateLabel,
            enrolledLabel
        );

        boolean live =
            "LIVE".equalsIgnoreCase(status);

        Label badge = UIFactory.badge(
            live ? "🔴 LIVE" : "Upcoming",
            live ? AppColors.CORAL : AppColors.GREEN
        );

        topRow.getChildren().addAll(info, badge);
        card.getChildren().add(topRow);

        if (!description.isBlank()) {
            Label descriptionLabel =
                new Label(description);

            descriptionLabel.setFont(Font.font(13));
            descriptionLabel.setStyle(
                "-fx-text-fill:#666666;"
            );
            descriptionLabel.setWrapText(true);

            card.getChildren().add(descriptionLabel);
        }

        HBox bottomRow = new HBox(12);
        bottomRow.setAlignment(Pos.CENTER_LEFT);

        VBox feeBox = new VBox(2);

        Label feeLabel = UIFactory.subLabel(
            "Session Fee",
            "#888888",
            11
        );

        Label feeAmount = UIFactory.boldLabel(
            "GHC " + String.format("%.2f", fee),
            AppColors.GREEN,
            18
        );

        feeBox.getChildren().addAll(
            feeLabel,
            feeAmount
        );

        HBox.setHgrow(feeBox, Priority.ALWAYS);

        String defaultButtonText = enrollmentButtonText(live, fee);

        Button enrollButton = UIFactory.primaryBtn(
            defaultButtonText,
            live ? AppColors.CORAL : AppColors.GREEN,
            "white"
        );
        enrollButton.setPrefWidth(130);

        enrollButton.setOnAction(event -> {
            String paymentMethod = "";
            String paymentNumber = "";
            if (fee > 0) {
                PaymentChoice choice = showPaymentDialog(
                    subject,
                    fee
                );
                if (choice == null) {
                    return;
                }
                paymentMethod = choice.provider;
                paymentNumber = choice.phoneNumber;
            }

            enrollInSession(
                id,
                subject,
                live,
                fee,
                paymentMethod,
                paymentNumber,
                enrollButton,
                overlay
            );
        });

        bottomRow.getChildren().addAll(
            feeBox,
            enrollButton
        );

        card.getChildren().add(bottomRow);

        return card;
    }

    private void enrollInSession(
        long sessionId,
        String subject,
        boolean live,
        double fee,
        String paymentMethod,
        String paymentNumber,
        Button enrollButton,
        StackPane overlay
    ) {
        if (!ApiClient.isLoggedIn()) {
            AlertUtil.showInline(
                overlay,
                "Please sign in before enrolling.",
                AlertUtil.Type.WARNING
            );
            return;
        }

        enrollButton.setText("Enrolling...");
        enrollButton.setDisable(true);

        Thread enrollThread = new Thread(() -> {
            try {
                String endpoint = fee > 0
                    ? "/payments/session/" + sessionId
                    : "/sessions/enroll/" + sessionId;

                String requestBody = fee > 0
                    ? "{\"provider\":\"" +
                        JsonParser.escape(paymentMethod) +
                        "\",\"momoNumber\":\"" +
                        JsonParser.escape(paymentNumber) +
                        "\"}"
                    : "{}";

                HttpResponse<String> response =
                    ApiClient.post(endpoint, requestBody);

                Platform.runLater(() -> {
                    if (ApiClient.isSuccess(response)) {
                        enrollButton.setText("✓ Enrolled");
                        enrollButton.setDisable(true);

                        String reference =
                            JsonParser.getString(
                                response.body(),
                                "reference"
                            );

                        String successMessage;
                        if (fee > 0) {
                            successMessage =
                                "Payment via " + paymentMethod +
                                " was recorded. You are enrolled in " +
                                subject +
                                (reference == null || reference.isBlank()
                                    ? "."
                                    : ". Reference: " + reference);
                        } else {
                            successMessage =
                                "You are enrolled in " + subject + ".";
                        }

                        NotificationCenter.addEvent(
                            "student-session-" + sessionId,
                            "Session enrolled",
                            successMessage,
                            AppColors.GREEN
                        );

                        if (shell != null) {
                            shell.invalidatePage("student");
                        }

                        enrollButton.setText("View My Sessions");
                        enrollButton.setDisable(false);
                        enrollButton.setOnAction(viewEvent -> {
                            if (shell != null) {
                                shell.invalidatePage("student");
                                MainApp.setScene(shell.getView());
                                shell.navigateTo("student");
                            }
                        });

                        AlertUtil.showInline(
                            overlay,
                            successMessage,
                            AlertUtil.Type.SUCCESS
                        );
                        return;
                    }

                    enrollButton.setText(
                        enrollmentButtonText(live, fee)
                    );
                    enrollButton.setDisable(false);

                    String message =
                        JsonParser.getError(response.body());

                    if (
                        message == null ||
                        message.isBlank()
                    ) {
                        message =
                            "Enrollment could not be completed.";
                    }

                    AlertUtil.showInline(
                        overlay,
                        message,
                        AlertUtil.Type.ERROR
                    );
                });

            } catch (Exception exception) {
                exception.printStackTrace();

                Platform.runLater(() -> {
                    enrollButton.setText(
                        enrollmentButtonText(live, fee)
                    );
                    enrollButton.setDisable(false);

                    AlertUtil.showInline(
                        overlay,
                        "We could not connect to the server.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        enrollThread.setDaemon(true);
        enrollThread.start();
    }

    private PaymentChoice showPaymentDialog(
        String subject,
        double fee
    ) {
        Dialog<ButtonType> dialog =
            new Dialog<>();

        dialog.initOwner(
            MainApp.primaryStage
        );
        dialog.setResizable(false);

        ButtonType payButtonType =
            new ButtonType(
                "Confirm Payment",
                ButtonBar.ButtonData.OK_DONE
            );

        dialog.getDialogPane()
            .getButtonTypes()
            .addAll(
                payButtonType,
                ButtonType.CANCEL
            );

        StackPane paymentIcon =
            new StackPane();

        paymentIcon.setMinSize(54, 54);
        paymentIcon.setPrefSize(54, 54);
        paymentIcon.setMaxSize(54, 54);
        paymentIcon.setStyle(
            "-fx-background-color:" +
            AppColors.MINT +
            ";" +
            "-fx-background-radius:28;"
        );

        Label currencyIcon =
            new Label("₵");

        currencyIcon.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                25
            )
        );
        currencyIcon.setStyle(
            "-fx-text-fill:" +
            AppColors.GREEN +
            ";"
        );

        paymentIcon.getChildren()
            .add(currencyIcon);

        Label sessionLabel =
            new Label(subject);

        sessionLabel.setWrapText(true);
        sessionLabel.setFont(
            Font.font(
                "Georgia",
                FontWeight.BOLD,
                17
            )
        );
        sessionLabel.setStyle(
            "-fx-text-fill:" +
            AppColors.NAVY +
            ";"
        );

        Label amount =
            new Label(
                "GHS " +
                String.format(
                    "%.2f",
                    fee
                )
            );

        amount.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                25
            )
        );
        amount.setStyle(
            "-fx-text-fill:" +
            AppColors.GREEN +
            ";"
        );

        VBox summaryCard =
            new VBox(
                5,
                sessionLabel,
                amount
            );

        summaryCard.setPadding(
            new Insets(
                16,
                18,
                16,
                18
            )
        );
        summaryCard.setMaxWidth(
            Double.MAX_VALUE
        );
        summaryCard.setStyle(
            "-fx-background-color:" +
            AppColors.MINT +
            ";" +
            "-fx-background-radius:14;" +
            "-fx-border-color:" +
            AppColors.GREEN +
            "33;" +
            "-fx-border-radius:14;"
        );

        ComboBox<String> provider =
            new ComboBox<>();

        provider.getItems().addAll(
            "MTN MoMo",
            "Telecel Cash",
            "AirtelTigo Money"
        );
        provider.setValue("MTN MoMo");
        provider.setMaxWidth(
            Double.MAX_VALUE
        );
        provider.setPrefHeight(44);

        TextField phone =
            new TextField();

        phone.setPromptText(
            "Enter 10-digit mobile money number"
        );
        phone.setMaxWidth(
            Double.MAX_VALUE
        );
        phone.setPrefHeight(44);

        phone.textProperty()
            .addListener(
                (
                    observable,
                    oldValue,
                    newValue
                ) -> {
                    String digits =
                        newValue.replaceAll(
                            "[^0-9]",
                            ""
                        );

                    if (digits.length() > 10) {
                        digits =
                            digits.substring(
                                0,
                                10
                            );
                    }

                    if (!newValue.equals(digits)) {
                        phone.setText(digits);
                    }
                }
            );

        Label notice =
            new Label(
                "Demo payment only. No real money will be deducted."
            );

        notice.setWrapText(true);
        notice.setPadding(
            new Insets(
                11,
                13,
                11,
                13
            )
        );
        notice.setMaxWidth(
            Double.MAX_VALUE
        );
        notice.setStyle(
            "-fx-background-color:" +
            AppColors.LIGHT_GOLD +
            ";" +
            "-fx-background-radius:11;" +
            "-fx-text-fill:#7A5A00;" +
            "-fx-font-size:11px;"
        );

        VBox content =
            new VBox(
                13,
                paymentIcon,
                summaryCard,
                UIFactory.boldLabel(
                    "Payment network",
                    AppColors.NAVY,
                    11
                ),
                provider,
                UIFactory.boldLabel(
                    "Mobile Money number",
                    AppColors.NAVY,
                    11
                ),
                phone,
                notice
            );

        content.setAlignment(
            Pos.CENTER_LEFT
        );
        content.setPadding(
            new Insets(
                4,
                0,
                4,
                0
            )
        );
        content.setPrefWidth(450);

        dialog.getDialogPane()
            .setContent(content);

        Node confirmButton =
            dialog.getDialogPane()
                .lookupButton(
                    payButtonType
                );

        confirmButton.disableProperty()
            .bind(
                phone.textProperty()
                    .length()
                    .isNotEqualTo(10)
            );

        ProfessionalDialog.apply(
            dialog,
            "Confirm Payment",
            "Review the session and complete the Mobile Money details.",
            AppColors.GREEN,
            520
        );

        Optional<ButtonType> result =
            dialog.showAndWait();

        if (
            result.isEmpty() ||
            result.get() != payButtonType
        ) {
            return null;
        }

        return new PaymentChoice(
            provider.getValue(),
            phone.getText()
        );
    }

    private String enrollmentButtonText(boolean live, double fee) {
        if (fee > 0) {
            return live ? "Pay & Join →" : "Pay & Enroll →";
        }
        return live ? "Join Now →" : "Enroll →";
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }

    private static final class PaymentChoice {
        private final String provider;
        private final String phoneNumber;

        private PaymentChoice(
            String provider,
            String phoneNumber
        ) {
            this.provider = provider;
            this.phoneNumber = phoneNumber;
        }
    }

}
