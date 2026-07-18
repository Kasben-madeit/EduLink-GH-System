package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.AcademicOptions;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.FormSubmitUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.SkeletonLoader;
import com.edulinkgh.utils.UIFactory;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A rule-based tutor recommendation screen for the school project.
 * It ranks existing tutors using subject, level, verification, ratings,
 * reviews and teaching experience.
 */
public class SmartMatchPage {

    private final AppShell shell;
    private final ComboBox<String> subjectBox = new ComboBox<>();
    private final ComboBox<String> levelBox = new ComboBox<>();
    private final ComboBox<String> goalBox = new ComboBox<>();
    private final ComboBox<String> ratingBox = new ComboBox<>();
    private final ComboBox<String> timeBox = new ComboBox<>();
    private final ComboBox<String> budgetBox = new ComboBox<>();

    public SmartMatchPage(AppShell shell) {
        this.shell = shell;
    }

    public ScrollPane getView() {
        StackPane overlay = new StackPane();

        VBox content = new VBox(20);
        content.setPadding(new Insets(22, 24, 100, 24));
        content.setMaxWidth(1100);

        content.getChildren().addAll(
            buildHero(),
            buildPreferenceCard(overlay),
            buildHowItWorks()
        );

        StackPane shellPane = new StackPane(content);
        shellPane.setAlignment(Pos.TOP_CENTER);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(
            ScrollPane.ScrollBarPolicy.NEVER
        );
        scrollPane.setStyle(
            "-fx-background-color:" + AppColors.BG + ";" +
            "-fx-background:" + AppColors.BG + ";"
        );

        overlay.getChildren().add(shellPane);
        scrollPane.setContent(overlay);
        return scrollPane;
    }

    private VBox buildHero() {
        VBox hero = new VBox(8);
        hero.setPadding(new Insets(28, 30, 28, 30));
        hero.setStyle(
            "-fx-background-color:" + AppColors.NAVY + ";" +
            "-fx-background-radius:22;" +
            "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.16),20,0,0,5);"
        );

        Label eyebrow = new Label("SMART TUTOR MATCH");
        eyebrow.setFont(
            Font.font("System", FontWeight.BOLD, 11)
        );
        eyebrow.setStyle(
            "-fx-text-fill:" + AppColors.GOLD + ";"
        );

        Label title = new Label(
            "Find the tutor who fits how you learn"
        );
        title.setFont(
            Font.font("Georgia", FontWeight.BOLD, 24)
        );
        title.setStyle("-fx-text-fill:white;");
        title.setWrapText(true);

        Label subtitle = new Label(
            "EduLink GH compares subject, level, budget, preferred time, " +
            "verification, ratings and experience to recommend suitable tutors."
        );
        subtitle.setStyle(
            "-fx-text-fill:#B8C7D8;" +
            "-fx-font-size:13px;"
        );
        subtitle.setWrapText(true);

        HBox badges = new HBox(8);
        badges.setPadding(new Insets(8, 0, 0, 0));
        badges.getChildren().addAll(
            buildHeroBadge("Primary"),
            buildHeroBadge("JHS / BECE"),
            buildHeroBadge("SHS / WASSCE"),
            buildHeroBadge("University")
        );

        hero.getChildren().addAll(
            eyebrow,
            title,
            subtitle,
            badges
        );
        return hero;
    }

    private Label buildHeroBadge(String text) {
        Label badge = new Label(text);
        badge.setPadding(new Insets(5, 10, 5, 10));
        badge.setStyle(
            "-fx-background-color:rgba(255,255,255,0.11);" +
            "-fx-text-fill:white;" +
            "-fx-background-radius:12;" +
            "-fx-font-size:11px;"
        );
        return badge;
    }

    private VBox buildPreferenceCard(StackPane overlay) {
        VBox card = new VBox(16);
        card.setPadding(new Insets(22));
        card.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:18;" +
            "-fx-border-color:#E5ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:18;" +
            "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.07),18,0,0,4);"
        );

        Label title = UIFactory.heading(
            "Tell us what you need",
            18
        );
        Label subtitle = UIFactory.subLabel(
            "The recommendation is rule-based and easy to explain during your project presentation.",
            "#718096",
            12
        );
        subtitle.setWrapText(true);

        configureSelectors();

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);

        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(50);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(50);
        grid.getColumnConstraints().addAll(left, right);

        grid.add(buildSelector("Subject", subjectBox), 0, 0);
        grid.add(buildSelector("School level", levelBox), 1, 0);
        grid.add(buildSelector("Learning goal", goalBox), 0, 1);
        grid.add(buildSelector("Minimum rating", ratingBox), 1, 1);
        grid.add(buildSelector("Preferred time", timeBox), 0, 2);
        grid.add(buildSelector("Session budget", budgetBox), 1, 2);

        Button matchButton = UIFactory.primaryBtn(
            "Find My Best Matches",
            AppColors.GREEN,
            "white"
        );

        VBox results = new VBox(12);
        results.setMaxWidth(Double.MAX_VALUE);

        matchButton.setOnAction(event ->
            loadMatches(results, matchButton, overlay)
        );

        FormSubmitUtil.bind(
            card,
            matchButton
        );

        card.getChildren().addAll(
            title,
            subtitle,
            grid,
            matchButton,
            results
        );

        return card;
    }

    private void configureSelectors() {
        if (subjectBox.getItems().isEmpty()) {
            subjectBox.getItems().addAll(
                AcademicOptions.TUTOR_SUBJECTS
            );
            subjectBox.setValue("Mathematics");
        }

        if (levelBox.getItems().isEmpty()) {
            levelBox.getItems().addAll(
                "Primary",
                "JHS",
                "SHS",
                "University",
                "All Levels"
            );
            levelBox.setValue("JHS");
        }

        if (goalBox.getItems().isEmpty()) {
            goalBox.getItems().addAll(
                "General improvement",
                "Homework support",
                "BECE preparation",
                "WASSCE preparation",
                "University course support",
                "Assignment and project support",
                "Remedial lessons"
            );
            goalBox.setValue("General improvement");

            goalBox.valueProperty().addListener(
                (observable, oldValue, value) -> {
                    if ("BECE preparation".equals(value)) {
                        levelBox.setValue("JHS");
                    } else if ("WASSCE preparation".equals(value)) {
                        levelBox.setValue("SHS");
                    } else if (
                        "University course support".equals(value) ||
                        "Assignment and project support".equals(value)
                    ) {
                        levelBox.setValue("University");
                    }
                }
            );
        }

        if (ratingBox.getItems().isEmpty()) {
            ratingBox.getItems().addAll(
                "Any rating",
                "3.0+",
                "4.0+",
                "4.5+"
            );
            ratingBox.setValue("Any rating");
        }

        if (timeBox.getItems().isEmpty()) {
            timeBox.getItems().addAll(
                "Any time",
                "Morning (before 12pm)",
                "Afternoon (12pm–5pm)",
                "Evening (after 5pm)"
            );
            timeBox.setValue("Any time");
        }

        if (budgetBox.getItems().isEmpty()) {
            budgetBox.getItems().addAll(
                "Any budget",
                "Up to GHC 35",
                "Up to GHC 40",
                "Up to GHC 50"
            );
            budgetBox.setValue("Any budget");
        }

        for (ComboBox<String> box : List.of(
            subjectBox,
            levelBox,
            goalBox,
            ratingBox,
            timeBox,
            budgetBox
        )) {
            box.setMaxWidth(Double.MAX_VALUE);
        }
    }

    private VBox buildSelector(
        String labelText,
        ComboBox<String> box
    ) {
        VBox container = new VBox(6);
        container.setMaxWidth(Double.MAX_VALUE);

        Label label = UIFactory.boldLabel(
            labelText,
            AppColors.NAVY,
            12
        );
        container.getChildren().addAll(label, box);
        return container;
    }

    private void loadMatches(
        VBox results,
        Button matchButton,
        StackPane overlay
    ) {
        results.getChildren().clear();
        VBox skeleton = SkeletonLoader.dashboardSkeleton();
        results.getChildren().add(skeleton);

        matchButton.setDisable(true);
        matchButton.setText("Matching tutors...");

        Thread thread = new Thread(() -> {
            try {
                String recommendationPath =
                    "/teachers/recommendations" +
                    "?subject=" + encode(subjectBox.getValue()) +
                    "&level=" + encode(levelBox.getValue()) +
                    "&minRating=" + parseMinimumRating() +
                    "&goal=" + encode(goalBox.getValue()) +
                    "&preferredTime=" + encode(timeBox.getValue()) +
                    "&maxFee=" + parseMaximumFee();

                HttpResponse<String> response =
                    ApiClient.getPublic(recommendationPath);

                Platform.runLater(() -> {
                    matchButton.setDisable(false);
                    matchButton.setText("Find My Best Matches");
                    results.getChildren().clear();

                    if (!ApiClient.isSuccess(response)) {
                        showNoResults(
                            results,
                            "Teachers could not be loaded right now."
                        );
                        return;
                    }

                    List<String> teachers =
                        JsonParser.parseArray(response.body());

                    List<TutorMatch> matches = new ArrayList<>();
                    for (String teacher : teachers) {
                        int score = (int) JsonParser.getLong(
                            teacher,
                            "matchScore"
                        );
                        String reason = safe(
                            JsonParser.getString(
                                teacher,
                                "matchReason"
                            )
                        );

                        // Compatibility fallback for an older backend.
                        if (score <= 0) {
                            TutorMatch fallback = scoreTeacher(teacher);
                            if (fallback != null) {
                                matches.add(fallback);
                            }
                        } else {
                            matches.add(
                                new TutorMatch(
                                    teacher,
                                    score,
                                    reason
                                )
                            );
                        }
                    }

                    matches.sort(
                        Comparator.comparingInt(TutorMatch::getScore)
                            .reversed()
                    );

                    if (matches.isEmpty()) {
                        showNoResults(
                            results,
                            "No tutors match these preferences yet. Try another subject or level."
                        );
                        return;
                    }

                    Label heading = UIFactory.heading(
                        "Your recommended tutors",
                        17
                    );
                    results.getChildren().add(heading);

                    matches.stream()
                        .limit(5)
                        .forEach(match ->
                            results.getChildren().add(
                                buildMatchCard(match)
                            )
                        );
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    matchButton.setDisable(false);
                    matchButton.setText("Find My Best Matches");
                    results.getChildren().clear();
                    showNoResults(
                        results,
                        "The backend could not be reached."
                    );
                    AlertUtil.showInline(
                        overlay,
                        "Start the backend and try Smart Match again.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    private TutorMatch scoreTeacher(String json) {
        String subject = safe(
            JsonParser.getString(json, "subject")
        );
        String level = safe(
            JsonParser.getString(json, "teachingLevel")
        );
        double rating =
            JsonParser.getDouble(json, "averageRating");
        long reviews =
            JsonParser.getLong(json, "reviewCount");
        long sessions =
            JsonParser.getLong(json, "sessionCount");
        boolean verified =
            JsonParser.getBoolean(json, "qualificationVerified");

        String wantedSubject = subjectBox.getValue();
        String wantedLevel = levelBox.getValue();
        double minimumRating = parseMinimumRating();

        boolean subjectMatch =
            subject.toLowerCase().contains(
                wantedSubject.toLowerCase()
            );

        boolean levelMatch =
            "All Levels".equals(wantedLevel) ||
            level.toLowerCase().contains(
                wantedLevel.toLowerCase()
            ) ||
            level.toLowerCase().contains("all");

        if (!subjectMatch || !levelMatch || rating < minimumRating) {
            return null;
        }

        int score = 40;
        score += 22;
        score += 12;
        score += verified ? 10 : 0;
        score += (int) Math.round(Math.min(10, rating * 2));
        score += (int) Math.min(3, reviews / 5);
        score += (int) Math.min(3, sessions / 5);
        score = Math.min(99, score);

        String reason = buildReason(
            verified,
            rating,
            sessions
        );

        return new TutorMatch(json, score, reason);
    }

    private double parseMinimumRating() {
        String value = ratingBox.getValue();
        if (value == null || value.startsWith("Any")) {
            return 0.0;
        }
        try {
            return Double.parseDouble(value.replace("+", ""));
        } catch (NumberFormatException ignored) {
            return 0.0;
        }
    }

    private double parseMaximumFee() {
        String value = budgetBox.getValue();
        if (value == null || value.startsWith("Any")) {
            return 0.0;
        }

        String digits = value.replaceAll("[^0-9.]", "");
        try {
            return Double.parseDouble(digits);
        } catch (NumberFormatException ignored) {
            return 0.0;
        }
    }

    private String buildReason(
        boolean verified,
        double rating,
        long sessions
    ) {
        List<String> reasons = new ArrayList<>();
        if (verified) {
            reasons.add("verified qualification");
        }
        if (rating >= 4.0) {
            reasons.add("strong student rating");
        }
        if (sessions >= 5) {
            reasons.add("teaching experience");
        }
        reasons.add(goalBox.getValue().toLowerCase());
        return String.join(" · ", reasons);
    }

    private VBox buildMatchCard(TutorMatch match) {
        String json = match.getJson();
        long id = JsonParser.getLong(json, "id");
        String name = safe(
            JsonParser.getString(json, "fullName")
        );
        String subject = safe(
            JsonParser.getString(json, "subject")
        );
        String level = safe(
            JsonParser.getString(json, "teachingLevel")
        );
        String qualification = safe(
            JsonParser.getString(json, "qualification")
        );
        double rating =
            JsonParser.getDouble(json, "averageRating");
        long reviews =
            JsonParser.getLong(json, "reviewCount");
        boolean verified =
            JsonParser.getBoolean(json, "qualificationVerified");
        double fromFee =
            JsonParser.getDouble(json, "fromFee");
        long availableSessions =
            JsonParser.getLong(json, "availableSessionCount");

        VBox card = new VBox(12);
        card.setPadding(new Insets(18));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:16;" +
            "-fx-border-color:#E5ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:16;"
        );

        HBox top = new HBox(12);
        top.setAlignment(Pos.CENTER_LEFT);

        String initials = initials(name);
        StackPane avatar = UIFactory.avatar(
            initials,
            AppColors.GREEN,
            48
        );

        VBox identity = new VBox(3);
        HBox.setHgrow(identity, Priority.ALWAYS);
        identity.getChildren().addAll(
            UIFactory.boldLabel(
                name.isBlank() ? "Tutor" : name,
                AppColors.NAVY,
                15
            ),
            UIFactory.subLabel(
                subject + (level.isBlank() ? "" : " · " + level),
                "#718096",
                12
            ),
            UIFactory.subLabel(
                "★ " + String.format("%.1f", rating) +
                "  ·  " + reviews + " reviews",
                AppColors.GOLD,
                12
            )
        );

        Label score = new Label(match.getScore() + "% match");
        score.setPadding(new Insets(6, 10, 6, 10));
        score.setStyle(
            "-fx-background-color:" + AppColors.MINT + ";" +
            "-fx-text-fill:" + AppColors.GREEN + ";" +
            "-fx-background-radius:12;" +
            "-fx-font-size:12px;" +
            "-fx-font-weight:bold;"
        );

        top.getChildren().addAll(
            avatar,
            identity,
            score
        );

        Label qualificationLabel = new Label(
            (verified ? "Verified · " : "") +
            (qualification.isBlank()
                ? "Qualification not listed"
                : qualification)
        );
        qualificationLabel.setWrapText(true);
        qualificationLabel.setStyle(
            "-fx-text-fill:#5F7387;" +
            "-fx-font-size:12px;"
        );

        Label availability = new Label(
            (fromFee > 0
                ? "Sessions from GHC " + String.format("%.2f", fromFee)
                : "Session fee available on booking") +
            (availableSessions > 0
                ? " · " + availableSessions + " available"
                : "")
        );
        availability.setWrapText(true);
        availability.setStyle(
            "-fx-text-fill:" + AppColors.GREEN + ";" +
            "-fx-font-size:11px;" +
            "-fx-font-weight:bold;"
        );

        Label reason = new Label(
            "Why matched: " + match.getReason()
        );
        reason.setWrapText(true);
        reason.setStyle(
            "-fx-text-fill:#718096;" +
            "-fx-font-size:11px;"
        );

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button browse = UIFactory.smallBtn(
            "View Sessions",
            AppColors.GREEN,
            "white"
        );
        browse.setOnAction(event ->
            MainApp.setScene(
                new BookSessionPage(
                    String.valueOf(id),
                    name,
                    subject,
                    qualification,
                    shell
                ).getView(
                    MainApp.backAction()
                )
            )
        );

        actions.getChildren().addAll(spacer, browse);
        card.getChildren().addAll(
            top,
            qualificationLabel,
            availability,
            reason,
            actions
        );
        return card;
    }

    private VBox buildHowItWorks() {
        VBox card = new VBox(8);
        card.setPadding(new Insets(18));
        card.setStyle(
            "-fx-background-color:" + AppColors.LIGHT_GOLD + ";" +
            "-fx-background-radius:16;"
        );

        Label title = UIFactory.boldLabel(
            "How Smart Match works",
            AppColors.NAVY,
            14
        );
        Label body = new Label(
            "This project uses an explainable scoring method rather than claiming a full AI model. " +
            "Verified qualifications, ratings, reviews, available session times and budget fit increase a tutor's score."
        );
        body.setWrapText(true);
        body.setStyle(
            "-fx-text-fill:#61758A;" +
            "-fx-font-size:12px;"
        );
        card.getChildren().addAll(title, body);
        return card;
    }

    private void showNoResults(
        VBox results,
        String message
    ) {
        VBox empty = new VBox(8);
        empty.setAlignment(Pos.CENTER);
        empty.setPadding(new Insets(28));
        empty.setStyle(
            "-fx-background-color:#F8FAFC;" +
            "-fx-background-radius:14;"
        );
        empty.getChildren().addAll(
            UIFactory.boldLabel(
                "No match available",
                AppColors.NAVY,
                15
            ),
            UIFactory.subLabel(
                message,
                "#718096",
                12
            )
        );
        results.getChildren().add(empty);
    }

    private String initials(String name) {
        if (name == null || name.isBlank()) {
            return "T";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (
            parts[0].substring(0, 1) +
            parts[parts.length - 1].substring(0, 1)
        ).toUpperCase();
    }

    private String encode(String value) {
        return URLEncoder.encode(
            value == null ? "" : value,
            StandardCharsets.UTF_8
        );
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private static final class TutorMatch {
        private final String json;
        private final int score;
        private final String reason;

        private TutorMatch(String json, int score, String reason) {
            this.json = json;
            this.score = score;
            this.reason = reason;
        }

        private String getJson() {
            return json;
        }

        private int getScore() {
            return score;
        }

        private String getReason() {
            return reason;
        }
    }
}
