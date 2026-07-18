package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.ProfessionalDialog;

import com.edulinkgh.utils.AcademicOptions;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.ProfileShortcutButton;
import com.edulinkgh.utils.SkeletonLoader;
import com.edulinkgh.utils.UIFactory;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.GridPane;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminDashboard {

    private final List<String> teachers =
        new ArrayList<>();

    private final List<String> students =
        new ArrayList<>();

    private final List<String> sessions =
        new ArrayList<>();

    private final List<String> ratings =
        new ArrayList<>();

    private final Map<String, Object> stats =
        new HashMap<>();

    private VBox content;
    private VBox tabContent;
    private StackPane overlay;
    private GridPane statsGrid;
    private Label pendingLabel;
    private String currentTab = "students";

    public ScrollPane getView() {
        overlay = new StackPane();
        content = new VBox(20);
        content.setPadding(
            new Insets(20, 20, 100, 20)
        );

        content.getChildren().add(buildHeader());

        VBox skeleton =
            SkeletonLoader.dashboardSkeleton();

        content.getChildren().add(skeleton);
        overlay.getChildren().add(content);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(
            ScrollPane.ScrollBarPolicy.NEVER
        );
        scrollPane.setStyle(
            "-fx-background-color:" + AppColors.BG + ";" +
            "-fx-background:" + AppColors.BG + ";"
        );
        scrollPane.setContent(overlay);

        loadInitialData(skeleton);
        return scrollPane;
    }

    private void loadInitialData(VBox skeleton) {
        Thread worker = new Thread(() -> {
            try {
                DataBundle bundle = fetchAllData();

                Platform.runLater(() -> {
                    applyBundle(bundle);
                    content.getChildren().remove(skeleton);
                    statsGrid = buildStatsGrid();
                    content.getChildren().addAll(
                        statsGrid,
                        buildTabSection()
                    );
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    content.getChildren().remove(skeleton);

                    AlertUtil.showInline(
                        overlay,
                        "Admin information could not be loaded. Please try again.",
                        AlertUtil.Type.ERROR
                    );

                    statsGrid = buildStatsGrid();
                    content.getChildren().addAll(
                        statsGrid,
                        buildTabSection()
                    );
                });
            }
        });

        worker.setDaemon(true);
        worker.start();
    }

    private DataBundle fetchAllData() throws Exception {
        HttpResponse<String> statsResponse =
            ApiClient.get("/admin/stats");

        HttpResponse<String> studentResponse =
            ApiClient.get("/admin/students");

        HttpResponse<String> teacherResponse =
            ApiClient.get("/admin/teachers");

        HttpResponse<String> sessionResponse =
            ApiClient.get("/admin/sessions");

        HttpResponse<String> ratingResponse =
            ApiClient.get("/admin/ratings");

        return new DataBundle(
            statsResponse,
            studentResponse,
            teacherResponse,
            sessionResponse,
            ratingResponse
        );
    }

    private void applyBundle(DataBundle bundle) {
        if (ApiClient.isSuccess(bundle.stats())) {
            parseStats(bundle.stats().body());
        }

        replaceList(
            students,
            bundle.students()
        );

        replaceList(
            teachers,
            bundle.teachers()
        );

        replaceList(
            sessions,
            bundle.sessions()
        );

        replaceList(
            ratings,
            bundle.ratings()
        );

        updatePendingLabel();
    }

    private void replaceList(
        List<String> destination,
        HttpResponse<String> response
    ) {
        destination.clear();

        if (ApiClient.isSuccess(response)) {
            destination.addAll(
                JsonParser.parseArray(response.body())
            );
        }
    }

    private void parseStats(String json) {
        stats.put(
            "totalStudents",
            JsonParser.getLong(json, "totalStudents")
        );
        stats.put(
            "totalTeachers",
            JsonParser.getLong(json, "totalTeachers")
        );
        stats.put(
            "totalSessions",
            JsonParser.getLong(json, "totalSessions")
        );
        stats.put(
            "totalRatings",
            JsonParser.getLong(json, "totalRatings")
        );
        stats.put(
            "totalRevenue",
            JsonParser.getDouble(json, "totalRevenue")
        );
        stats.put(
            "pendingVerif",
            JsonParser.getLong(
                json,
                "pendingVerifications"
            )
        );
    }

    private VBox buildHeader() {
        VBox card = new VBox(12);
        card.setPadding(new Insets(24, 28, 24, 28));

        Stop[] stops = {
            new Stop(0, Color.web(AppColors.NAVY)),
            new Stop(1, Color.web("#1A2D6B"))
        };

        card.setBackground(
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
                    new CornerRadii(20),
                    Insets.EMPTY
                )
            )
        );

        HBox top = new HBox(16);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox copy = new VBox(4);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Label caption =
            new Label("ADMIN CONTROL CENTER");

        caption.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                11
            )
        );
        caption.setStyle(
            "-fx-text-fill:" + AppColors.GOLD + ";"
        );

        Label title =
            new Label("EduLink GH Platform");

        title.setFont(
            Font.font(
                "Georgia",
                FontWeight.BOLD,
                22
            )
        );
        title.setStyle("-fx-text-fill:white;");

        pendingLabel = new Label(
            "Manage students, tutors, sessions and reviews."
        );
        pendingLabel.setFont(Font.font(12));
        pendingLabel.setStyle(
            "-fx-text-fill:#C2CFDD;"
        );

        copy.getChildren().addAll(
            caption,
            title,
            pendingLabel
        );

        Button addAccount = UIFactory.smallBtn(
            "+ Add Account",
            AppColors.GOLD,
            "white"
        );
        addAccount.setOnAction(
            event -> showAddAccountDialog()
        );

        ProfileShortcutButton profileButton =
            new ProfileShortcutButton(
                ApiClient.getCurrentUserName(),
                AppColors.GOLD,
                () -> MainApp.setScene(
                    new ProfileOverviewPage()
                        .getView(
                            "admin",
                            MainApp.backAction()
                        )
                )
            );

        HBox actions = new HBox(
            10,
            addAccount,
            profileButton
        );
        actions.setAlignment(Pos.CENTER_RIGHT);

        top.getChildren().addAll(copy, actions);

        Label privilegeNote = new Label(
            "Admin privileges: create accounts, verify tutors, suspend or delete users, cancel sessions and moderate reviews."
        );
        privilegeNote.setWrapText(true);
        privilegeNote.setStyle(
            "-fx-text-fill:#9BAAC7;" +
            "-fx-font-size:11px;"
        );

        card.getChildren().addAll(
            top,
            privilegeNote
        );

        return card;
    }

    private void updatePendingLabel() {
        if (pendingLabel == null) {
            return;
        }

        long pending = longStat("pendingVerif");

        pendingLabel.setText(
            pending > 0
                ? pending +
                  " tutor verification(s) waiting for approval."
                : "All tutor verifications are up to date."
        );

        pendingLabel.setStyle(
            "-fx-text-fill:" +
            (
                pending > 0
                    ? AppColors.GOLD
                    : "#C2CFDD"
            ) +
            ";"
        );
    }

    private GridPane buildStatsGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);

        ColumnConstraints first =
            new ColumnConstraints();

        ColumnConstraints second =
            new ColumnConstraints();

        first.setPercentWidth(50);
        second.setPercentWidth(50);

        grid.getColumnConstraints().addAll(
            first,
            second
        );

        renderStats(grid);
        return grid;
    }

    private void renderStats(GridPane grid) {
        grid.getChildren().clear();

        Object[][] items = {
            {
                "👩‍🎓",
                "Students",
                String.valueOf(longStat("totalStudents")),
                AppColors.NAVY
            },
            {
                "👨‍🏫",
                "Tutors",
                String.valueOf(longStat("totalTeachers")),
                AppColors.GREEN
            },
            {
                "⭐",
                "Reviews",
                String.valueOf(longStat("totalRatings")),
                AppColors.GOLD
            },
            {
                "📡",
                "Sessions",
                String.valueOf(longStat("totalSessions")),
                AppColors.SKY
            }
        };

        for (int index = 0; index < items.length; index++) {
            VBox tile = new VBox(4);
            tile.setPadding(new Insets(16));
            tile.setStyle(
                "-fx-background-color:white;" +
                "-fx-background-radius:16;" +
                "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.07),16,0,0,3);"
            );

            Label icon = new Label(
                (String) items[index][0]
            );
            icon.setFont(Font.font(26));

            tile.getChildren().addAll(
                icon,
                UIFactory.boldLabel(
                    (String) items[index][2],
                    (String) items[index][3],
                    20
                ),
                UIFactory.subLabel(
                    (String) items[index][1],
                    "#718096",
                    11
                )
            );

            grid.add(
                tile,
                index % 2,
                index / 2
            );
        }
    }

    private VBox buildTabSection() {
        VBox section = new VBox(0);

        HBox tabBar = new HBox(4);
        tabBar.setPadding(new Insets(4));
        tabBar.setStyle(
            "-fx-background-color:#F0F0F0;" +
            "-fx-background-radius:12;"
        );

        tabContent = new VBox(10);
        tabContent.setPadding(
            new Insets(12, 0, 0, 0)
        );

        String[][] tabs = {
            {"students", "Students"},
            {"teachers", "Tutors"},
            {"ratings", "Reviews"},
            {"sessions", "Sessions"},
            {"payments", "Payments"}
        };

        Button[] buttons =
            new Button[tabs.length];

        String selectedStyle =
            "-fx-background-color:white;" +
            "-fx-text-fill:" + AppColors.NAVY + ";" +
            "-fx-font-weight:bold;" +
            "-fx-background-radius:10;" +
            "-fx-font-size:12px;" +
            "-fx-cursor:hand;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.08),8,0,0,2);";

        String normalStyle =
            "-fx-background-color:transparent;" +
            "-fx-text-fill:#718096;" +
            "-fx-font-size:12px;" +
            "-fx-cursor:hand;" +
            "-fx-background-radius:10;";

        for (int index = 0; index < tabs.length; index++) {
            final int selectedIndex = index;

            Button button =
                new Button(tabs[index][1]);

            button.setMaxWidth(Double.MAX_VALUE);
            button.setPadding(
                new Insets(9, 4, 9, 4)
            );
            HBox.setHgrow(button, Priority.ALWAYS);

            button.setStyle(
                tabs[index][0].equals(currentTab)
                    ? selectedStyle
                    : normalStyle
            );

            button.setOnAction(event -> {
                for (Button tabButton : buttons) {
                    if (tabButton != null) {
                        tabButton.setStyle(normalStyle);
                    }
                }

                button.setStyle(selectedStyle);
                currentTab = tabs[selectedIndex][0];
                loadTab(currentTab);
            });

            buttons[index] = button;
            tabBar.getChildren().add(button);
        }

        loadTab(currentTab);
        section.getChildren().addAll(
            tabBar,
            tabContent
        );
        return section;
    }

    private void loadTab(String tab) {
        if (tabContent == null) {
            return;
        }

        tabContent.getChildren().clear();

        switch (tab) {
            case "students" -> loadStudentTab();
            case "teachers" -> loadTeacherTab();
            case "ratings" -> loadRatingTab();
            case "sessions" -> loadSessionTab();
            case "payments" -> loadPaymentTab();
            default -> loadStudentTab();
        }
    }

    private void loadStudentTab() {
        if (students.isEmpty()) {
            tabContent.getChildren().add(
                buildEmpty(
                    "No students registered yet",
                    "👩‍🎓"
                )
            );
            return;
        }

        for (String student : students) {
            tabContent.getChildren().add(
                buildStudentRow(student)
            );
        }
    }

    private void loadTeacherTab() {
        if (teachers.isEmpty()) {
            tabContent.getChildren().add(
                buildEmpty(
                    "No tutors registered yet",
                    "👨‍🏫"
                )
            );
            return;
        }

        for (String teacher : teachers) {
            tabContent.getChildren().add(
                buildTeacherRow(teacher)
            );
        }
    }

    private void loadRatingTab() {
        if (ratings.isEmpty()) {
            tabContent.getChildren().add(
                buildEmpty(
                    "No student reviews yet",
                    "⭐"
                )
            );
            return;
        }

        for (String rating : ratings) {
            tabContent.getChildren().add(
                buildRatingRow(rating)
            );
        }
    }

    private void loadSessionTab() {
        if (sessions.isEmpty()) {
            tabContent.getChildren().add(
                buildEmpty(
                    "No sessions scheduled yet",
                    "📡"
                )
            );
            return;
        }

        for (String session : sessions) {
            tabContent.getChildren().add(
                buildSessionRow(session)
            );
        }
    }

    private void loadPaymentTab() {
        if (teachers.isEmpty()) {
            tabContent.getChildren().add(
                buildEmpty(
                    "No payment information yet",
                    "💳"
                )
            );
            return;
        }

        for (String teacher : teachers) {
            tabContent.getChildren().add(
                buildPaymentRow(teacher)
            );
        }
    }

    private VBox buildStudentRow(String json) {
        long id = JsonParser.getLong(json, "id");
        String name =
            JsonParser.getString(json, "fullName");
        String email =
            JsonParser.getString(json, "email");
        String phone =
            JsonParser.getString(json, "phone");
        String school =
            JsonParser.getString(json, "schoolName");
        String level =
            JsonParser.getString(json, "schoolLevel");
        String status =
            JsonParser.getString(json, "status");

        boolean suspended =
            "SUSPENDED".equals(status);

        VBox card = standardCard();
        HBox main = new HBox(12);
        main.setAlignment(Pos.CENTER_LEFT);

        StackPane avatar = UIFactory.avatar(
            initials(name),
            suspended ? "#9AA8B6" : AppColors.NAVY,
            44
        );

        VBox details = new VBox(2);
        HBox.setHgrow(details, Priority.ALWAYS);

        HBox heading = new HBox(8);
        heading.setAlignment(Pos.CENTER_LEFT);

        Label nameLabel = UIFactory.boldLabel(
            name,
            AppColors.NAVY,
            14
        );
        HBox.setHgrow(nameLabel, Priority.ALWAYS);

        heading.getChildren().addAll(
            nameLabel,
            UIFactory.badge(
                suspended ? "Suspended" : "Active",
                suspended
                    ? AppColors.CORAL
                    : AppColors.GREEN
            )
        );

        String schoolText =
            safeJoin(school, level);

        details.getChildren().addAll(
            heading,
            UIFactory.subLabel(
                email + "  •  " + phone,
                "#718096",
                11
            ),
            UIFactory.subLabel(
                schoolText.isBlank()
                    ? "School details not provided"
                    : schoolText,
                "#8796A5",
                11
            )
        );

        main.getChildren().addAll(
            avatar,
            details
        );

        HBox actions = new HBox(8);

        Button statusButton =
            UIFactory.ghostBtn(
                suspended ? "Reactivate" : "Suspend",
                suspended
                    ? AppColors.GREEN
                    : AppColors.CORAL
            );

        statusButton.setOnAction(event -> {
            String path = suspended
                ? "/admin/users/" + id + "/reactivate"
                : "/admin/users/" + id + "/suspend";

            String message = suspended
                ? name + " has been reactivated."
                : name + " has been suspended.";

            runAdminPost(
                path,
                "{}",
                message,
                statusButton
            );
        });

        Button delete =
            UIFactory.ghostBtn(
                "Delete",
                AppColors.CORAL
            );

        delete.setOnAction(
            event -> confirmUserDeletion(
                id,
                name,
                "student"
            )
        );

        actions.getChildren().addAll(
            statusButton,
            delete
        );

        card.getChildren().addAll(
            main,
            actions
        );
        return card;
    }

    private VBox buildTeacherRow(String json) {
        long id = JsonParser.getLong(json, "id");
        String name =
            JsonParser.getString(json, "fullName");
        String email =
            JsonParser.getString(json, "email");
        String subject =
            JsonParser.getString(json, "subject");
        String level =
            JsonParser.getString(
                json,
                "teachingLevel"
            );
        String qualification =
            JsonParser.getString(
                json,
                "qualification"
            );
        double rating =
            JsonParser.getDouble(
                json,
                "averageRating"
            );
        long reviews =
            JsonParser.getLong(
                json,
                "reviewCount"
            );
        long sessionCount =
            JsonParser.getLong(
                json,
                "sessionCount"
            );
        boolean verified =
            JsonParser.getBoolean(
                json,
                "qualificationVerified"
            );
        String status =
            JsonParser.getString(json, "status");

        boolean suspended =
            "SUSPENDED".equals(status);

        VBox card = standardCard();

        HBox main = new HBox(12);
        main.setAlignment(Pos.CENTER_LEFT);

        StackPane avatar = UIFactory.avatar(
            initials(name),
            suspended
                ? "#9AA8B6"
                : AppColors.GREEN,
            44
        );

        VBox details = new VBox(2);
        HBox.setHgrow(details, Priority.ALWAYS);

        HBox heading = new HBox(8);
        heading.setAlignment(Pos.CENTER_LEFT);

        Label nameLabel = UIFactory.boldLabel(
            name,
            AppColors.NAVY,
            14
        );
        HBox.setHgrow(nameLabel, Priority.ALWAYS);

        String badgeText = suspended
            ? "Suspended"
            : verified
                ? "Verified"
                : "Pending";

        String badgeColor = suspended
            ? AppColors.CORAL
            : verified
                ? AppColors.GREEN
                : AppColors.GOLD;

        heading.getChildren().addAll(
            nameLabel,
            UIFactory.badge(
                badgeText,
                badgeColor
            )
        );

        HBox ratingLine = new HBox(4);
        ratingLine.setAlignment(Pos.CENTER_LEFT);
        ratingLine.getChildren().addAll(
            UIFactory.stars(rating),
            UIFactory.subLabel(
                String.format(
                    "%.1f (%d reviews)",
                    rating,
                    reviews
                ),
                "#718096",
                11
            )
        );

        details.getChildren().addAll(
            heading,
            UIFactory.subLabel(
                safeJoin(subject, level),
                "#718096",
                11
            ),
            UIFactory.subLabel(
                email,
                "#8796A5",
                11
            ),
            ratingLine
        );

        main.getChildren().addAll(
            avatar,
            details
        );

        HBox qualificationBox = new HBox(6);
        qualificationBox.setPadding(
            new Insets(7, 10, 7, 10)
        );
        qualificationBox.setStyle(
            "-fx-background-color:" +
            AppColors.MINT +
            ";" +
            "-fx-background-radius:8;"
        );

        qualificationBox.getChildren().add(
            UIFactory.boldLabel(
                qualification.isBlank()
                    ? "No qualification supplied"
                    : qualification +
                      "  •  " +
                      sessionCount +
                      " session(s)",
                AppColors.GREEN,
                11
            )
        );

        HBox actions = new HBox(8);

        if (!verified && !suspended) {
            Button verify =
                UIFactory.ghostBtn(
                    "Verify Tutor",
                    AppColors.GREEN
                );

            verify.setOnAction(
                event -> runAdminPost(
                    "/admin/teachers/" +
                    id +
                    "/verify",
                    "{}",
                    name + " has been verified.",
                    verify
                )
            );

            actions.getChildren().add(verify);
        }

        Button statusButton =
            UIFactory.ghostBtn(
                suspended ? "Reactivate" : "Suspend",
                suspended
                    ? AppColors.GREEN
                    : AppColors.CORAL
            );

        statusButton.setOnAction(event -> {
            String path = suspended
                ? "/admin/users/" + id + "/reactivate"
                : "/admin/users/" + id + "/suspend";

            String message = suspended
                ? name + " has been reactivated."
                : name + " has been suspended.";

            runAdminPost(
                path,
                "{}",
                message,
                statusButton
            );
        });

        Button delete =
            UIFactory.ghostBtn(
                "Delete Tutor",
                AppColors.CORAL
            );

        delete.setOnAction(
            event -> confirmUserDeletion(
                id,
                name,
                "tutor"
            )
        );

        actions.getChildren().addAll(
            statusButton,
            delete
        );

        card.getChildren().addAll(
            main,
            qualificationBox,
            actions
        );
        return card;
    }

    private VBox buildRatingRow(String json) {
        long id = JsonParser.getLong(json, "id");
        String student =
            JsonParser.getString(
                json,
                "studentName"
            );
        String teacher =
            JsonParser.getString(
                json,
                "teacherName"
            );
        int stars = (int) JsonParser.getLong(
            json,
            "stars"
        );
        String comment =
            JsonParser.getString(
                json,
                "comment"
            );
        String created =
            JsonParser.getString(
                json,
                "createdAt"
            );

        VBox card = standardCard();

        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox details = new VBox(3);
        HBox.setHgrow(details, Priority.ALWAYS);

        details.getChildren().addAll(
            UIFactory.boldLabel(
                student + " reviewed " + teacher,
                AppColors.NAVY,
                13
            ),
            UIFactory.subLabel(
                repeatStars(stars),
                AppColors.GOLD,
                14
            ),
            UIFactory.subLabel(
                comment.isBlank()
                    ? "No written comment"
                    : comment,
                "#61758A",
                11
            ),
            UIFactory.subLabel(
                formatDate(created),
                "#9AA8B6",
                10
            )
        );

        Button remove =
            UIFactory.ghostBtn(
                "Remove Review",
                AppColors.CORAL
            );

        remove.setOnAction(event -> {
            Alert confirmation =
                new Alert(
                    Alert.AlertType.CONFIRMATION
                );

            confirmation.setTitle("Remove review");
            confirmation.setHeaderText(
                "Remove this student review?"
            );
            confirmation.setContentText(
                "Use this only for spam, abuse or inappropriate content."
            );

            confirmation.showAndWait().ifPresent(
                result -> {
                    if (result == ButtonType.OK) {
                        runAdminDelete(
                            "/admin/ratings/" + id,
                            "The review was removed.",
                            remove
                        );
                    }
                }
            );
        });

        top.getChildren().addAll(
            details,
            remove
        );
        card.getChildren().add(top);
        return card;
    }

    private VBox buildSessionRow(String json) {
        long id = JsonParser.getLong(json, "id");
        String subject =
            JsonParser.getString(json, "subject");
        String status =
            JsonParser.getString(json, "status");
        String teacher =
            JsonParser.getString(json, "teacher");
        String date =
            JsonParser.getString(
                json,
                "scheduledAt"
            );
        long enrolled =
            JsonParser.getLong(
                json,
                "enrolledCount"
            );
        double fee =
            JsonParser.getDouble(json, "feeGhc");

        boolean finished =
            "COMPLETED".equals(status) ||
            "CANCELLED".equals(status);

        VBox card = standardCard();

        HBox main = new HBox(12);
        main.setAlignment(Pos.CENTER_LEFT);

        VBox details = new VBox(2);
        HBox.setHgrow(details, Priority.ALWAYS);

        details.getChildren().addAll(
            UIFactory.boldLabel(
                subject,
                AppColors.NAVY,
                14
            ),
            UIFactory.subLabel(
                teacher +
                "  •  " +
                formatDate(date),
                "#718096",
                11
            ),
            UIFactory.subLabel(
                enrolled +
                " enrolled  •  GHC " +
                String.format("%.0f", fee),
                "#8796A5",
                11
            )
        );

        main.getChildren().addAll(
            details,
            UIFactory.badge(
                status,
                "CANCELLED".equals(status)
                    ? AppColors.CORAL
                    : "COMPLETED".equals(status)
                        ? "#718096"
                        : AppColors.GREEN
            )
        );

        card.getChildren().add(main);

        if (!finished) {
            Button cancel =
                UIFactory.ghostBtn(
                    "Cancel Session",
                    AppColors.CORAL
                );

            cancel.setOnAction(
                event -> runAdminDelete(
                    "/admin/sessions/" + id,
                    subject + " was cancelled.",
                    cancel
                )
            );

            card.getChildren().add(cancel);
        }

        return card;
    }

    private HBox buildPaymentRow(String json) {
        long id = JsonParser.getLong(json, "id");
        String name =
            JsonParser.getString(json, "fullName");
        long sessionCount =
            JsonParser.getLong(
                json,
                "sessionCount"
            );
        double earned =
            JsonParser.getDouble(
                json,
                "totalEarnings"
            );

        HBox card = new HBox(12);
        card.setPadding(new Insets(14, 16, 14, 16));
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:16;" +
            "-fx-border-color:#E6ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:16;"
        );

        StackPane avatar =
            UIFactory.avatar(
                initials(name),
                AppColors.GREEN,
                40
            );

        VBox details = new VBox(2);
        HBox.setHgrow(details, Priority.ALWAYS);

        details.getChildren().addAll(
            UIFactory.boldLabel(
                name,
                AppColors.NAVY,
                13
            ),
            UIFactory.subLabel(
                sessionCount +
                " session(s)",
                "#718096",
                11
            )
        );

        VBox right = new VBox(6);
        right.setAlignment(Pos.CENTER_RIGHT);

        right.getChildren().add(
            UIFactory.boldLabel(
                "GHC " +
                String.format("%.0f", earned),
                AppColors.GREEN,
                15
            )
        );

        Button pay = UIFactory.smallBtn(
            "Record Payment",
            AppColors.GOLD,
            "white"
        );

        pay.setDisable(earned <= 0);

        pay.setOnAction(event -> {
            Alert confirmation =
                new Alert(
                    Alert.AlertType.CONFIRMATION
                );

            confirmation.setTitle("Tutor payment");
            confirmation.setHeaderText(
                "Record payment to " + name + "?"
            );
            confirmation.setContentText(
                "Amount: GHC " +
                String.format("%.0f", earned)
            );

            confirmation.showAndWait().ifPresent(
                result -> {
                    if (result == ButtonType.OK) {
                        String body =
                            "{\"amount\":" +
                            earned +
                            ",\"notes\":\"Admin payout to " +
                            JsonParser.escape(name) +
                            "\"}";

                        runAdminPost(
                            "/admin/teachers/" +
                            id +
                            "/pay",
                            body,
                            "Payment recorded for " +
                            name +
                            ".",
                            pay
                        );
                    }
                }
            );
        });

        right.getChildren().add(pay);

        card.getChildren().addAll(
            avatar,
            details,
            right
        );
        return card;
    }

    private VBox standardCard() {
        VBox card = new VBox(10);
        card.setPadding(new Insets(14, 16, 14, 16));
        card.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:16;" +
            "-fx-border-color:#E6ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:16;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),14,0,0,2);"
        );
        return card;
    }

    private void showAddAccountDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add account");
        dialog.setHeaderText(
            "Create a student or tutor account"
        );
        dialog.setResizable(true);

        ButtonType createType = new ButtonType(
            "Create Account",
            ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane()
            .getButtonTypes()
            .addAll(
                createType,
                ButtonType.CANCEL
            );

        dialog.getDialogPane().setMinWidth(580);
        dialog.getDialogPane().setPrefWidth(620);
        dialog.getDialogPane().setPrefHeight(610);

        Label validationLabel = new Label();
        validationLabel.setWrapText(true);
        validationLabel.setManaged(false);
        validationLabel.setVisible(false);
        validationLabel.setStyle(
            "-fx-text-fill:" + AppColors.CORAL + ";" +
            "-fx-font-weight:bold;" +
            "-fx-font-size:11px;" +
            "-fx-padding:0 0 4 0;"
        );

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.setPadding(new Insets(12));
        form.setPrefWidth(540);

        TextField fullName = new TextField();
        TextField email = new TextField();
        TextField phone = new TextField();
        PasswordField password =
            new PasswordField();

        ComboBox<String> role =
            new ComboBox<>();

        role.getItems().addAll(
            "Student",
            "Teacher"
        );
        role.setValue("Student");

        TextField schoolName =
            new TextField();

        ComboBox<String> schoolLevel =
            new ComboBox<>();

        schoolLevel.getItems().addAll(
            AcademicOptions.STUDENT_LEVELS
        );
        schoolLevel.setValue("JHS");

        ComboBox<String> subject =
            new ComboBox<>();

        subject.getItems().addAll(
            AcademicOptions.TUTOR_SUBJECTS
        );
        subject.setEditable(true);

        ComboBox<String> teachingLevel =
            new ComboBox<>();

        teachingLevel.getItems().addAll(
            AcademicOptions.TEACHING_LEVELS
        );
        teachingLevel.setValue("JHS");

        ComboBox<String> qualification =
            new ComboBox<>();

        qualification.getItems().addAll(
            AcademicOptions.QUALIFICATIONS
        );
        qualification.setPromptText(
            "Select highest qualification"
        );

        CheckBox approveTeacher =
            new CheckBox();

        approveTeacher.setSelected(false);

        Label approvalTitle = new Label(
            "Verify and activate tutor immediately"
        );
        approvalTitle.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                11
            )
        );
        approvalTitle.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );

        Label approvalHint = new Label(
            "Turn this on only after checking the tutor's details. " +
            "If it is off, the account remains pending verification."
        );
        approvalHint.setWrapText(true);
        approvalHint.setStyle(
            "-fx-text-fill:#718096;" +
            "-fx-font-size:10px;"
        );

        VBox approvalCopy = new VBox(
            2,
            approvalTitle,
            approvalHint
        );

        HBox approvalRow = new HBox(
            10,
            approveTeacher,
            approvalCopy
        );
        approvalRow.setAlignment(Pos.CENTER_LEFT);
        approvalRow.setPadding(
            new Insets(8, 10, 8, 10)
        );
        approvalRow.setStyle(
            "-fx-background-color:#F5F8FA;" +
            "-fx-background-radius:10;" +
            "-fx-border-color:#DCE5EE;" +
            "-fx-border-radius:10;"
        );

        fullName.setPromptText("Full name");
        email.setPromptText("name@example.com");
        phone.setPromptText("10-digit phone number");
        password.setPromptText(
            "Uppercase, number and symbol"
        );
        schoolName.setPromptText(
            "School name"
        );
        subject.setPromptText(
            "Select or type a subject / university course"
        );

        Label schoolNameLabel =
            fieldLabel("School name");

        Label schoolLevelLabel =
            fieldLabel("School level");

        Label subjectLabel =
            fieldLabel("Subject / university course");

        Label teachingLevelLabel =
            fieldLabel("Teaching level");

        Label qualificationLabel =
            fieldLabel("Highest qualification");

        form.add(fieldLabel("Account type"), 0, 0);
        form.add(role, 1, 0);
        form.add(fieldLabel("Full name"), 0, 1);
        form.add(fullName, 1, 1);
        form.add(fieldLabel("Email"), 0, 2);
        form.add(email, 1, 2);
        form.add(fieldLabel("Phone"), 0, 3);
        form.add(phone, 1, 3);
        form.add(fieldLabel("Password"), 0, 4);
        form.add(password, 1, 4);
        form.add(schoolNameLabel, 0, 5);
        form.add(schoolName, 1, 5);
        form.add(schoolLevelLabel, 0, 6);
        form.add(schoolLevel, 1, 6);
        form.add(subjectLabel, 0, 7);
        form.add(subject, 1, 7);
        form.add(teachingLevelLabel, 0, 8);
        form.add(teachingLevel, 1, 8);
        form.add(qualificationLabel, 0, 9);
        form.add(qualification, 1, 9);
        form.add(approvalRow, 1, 10);

        ColumnConstraints labelColumn =
            new ColumnConstraints();

        ColumnConstraints inputColumn =
            new ColumnConstraints();

        labelColumn.setMinWidth(125);
        inputColumn.setHgrow(Priority.ALWAYS);

        form.getColumnConstraints().addAll(
            labelColumn,
            inputColumn
        );

        fullName.setMaxWidth(Double.MAX_VALUE);
        email.setMaxWidth(Double.MAX_VALUE);
        phone.setMaxWidth(Double.MAX_VALUE);
        password.setMaxWidth(Double.MAX_VALUE);
        role.setMaxWidth(Double.MAX_VALUE);
        schoolName.setMaxWidth(Double.MAX_VALUE);
        schoolLevel.setMaxWidth(Double.MAX_VALUE);
        subject.setMaxWidth(Double.MAX_VALUE);
        teachingLevel.setMaxWidth(Double.MAX_VALUE);
        qualification.setMaxWidth(Double.MAX_VALUE);

        Runnable updateFields = () -> {
            boolean teacher =
                "Teacher".equals(role.getValue());

            setVisibleManaged(
                schoolNameLabel,
                schoolName,
                schoolLevelLabel,
                schoolLevel,
                !teacher
            );

            setVisibleManaged(
                subjectLabel,
                subject,
                teachingLevelLabel,
                teachingLevel,
                qualificationLabel,
                qualification,
                approvalRow,
                teacher
            );

            validationLabel.setVisible(false);
            validationLabel.setManaged(false);
            validationLabel.setText("");
        };

        role.valueProperty().addListener(
            (observable, oldValue, newValue) ->
                updateFields.run()
        );

        updateFields.run();

        ScrollPane formScroll = new ScrollPane(form);
        formScroll.setFitToWidth(true);
        formScroll.setHbarPolicy(
            ScrollPane.ScrollBarPolicy.NEVER
        );
        formScroll.setVbarPolicy(
            ScrollPane.ScrollBarPolicy.AS_NEEDED
        );
        formScroll.setPrefViewportHeight(410);
        formScroll.setMaxHeight(430);
        formScroll.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-background:transparent;"
        );

        VBox dialogContent = new VBox(
            8,
            validationLabel,
            formScroll
        );
        dialogContent.setPrefWidth(560);

        dialog.getDialogPane().setContent(
            dialogContent
        );

        Button createButton =
            (Button) dialog.getDialogPane()
                .lookupButton(createType);

        createButton.setDefaultButton(true);

        createButton.addEventFilter(
            ActionEvent.ACTION,
            event -> {
                String error = null;
                boolean teacher =
                    "Teacher".equals(role.getValue());

                String enteredName =
                    fullName.getText().trim();

                String enteredEmail =
                    email.getText().trim();

                String enteredPhone =
                    phone.getText().trim();

                String enteredPassword =
                    password.getText();

                String selectedQualification =
                    qualification.getValue();

                String selectedTeachingLevel =
                    teachingLevel.getValue();

                String selectedSubject =
                    subject.getEditor()
                        .getText()
                        .trim();

                if (enteredName.length() < 2) {
                    error =
                        "Enter the account holder's full name.";
                } else if (
                    !enteredEmail.matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
                    )
                ) {
                    error =
                        "Enter a valid email address.";
                } else if (
                    !enteredPhone.matches("\\d{10}")
                ) {
                    error =
                        "Phone number must contain exactly 10 digits.";
                } else if (
                    enteredPassword.length() < 8 ||
                    !enteredPassword.matches(".*[A-Z].*") ||
                    !enteredPassword.matches(".*[0-9].*") ||
                    !enteredPassword.matches(
                        ".*[^a-zA-Z0-9].*"
                    )
                ) {
                    error =
                        "Password must be at least 8 characters and include an uppercase letter, a number and a symbol.";
                } else if (
                    teacher &&
                    selectedSubject.isBlank()
                ) {
                    error =
                        "Select or enter the tutor's subject or university course.";
                } else if (
                    teacher &&
                    selectedTeachingLevel == null
                ) {
                    error =
                        "Select the tutor's teaching level.";
                } else if (
                    teacher &&
                    (
                        selectedQualification == null ||
                        selectedQualification.isBlank()
                    )
                ) {
                    error =
                        "Select the tutor's qualification.";
                } else if (
                    teacher &&
                    AcademicOptions.isUniversityLevel(
                        selectedTeachingLevel
                    ) &&
                    !AcademicOptions.isUniversityTutorQualified(
                        selectedQualification
                    )
                ) {
                    error =
                        AcademicOptions
                            .universityQualificationMessage();
                } else if (
                    !teacher &&
                    schoolLevel.getValue() == null
                ) {
                    error =
                        "Select the student's school level.";
                }

                if (error != null) {
                    validationLabel.setText(error);
                    validationLabel.setManaged(true);
                    validationLabel.setVisible(true);
                    event.consume();
                }
            }
        );

        ProfessionalDialog.apply(
            dialog,
            "Add Account",
            "Create a student or tutor account",
            AppColors.GREEN,
            640
        );

        dialog.showAndWait().ifPresent(result -> {
            if (result != createType) {
                return;
            }

            String selectedRole =
                "Teacher".equals(role.getValue())
                    ? "TEACHER"
                    : "STUDENT";

            String qualificationValue =
                qualification.getValue() == null
                    ? ""
                    : qualification.getValue();

            String body =
                buildCreateUserJson(
                    fullName.getText(),
                    email.getText(),
                    phone.getText(),
                    password.getText(),
                    selectedRole,
                    schoolName.getText(),
                    schoolLevel.getValue(),
                    subject.getEditor()
                        .getText(),
                    teachingLevel.getValue(),
                    qualificationValue,
                    approveTeacher.isSelected()
                );

            runAdminPost(
                "/admin/users",
                body,
                fullName.getText().trim() +
                " was added.",
                null
            );
        });
    }

    private void setVisibleManaged(
        Object... values
    ) {
        if (values.length < 2) {
            return;
        }

        Object finalValue =
            values[values.length - 1];

        if (!(finalValue instanceof Boolean visible)) {
            return;
        }

        for (int index = 0;
             index < values.length - 1;
             index++) {
            if (
                values[index]
                instanceof javafx.scene.Node node
            ) {
                node.setVisible(visible);
                node.setManaged(visible);
            }
        }
    }

    private String buildCreateUserJson(
        String fullName,
        String email,
        String phone,
        String password,
        String role,
        String schoolName,
        String schoolLevel,
        String subject,
        String teachingLevel,
        String qualification,
        boolean verified
    ) {
        return "{" +
            jsonPair("fullName", fullName) + "," +
            jsonPair("email", email) + "," +
            jsonPair("phone", phone) + "," +
            jsonPair("password", password) + "," +
            jsonPair("role", role) + "," +
            jsonPair("schoolName", schoolName) + "," +
            jsonPair("schoolLevel", schoolLevel) + "," +
            jsonPair("subject", subject) + "," +
            jsonPair("teachingLevel", teachingLevel) + "," +
            jsonPair("qualification", qualification) + "," +
            "\"qualificationVerified\":" +
            verified +
            "}";
    }

    private String jsonPair(
        String key,
        String value
    ) {
        return "\"" +
            JsonParser.escape(key) +
            "\":\"" +
            JsonParser.escape(
                value == null ? "" : value.trim()
            ) +
            "\"";
    }

    private void confirmUserDeletion(
        long id,
        String name,
        String accountType
    ) {
        Alert confirmation =
            new Alert(
                Alert.AlertType.CONFIRMATION
            );

        confirmation.setTitle("Delete account");
        confirmation.setHeaderText(
            "Delete " + name + "?"
        );
        confirmation.setContentText(
            "This permanently removes the " +
            accountType +
            " account and related records. This cannot be undone."
        );

        confirmation.showAndWait().ifPresent(
            result -> {
                if (result == ButtonType.OK) {
                    runAdminDelete(
                        "/admin/users/" + id,
                        name + " was deleted.",
                        null
                    );
                }
            }
        );
    }

    private void runAdminPost(
        String path,
        String body,
        String successMessage,
        Button sourceButton
    ) {
        if (sourceButton != null) {
            sourceButton.setDisable(true);
        }

        Thread worker = new Thread(() -> {
            try {
                HttpResponse<String> response =
                    ApiClient.post(path, body);

                Platform.runLater(() -> {
                    if (sourceButton != null) {
                        sourceButton.setDisable(false);
                    }

                    if (ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            successMessage,
                            AlertUtil.Type.SUCCESS
                        );
                        refreshData();
                    } else {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(
                                response.body()
                            ),
                            AlertUtil.Type.ERROR
                        );
                    }
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    if (sourceButton != null) {
                        sourceButton.setDisable(false);
                    }

                    AlertUtil.showInline(
                        overlay,
                        "The action could not be completed. Please try again.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        worker.setDaemon(true);
        worker.start();
    }

    private void runAdminDelete(
        String path,
        String successMessage,
        Button sourceButton
    ) {
        if (sourceButton != null) {
            sourceButton.setDisable(true);
        }

        Thread worker = new Thread(() -> {
            try {
                HttpResponse<String> response =
                    ApiClient.delete(path);

                Platform.runLater(() -> {
                    if (sourceButton != null) {
                        sourceButton.setDisable(false);
                    }

                    if (ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            successMessage,
                            AlertUtil.Type.SUCCESS
                        );
                        refreshData();
                    } else {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(
                                response.body()
                            ),
                            AlertUtil.Type.ERROR
                        );
                    }
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    if (sourceButton != null) {
                        sourceButton.setDisable(false);
                    }

                    AlertUtil.showInline(
                        overlay,
                        "The action could not be completed. Please try again.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        worker.setDaemon(true);
        worker.start();
    }

    private void refreshData() {
        Thread worker = new Thread(() -> {
            try {
                DataBundle bundle = fetchAllData();

                Platform.runLater(() -> {
                    applyBundle(bundle);

                    if (statsGrid != null) {
                        renderStats(statsGrid);
                    }

                    loadTab(currentTab);
                });
            } catch (Exception exception) {
                Platform.runLater(() ->
                    AlertUtil.showInline(
                        overlay,
                        "Information could not be refreshed.",
                        AlertUtil.Type.ERROR
                    )
                );
            }
        });

        worker.setDaemon(true);
        worker.start();
    }

    private VBox buildEmpty(
        String message,
        String iconText
    ) {
        VBox box = new VBox(10);
        box.setAlignment(Pos.CENTER);
        box.setPadding(
            new Insets(36, 0, 36, 0)
        );
        box.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:16;"
        );

        Label icon = new Label(iconText);
        icon.setFont(Font.font(40));

        box.getChildren().addAll(
            icon,
            UIFactory.boldLabel(
                message,
                AppColors.NAVY,
                16
            )
        );

        return box;
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                11
            )
        );
        label.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );
        return label;
    }

    private long longStat(String key) {
        Object value = stats.get(key);

        return value instanceof Number number
            ? number.longValue()
            : 0L;
    }

    private String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }

        String[] parts = name.trim().split("\\s+");

        if (parts.length == 1) {
            return parts[0].substring(0, 1)
                .toUpperCase();
        }

        return (
            parts[0].substring(0, 1) +
            parts[parts.length - 1].substring(0, 1)
        ).toUpperCase();
    }

    private String safeJoin(
        String first,
        String second
    ) {
        String left =
            first == null ? "" : first.trim();

        String right =
            second == null ? "" : second.trim();

        if (left.isBlank()) {
            return right;
        }

        if (right.isBlank()) {
            return left;
        }

        return left + "  •  " + right;
    }

    private String repeatStars(int stars) {
        int safeStars =
            Math.max(0, Math.min(5, stars));

        return "★".repeat(safeStars) +
            "☆".repeat(5 - safeStars);
    }

    private String formatDate(String value) {
        if (value == null || value.isBlank()) {
            return "Date not available";
        }

        if (value.length() >= 16) {
            return value.substring(0, 10) +
                " at " +
                value.substring(11, 16);
        }

        return value;
    }

    private record DataBundle(
        HttpResponse<String> stats,
        HttpResponse<String> students,
        HttpResponse<String> teachers,
        HttpResponse<String> sessions,
        HttpResponse<String> ratings
    ) {
    }
}
