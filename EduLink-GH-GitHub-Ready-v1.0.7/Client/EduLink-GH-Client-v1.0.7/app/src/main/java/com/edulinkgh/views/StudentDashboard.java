package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.*;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.net.http.HttpResponse;
import java.util.*;

public class StudentDashboard {

    private final AppShell shell;
    private final Map<Long, Integer> ratings = new HashMap<>();
    private final Map<Long, Boolean> rated   = new HashMap<>();

    // Live data from API
    private List<String> sessions  = new ArrayList<>();
    private List<String> teachers  = new ArrayList<>();
    private VBox welcomeBanner;

    public StudentDashboard(AppShell shell) { this.shell = shell; }

    public ScrollPane getView() {
        StackPane overlay = new StackPane();
        VBox content = new VBox(20);
        content.setPadding(new Insets(20,20,100,20));

        // Quick-access row
        HBox quickRow = new HBox(10);
        quickRow.setAlignment(Pos.CENTER_RIGHT);
        ProfileShortcutButton profileBtn =
            new ProfileShortcutButton(
                ApiClient.getCurrentUserName(),
                AppColors.SKY,
                () -> MainApp.setScene(
                    new ProfileOverviewPage()
                        .getView(
                            "student",
                            MainApp.backAction()
                        )
                )
            );

        Button histBtn = UIFactory.ghostBtn("Payments", AppColors.GOLD);
        histBtn.setOnAction(e -> MainApp.setScene(
            new PaymentHistoryPage().getView("student", MainApp.backAction())));

        Button matchBtn = UIFactory.ghostBtn("Smart Match", AppColors.GREEN);
        matchBtn.setOnAction(e -> shell.navigateTo("match"));

        quickRow.getChildren().addAll(
            histBtn,
            matchBtn,
            profileBtn
        );

        welcomeBanner = buildWelcomeBanner();
        content.getChildren().addAll(quickRow, welcomeBanner);

        // Skeleton while loading
        VBox skeleton = SkeletonLoader.dashboardSkeleton();
        content.getChildren().add(skeleton);

        overlay.getChildren().add(content);

        ScrollPane sp = new ScrollPane();
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:"+AppColors.BG+";-fx-background:"+AppColors.BG+";");
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setContent(overlay);

        // Load data from backend
        loadData(content, skeleton, overlay);

        return sp;
    }

    private void loadData(VBox content, VBox skeleton, StackPane overlay) {
        new Thread(() -> {
            try {
                // Load sessions and teachers in parallel
                HttpResponse<String> sessResp    = ApiClient.get("/sessions/my/student");
                HttpResponse<String> teacherResp = ApiClient.getPublic("/teachers");

                Platform.runLater(() -> {
                    content.getChildren().remove(skeleton);

                    if (ApiClient.isSuccess(sessResp)) {
                        sessions = JsonParser.parseArray(sessResp.body());
                    }
                    if (ApiClient.isSuccess(teacherResp)) {
                        teachers = JsonParser.parseArray(teacherResp.body());
                    }

                    refreshWelcomeBanner(content);

                    // Live session alert
                    sessions.stream()
                        .filter(s -> "LIVE".equals(JsonParser.getString(s, "status")))
                        .findFirst()
                        .ifPresent(s -> content.getChildren().add(buildLiveAlert(s, overlay)));

                    content.getChildren().add(buildLearningInsights());
                    content.getChildren().add(buildSessionsSection(overlay));
                    content.getChildren().add(buildRateTeachersSection(overlay));
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    content.getChildren().remove(skeleton);
                    AlertUtil.showInline(overlay,
                        "Could not load data. Is the backend running?", AlertUtil.Type.ERROR);
                    // Fall back to offline sections
                    content.getChildren().addAll(
                        buildSessionsSection(overlay),
                        buildRateTeachersSection(overlay));
                });
            }
        }).start();
    }

    // ── Welcome banner ─────────────────────────────────────────────────────
    private VBox buildWelcomeBanner() {
        String name = ApiClient.getCurrentUserName();
        String firstName = name != null && name.contains(" ")
            ? name.substring(0, name.indexOf(" ")) : (name != null ? name : "Student");

        VBox banner = new VBox(0);
        banner.setPadding(new Insets(28,32,28,32));
        Stop[] stops={new Stop(0,Color.web(AppColors.NAVY)),new Stop(1,Color.web("#1a2d6b"))};
        banner.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0,0,1,1,true,CycleMethod.NO_CYCLE,stops), new CornerRadii(20), Insets.EMPTY)));

        Label greeting = new Label("GOOD DAY");
        greeting.setFont(Font.font("Georgia",13));
        greeting.setStyle("-fx-text-fill:"+AppColors.GOLD+";");

        Label nameLabel = new Label("Welcome back, " + firstName + "! 🎒");
        nameLabel.setFont(Font.font("Georgia",FontWeight.BOLD,24));
        nameLabel.setStyle("-fx-text-fill:white;");

        Label classes = new Label("Ready to learn something new today?");
        classes.setFont(Font.font(13));
        classes.setStyle("-fx-text-fill:#9BAAC7;");

        HBox statsRow = new HBox(12);
        statsRow.setPadding(new Insets(16,0,0,0));
        statsRow.getChildren().addAll(
            buildStatChip(String.valueOf(sessions.size()), "My Sessions", "white"),
            buildStatChip(String.valueOf(countSubjects()), "Subjects", AppColors.GOLD),
            buildStatChip(String.valueOf(teachers.size()), "Tutors", "#7FE0AC")
        );
        VBox.setMargin(nameLabel, new Insets(6,0,4,0));
        banner.getChildren().addAll(greeting, nameLabel, classes, statsRow);
        return banner;
    }

    private VBox buildStatChip(String value, String label, String valueColor) {
        VBox chip = new VBox(2);
        chip.setAlignment(Pos.CENTER);
        chip.setPadding(new Insets(10,18,10,18));
        chip.setStyle("-fx-background-color:rgba(255,255,255,0.12);-fx-background-radius:12;");
        Label v = new Label(value);
        v.setFont(Font.font("System",FontWeight.BOLD,20));
        v.setStyle("-fx-text-fill:"+valueColor+";");
        Label l = new Label(label);
        l.setFont(Font.font(11));
        l.setStyle("-fx-text-fill:#9BAAC7;");
        chip.getChildren().addAll(v, l);
        return chip;
    }

    private void refreshWelcomeBanner(VBox content) {
        int index = content.getChildren().indexOf(welcomeBanner);
        if (index >= 0) {
            VBox updated = buildWelcomeBanner();
            content.getChildren().set(index, updated);
            welcomeBanner = updated;
        }
    }

    private long countSubjects() {
        return sessions.stream()
            .map(session -> JsonParser.getString(session, "subject"))
            .filter(subject -> subject != null && !subject.isBlank())
            .map(String::toLowerCase)
            .distinct()
            .count();
    }

    private VBox buildLearningInsights() {
        VBox section = new VBox(12);
        section.getChildren().add(
            UIFactory.heading("Learning Overview", 16)
        );

        long completed = sessions.stream()
            .filter(session -> "COMPLETED".equalsIgnoreCase(
                JsonParser.getString(session, "status")
            ))
            .count();

        long upcoming = sessions.stream()
            .filter(session -> "UPCOMING".equalsIgnoreCase(
                JsonParser.getString(session, "status")
            ))
            .count();

        long live = sessions.stream()
            .filter(session -> "LIVE".equalsIgnoreCase(
                JsonParser.getString(session, "status")
            ))
            .count();

        long totalMinutes = sessions.stream()
            .mapToLong(session -> JsonParser.getLong(
                session,
                "durationMinutes"
            ))
            .sum();

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);

        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(25);
        grid.getColumnConstraints().addAll(
            column,
            column,
            column,
            column
        );

        grid.add(buildInsightTile(
            String.valueOf(upcoming),
            "Upcoming",
            AppColors.SKY
        ), 0, 0);
        grid.add(buildInsightTile(
            String.valueOf(live),
            "Live now",
            AppColors.CORAL
        ), 1, 0);
        grid.add(buildInsightTile(
            String.valueOf(completed),
            "Completed",
            AppColors.GREEN
        ), 2, 0);
        grid.add(buildInsightTile(
            String.format("%.1f", totalMinutes / 60.0),
            "Learning hours",
            AppColors.GOLD
        ), 3, 0);

        section.getChildren().add(grid);
        return section;
    }

    private VBox buildInsightTile(
        String value,
        String label,
        String accent
    ) {
        VBox tile = new VBox(4);
        tile.setAlignment(Pos.CENTER_LEFT);
        tile.setPadding(new Insets(16));
        tile.setMaxWidth(Double.MAX_VALUE);
        tile.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:14;" +
            "-fx-border-color:#E6ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:14;"
        );
        tile.getChildren().addAll(
            UIFactory.boldLabel(value, accent, 20),
            UIFactory.subLabel(label, "#718096", 11)
        );
        return tile;
    }

    // ── Live alert ─────────────────────────────────────────────────────────
    private HBox buildLiveAlert(String sessionJson, StackPane overlay) {
        String subject    = JsonParser.getString(sessionJson, "subject");
        String teacher    = JsonParser.getString(
            JsonParser.getString(sessionJson, "teacher"), "fullName");
        long   enrolled   = JsonParser.getLong(sessionJson, "enrolledCount");
        long   sessionId  = JsonParser.getLong(sessionJson, "id");

        HBox box = new HBox(12);
        box.setPadding(new Insets(14,20,14,20));
        box.setAlignment(Pos.CENTER_LEFT);
        box.setStyle("-fx-background-color:rgba(232,83,58,0.08);" +
            "-fx-border-color:rgba(232,83,58,0.35);-fx-border-width:1.5;" +
            "-fx-border-radius:16;-fx-background-radius:16;");

        StackPane dot = new StackPane();
        Circle inner = new Circle(5, Color.web(AppColors.CORAL));
        Circle outer = new Circle(9, Color.web(AppColors.CORAL+"44"));
        dot.getChildren().addAll(outer, inner);
        ScaleTransition pulse = new ScaleTransition(Duration.millis(900), outer);
        pulse.setFromX(1); pulse.setToX(1.6); pulse.setFromY(1); pulse.setToY(1.6);
        pulse.setAutoReverse(true); pulse.setCycleCount(Animation.INDEFINITE); pulse.play();

        VBox textBox = new VBox(3); HBox.setHgrow(textBox, Priority.ALWAYS);
        textBox.getChildren().addAll(
            UIFactory.boldLabel(subject + " is LIVE now!", AppColors.NAVY, 14),
            UIFactory.subLabel("with " + teacher + " · " + enrolled + " students joined", "#666666", 12)
        );

        Button join = UIFactory.smallBtn("Join Now →", AppColors.CORAL, "white");
        join.setOnAction(e -> {
            // Get meeting link from session
            String link = JsonParser.getString(sessionJson, "meetingLink");
            AlertUtil.showInline(overlay, "Joining: " + link, AlertUtil.Type.INFO);
        });
        box.getChildren().addAll(dot, textBox, join);
        return box;
    }

    // ── Sessions section ───────────────────────────────────────────────────
    private VBox buildSessionsSection(StackPane overlay) {
        VBox section = new VBox(12);
        section.getChildren().add(UIFactory.heading("My Enrolled Sessions", 16));

        if (sessions.isEmpty()) {
            section.getChildren().add(buildEmptyState(
                "No sessions yet", "Browse teachers and book a session to get started.", "📚"));
        } else {
            for (String s : sessions) {
                section.getChildren().add(buildSessionCard(s, overlay));
            }
        }
        return section;
    }

    private HBox buildSessionCard(String s, StackPane overlay) {
        String subject   = JsonParser.getString(s, "subject");
        String status    = JsonParser.getString(s, "status");
        String scheduled = JsonParser.getString(s, "scheduledAt");
        long   enrolled  = JsonParser.getLong(s, "enrolledCount");
        long   sessionId = JsonParser.getLong(s, "id");
        double fee       = JsonParser.getDouble(s, "feeGhc");

        // Format date nicely
        String dateDisplay = scheduled.length() > 10 ? scheduled.substring(0,10) : scheduled;

        HBox card = new HBox(14);
        card.setPadding(new Insets(16,20,16,20));
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color:white;-fx-background-radius:16;" +
            "-fx-border-color:#F0F0F0;-fx-border-width:1;-fx-border-radius:16;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.06),16,0,0,3);-fx-cursor:hand;");

        StackPane iconBox = new StackPane();
        iconBox.setMinSize(44,44); iconBox.setMaxSize(44,44);
        iconBox.setStyle("-fx-background-color:"+AppColors.GREEN+"22;-fx-background-radius:12;");
        Label icon = new Label("📡"); icon.setFont(Font.font(20));
        iconBox.getChildren().add(icon);

        VBox textCol = new VBox(4); HBox.setHgrow(textCol, Priority.ALWAYS);
        textCol.getChildren().addAll(
            UIFactory.boldLabel(subject, AppColors.NAVY, 14),
            UIFactory.subLabel(dateDisplay + " · " + enrolled + " students · GHC " + fee, "#888888", 11)
        );

        String badgeColor = "LIVE".equals(status) ? AppColors.CORAL
            : "COMPLETED".equals(status) ? AppColors.GREEN : AppColors.SKY;
        String badgeText = "LIVE".equals(status) ? "🔴 LIVE"
            : "COMPLETED".equals(status) ? "✓ Done" : "Upcoming";

        card.getChildren().addAll(iconBox, textCol, UIFactory.badge(badgeText, badgeColor));
        card.setOnMouseClicked(e -> {
            // Navigate to session detail
            AlertUtil.showInline(overlay, "Opening " + subject + " session...", AlertUtil.Type.INFO);
        });
        return card;
    }

    // ── Rate teachers ──────────────────────────────────────────────────────
    private VBox buildRateTeachersSection(StackPane overlay) {
        VBox section = new VBox(10);
        section.getChildren().add(
            UIFactory.heading("Rate Your Teachers", 16)
        );

        Set<Long> completedTeacherIds = new HashSet<>();

        for (String session : sessions) {
            if (!"COMPLETED".equalsIgnoreCase(
                JsonParser.getString(session, "status")
            )) {
                continue;
            }

            String teacherJson = JsonParser.getString(
                session,
                "teacher"
            );
            long teacherId = JsonParser.getLong(
                teacherJson,
                "id"
            );

            if (teacherId > 0) {
                completedTeacherIds.add(teacherId);
            }
        }

        List<String> eligibleTeachers = teachers.stream()
            .filter(teacher -> completedTeacherIds.contains(
                JsonParser.getLong(teacher, "id")
            ))
            .toList();

        if (eligibleTeachers.isEmpty()) {
            section.getChildren().add(
                buildEmptyState(
                    "Ratings unlock after a completed lesson",
                    "After your tutor ends a session, the tutor will appear here for rating.",
                    "⭐"
                )
            );
            return section;
        }

        for (String teacher : eligibleTeachers) {
            section.getChildren().add(
                buildRateCard(teacher, overlay)
            );
        }

        return section;
    }

    private HBox buildRateCard(String t, StackPane overlay) {
        long   id      = JsonParser.getLong(t, "id");
        String name    = JsonParser.getString(t, "fullName");
        String subject = JsonParser.getString(t, "subject");
        String initials = name.length() >= 2
            ? String.valueOf(name.charAt(0)) + name.charAt(name.indexOf(" ")+1 < name.length() ? name.indexOf(" ")+1 : 0)
            : name.substring(0,1);

        HBox card = new HBox(14);
        card.setPadding(new Insets(14,18,14,18));
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color:white;-fx-background-radius:16;" +
            "-fx-border-color:#F0F0F0;-fx-border-width:1;-fx-border-radius:16;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.06),16,0,0,3);");

        StackPane av = UIFactory.avatar(initials, AppColors.GREEN, 42);

        VBox textCol = new VBox(2); HBox.setHgrow(textCol, Priority.ALWAYS);
        textCol.getChildren().addAll(
            UIFactory.boldLabel(name, AppColors.NAVY, 13),
            UIFactory.subLabel(subject, "#888888", 11)
        );

        HBox starRow = new HBox(4); starRow.setPadding(new Insets(6,0,0,0));
        Label[] starLabels = new Label[5];
        for (int i = 1; i <= 5; i++) {
            final int idx = i;
            Label star = new Label("★"); star.setFont(Font.font(20));
            star.setStyle("-fx-text-fill:#DDDDDD;-fx-cursor:hand;");
            star.setOnMouseEntered(e -> {
                for (int j=0;j<5;j++)
                    starLabels[j].setStyle("-fx-text-fill:"+(j<idx?AppColors.GOLD:"#DDDDDD")+";-fx-cursor:hand;");
            });
            star.setOnMouseExited(e -> {
                int cur = ratings.getOrDefault(id, 0);
                for (int j=0;j<5;j++)
                    starLabels[j].setStyle("-fx-text-fill:"+(j<cur?AppColors.GOLD:"#DDDDDD")+";-fx-cursor:hand;");
            });
            star.setOnMouseClicked(e -> {
                ratings.put(id, idx);
                for (int j=0;j<5;j++)
                    starLabels[j].setStyle("-fx-text-fill:"+(j<idx?AppColors.GOLD:"#DDDDDD")+";-fx-cursor:hand;");
            });
            starLabels[i-1] = star;
            starRow.getChildren().add(star);
        }
        textCol.getChildren().add(starRow);

        Button submit = UIFactory.smallBtn("Submit", AppColors.GOLD, "white");
        submit.setDisable(true);

        for (Label starLabel : starLabels) {
            starLabel.setOnMouseClicked(event -> {
                int selected = starRow.getChildren().indexOf(starLabel) + 1;
                ratings.put(id, selected);
                submit.setDisable(false);

                for (int index = 0; index < 5; index++) {
                    starLabels[index].setStyle(
                        "-fx-text-fill:" +
                        (index < selected ? AppColors.GOLD : "#DDDDDD") +
                        ";-fx-cursor:hand;"
                    );
                }
            });
        }

        submit.setOnAction(e -> {
            if (!ratings.containsKey(id)) {
                AlertUtil.showInline(overlay,"Please select a star rating first.",AlertUtil.Type.WARNING);
                return;
            }
            if (rated.getOrDefault(id, false)) return;

            submit.setText("...");
            submit.setDisable(true);

            int stars = ratings.get(id);
            String json = "{\"stars\":" + stars + ",\"comment\":\"\"}";

            new Thread(() -> {
                try {
                    HttpResponse<String> resp = ApiClient.post("/teachers/" + id + "/rate", json);
                    Platform.runLater(() -> {
                        if (ApiClient.isSuccess(resp)) {
                            rated.put(id, true);
                            submit.setText("Rated ✓");
                            submit.setStyle(submit.getStyle().replace(AppColors.GOLD, AppColors.GREEN));
                            submit.setDisable(true);
                            NotificationCenter.addEvent(
                                "rating-" + id,
                                "Rating submitted",
                                "You rated " + name + " " + stars + " out of 5 stars.",
                                AppColors.GOLD
                            );
                            AlertUtil.showInline(overlay, "Thanks for rating " + name + "!", AlertUtil.Type.SUCCESS);
                        } else {
                            submit.setText("Submit");
                            submit.setDisable(false);
                            AlertUtil.showInline(overlay, JsonParser.getError(resp.body()), AlertUtil.Type.ERROR);
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        submit.setText("Submit");
                        submit.setDisable(false);
                        AlertUtil.showInline(overlay, "Could not submit rating.", AlertUtil.Type.ERROR);
                    });
                }
            }).start();
        });

        card.getChildren().addAll(av, textCol, submit);
        return card;
    }

    private VBox buildEmptyState(String title, String sub, String icon) {
        VBox box = new VBox(10); box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(36,0,36,0));
        box.setStyle("-fx-background-color:white;-fx-background-radius:16;");
        Label iconLbl = new Label(icon); iconLbl.setFont(Font.font(40));
        box.getChildren().addAll(iconLbl,
            UIFactory.boldLabel(title, AppColors.NAVY, 16),
            UIFactory.subLabel(sub, "#AAAAAA", 13));
        return box;
    }
}
