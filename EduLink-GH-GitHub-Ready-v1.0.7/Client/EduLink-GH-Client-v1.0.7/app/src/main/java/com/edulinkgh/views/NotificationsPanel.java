package com.edulinkgh.views;

import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.NotificationCenter;
import com.edulinkgh.utils.ThemeManager;
import com.edulinkgh.utils.UIFactory;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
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

public class NotificationsPanel {

    private VBox listContainer;
    private Label unreadLabel;
    private ProgressIndicator loading;

    public Parent getView(Runnable onBack) {
        VBox root = new VBox(0);
        root.setMinWidth(760);
        root.setMaxWidth(Double.MAX_VALUE);
        root.setStyle(
            "-fx-background-color:" + AppColors.BG + ";"
        );

        VBox header = buildHeader(onBack);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-background:transparent;"
        );
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        StackPane shell = new StackPane();
        shell.setPadding(new Insets(0, 24, 60, 24));
        shell.setAlignment(Pos.TOP_CENTER);

        listContainer = new VBox(12);
        listContainer.setMaxWidth(900);
        listContainer.setTranslateY(-20);

        HBox toolbar = new HBox(10);
        toolbar.setAlignment(Pos.CENTER_RIGHT);

        Button refresh = new Button("Refresh");
        refresh.setStyle(
            "-fx-background-color:#EEF2F6;" +
            "-fx-text-fill:" + AppColors.NAVY + ";" +
            "-fx-font-size:12px;" +
            "-fx-font-weight:bold;" +
            "-fx-background-radius:10;" +
            "-fx-padding:8 12;"
        );
        refresh.setOnAction(event -> loadNotifications());

        Button markAll = new Button("Mark all as read");
        markAll.setStyle(
            "-fx-background-color:" + AppColors.MINT + ";" +
            "-fx-text-fill:" + AppColors.GREEN + ";" +
            "-fx-font-size:12px;" +
            "-fx-font-weight:bold;" +
            "-fx-background-radius:10;" +
            "-fx-padding:8 12;"
        );
        markAll.setOnAction(event -> {
            NotificationCenter.markAllRead();
            renderNotifications();
            updateUnreadLabel();
        });

        toolbar.getChildren().addAll(refresh, markAll);
        listContainer.getChildren().add(toolbar);

        loading = new ProgressIndicator();
        loading.setMaxSize(36, 36);
        VBox loadingBox = new VBox(10, loading);
        loadingBox.setAlignment(Pos.CENTER);
        loadingBox.setPadding(new Insets(45));
        listContainer.getChildren().add(loadingBox);

        shell.getChildren().add(listContainer);
        scrollPane.setContent(shell);
        root.getChildren().addAll(header, scrollPane);

        ThemeManager.applyToNode(root);
        loadNotifications();
        return root;
    }

    private VBox buildHeader(Runnable onBack) {
        VBox header = new VBox(4);
        header.setPadding(new Insets(38, 34, 52, 34));

        Stop[] stops = {
            new Stop(0, Color.web(AppColors.NAVY)),
            new Stop(1, Color.web(AppColors.NAVY2))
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

        Button back = new Button("← Back");
        back.setStyle(
            "-fx-background-color:rgba(255,255,255,0.14);" +
            "-fx-text-fill:white;" +
            "-fx-background-radius:10;" +
            "-fx-padding:8 14;"
        );
        back.setOnAction(event -> {
            if (onBack != null) {
                onBack.run();
            }
        });

        Label title = new Label("Notifications");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 27));
        title.setStyle("-fx-text-fill:white;");

        unreadLabel = new Label();
        unreadLabel.setFont(Font.font(13));
        unreadLabel.setStyle("-fx-text-fill:#B8C7D8;");
        updateUnreadLabel();

        VBox.setMargin(back, new Insets(0, 0, 18, 0));
        VBox.setMargin(title, new Insets(0, 0, 3, 0));

        header.getChildren().addAll(back, title, unreadLabel);
        return header;
    }

    private void loadNotifications() {
        NotificationCenter.bindToUser(
            ApiClient.getCurrentRole(),
            ApiClient.getCurrentUserId(),
            ApiClient.getCurrentEmail()
        );

        Thread worker = new Thread(() -> {
            try {
                syncFromBackend();
            } catch (Exception ignored) {
                // Existing action notifications still remain available.
            }

            Platform.runLater(() -> {
                renderNotifications();
                updateUnreadLabel();
            });
        });

        worker.setDaemon(true);
        worker.start();
    }

    private void syncFromBackend() throws Exception {
        String role = ApiClient.getCurrentRole();

        if ("TEACHER".equalsIgnoreCase(role)) {
            HttpResponse<String> response =
                ApiClient.get("/sessions/my/teacher");
            if (ApiClient.isSuccess(response)) {
                syncTeacherSessions(
                    JsonParser.parseArray(response.body())
                );
            }
            return;
        }

        if ("ADMIN".equalsIgnoreCase(role)) {
            HttpResponse<String> response =
                ApiClient.get("/admin/stats");
            if (ApiClient.isSuccess(response)) {
                long pending = JsonParser.getLong(
                    response.body(),
                    "pendingVerifications"
                );
                NotificationCenter.upsertContext(
                    "admin-verification-summary",
                    "Tutor verification queue",
                    pending == 0
                        ? "There are no tutor applications waiting for approval."
                        : pending + " tutor application(s) require review.",
                    "Current",
                    pending == 0 ? AppColors.GREEN : AppColors.GOLD
                );
            }
            return;
        }

        HttpResponse<String> response =
            ApiClient.get("/sessions/my/student");
        if (ApiClient.isSuccess(response)) {
            syncStudentSessions(
                JsonParser.parseArray(response.body())
            );
        }
    }

    private void syncStudentSessions(List<String> sessions) {
        for (String session : sessions) {
            long id = JsonParser.getLong(session, "id");
            String subject = JsonParser.getString(session, "subject");
            String status = JsonParser.getString(session, "status");
            String scheduled = JsonParser.getString(
                session,
                "scheduledAt"
            );
            String teacherJson = JsonParser.getString(
                session,
                "teacher"
            );
            String teacher = JsonParser.getString(
                teacherJson,
                "fullName"
            );

            String title;
            String color;
            if ("LIVE".equalsIgnoreCase(status)) {
                title = "Session is live";
                color = AppColors.CORAL;
            } else if ("COMPLETED".equalsIgnoreCase(status)) {
                title = "Session completed";
                color = AppColors.GREEN;
            } else if ("CANCELLED".equalsIgnoreCase(status)) {
                title = "Session cancelled";
                color = AppColors.CORAL;
            } else {
                title = "Enrolled session";
                color = AppColors.SKY;
            }

            NotificationCenter.upsertContext(
                "student-session-" + id,
                title,
                subject +
                    (teacher.isBlank() ? "" : " with " + teacher) +
                    ".",
                formatDate(scheduled),
                color
            );
        }
    }

    private void syncTeacherSessions(List<String> sessions) {
        for (String session : sessions) {
            long id = JsonParser.getLong(session, "id");
            String subject = JsonParser.getString(session, "subject");
            String status = JsonParser.getString(session, "status");
            long enrolled = JsonParser.getLong(
                session,
                "enrolledCount"
            );
            String scheduled = JsonParser.getString(
                session,
                "scheduledAt"
            );

            NotificationCenter.upsertContext(
                "teacher-session-" + id,
                "Session update",
                subject + " has " + enrolled +
                    " enrolled student(s). Status: " + status + ".",
                formatDate(scheduled),
                "LIVE".equalsIgnoreCase(status)
                    ? AppColors.CORAL
                    : AppColors.GREEN
            );
        }
    }

    private String formatDate(String value) {
        if (value == null || value.isBlank()) {
            return "Current";
        }
        if (value.length() >= 16) {
            return value.substring(0, 10) +
                " at " + value.substring(11, 16);
        }
        return value;
    }

    private void renderNotifications() {
        if (listContainer == null) {
            return;
        }

        while (listContainer.getChildren().size() > 1) {
            listContainer.getChildren().remove(1);
        }

        List<NotificationCenter.Entry> notifications =
            NotificationCenter.snapshot();

        if (notifications.isEmpty()) {
            VBox empty = new VBox(8);
            empty.setAlignment(Pos.CENTER);
            empty.setPadding(new Insets(40));
            empty.getChildren().addAll(
                UIFactory.boldLabel(
                    "You're all caught up",
                    AppColors.NAVY,
                    16
                ),
                UIFactory.subLabel(
                    "Bookings, session changes and ratings will appear here.",
                    "#718096",
                    12
                )
            );
            listContainer.getChildren().add(empty);
            ThemeManager.applyToNode(empty);
            return;
        }

        for (NotificationCenter.Entry item : notifications) {
            HBox card = buildNotificationCard(item);
            listContainer.getChildren().add(card);
            ThemeManager.applyToNode(card);
        }
    }

    private HBox buildNotificationCard(
        NotificationCenter.Entry item
    ) {
        HBox card = new HBox(14);
        card.setPadding(new Insets(16));
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle(
            "-fx-background-color:" +
            (item.unread() ? "white" : "#F8FAFC") + ";" +
            "-fx-background-radius:15;" +
            "-fx-border-color:#E6ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:15;" +
            "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.05),12,0,0,2);"
        );

        StackPane accent = new StackPane();
        accent.setMinSize(38, 38);
        accent.setPrefSize(38, 38);
        accent.setMaxSize(38, 38);
        accent.setStyle(
            "-fx-background-color:" + item.color() + "20;" +
            "-fx-background-radius:19;"
        );
        Label accentLabel = new Label("•");
        accentLabel.setFont(Font.font(25));
        accentLabel.setStyle(
            "-fx-text-fill:" + item.color() + ";"
        );
        accent.getChildren().add(accentLabel);

        VBox text = new VBox(3);
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox titleRow = new HBox(8);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Label title = UIFactory.boldLabel(
            item.title(),
            AppColors.NAVY,
            14
        );
        titleRow.getChildren().add(title);

        if (item.unread()) {
            StackPane dot = new StackPane();
            dot.setMinSize(7, 7);
            dot.setPrefSize(7, 7);
            dot.setMaxSize(7, 7);
            dot.setStyle(
                "-fx-background-color:" + AppColors.CORAL + ";" +
                "-fx-background-radius:7;"
            );
            titleRow.getChildren().add(dot);
        }

        Label body = new Label(item.body());
        body.setFont(Font.font(12));
        body.setStyle("-fx-text-fill:#61758A;");
        body.setWrapText(true);

        Label time = new Label(item.time());
        time.setFont(Font.font(10.5));
        time.setStyle("-fx-text-fill:#93A1AF;");

        text.getChildren().addAll(titleRow, body, time);
        card.getChildren().addAll(accent, text);

        card.setOnMouseClicked(event -> {
            NotificationCenter.markRead(item.key());
            renderNotifications();
            updateUnreadLabel();
        });

        return card;
    }

    private void updateUnreadLabel() {
        if (unreadLabel == null) {
            return;
        }

        long count = NotificationCenter.unreadCount();
        unreadLabel.setText(
            count == 0
                ? "No unread notifications"
                : count + (count == 1
                    ? " unread notification"
                    : " unread notifications")
        );
    }
}
