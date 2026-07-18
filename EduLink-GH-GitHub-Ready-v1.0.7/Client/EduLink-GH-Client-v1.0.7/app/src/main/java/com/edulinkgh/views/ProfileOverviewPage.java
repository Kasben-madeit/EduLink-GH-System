package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.PageTransitions;
import com.edulinkgh.utils.ProfilePhotoControl;
import com.edulinkgh.utils.ProfilePhotoEvents;
import com.edulinkgh.utils.UIFactory;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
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

/**
 * Read-only profile landing page opened by the dashboard avatar button.
 * Editing remains on the dedicated profile forms.
 */
public final class ProfileOverviewPage {

    public Parent getView(
        String role,
        Runnable onBack
    ) {
        String normalizedRole =
            normalizeRole(role);

        String accent =
            accentFor(normalizedRole);

        StackPane overlay =
            new StackPane();

        VBox root = new VBox();
        root.setStyle(
            "-fx-background-color:" +
            AppColors.BG +
            ";"
        );

        VBox header =
            buildHeader(
                normalizedRole,
                accent,
                overlay,
                onBack
            );

        ScrollPane scrollPane =
            new ScrollPane();

        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(
            ScrollPane.ScrollBarPolicy.NEVER
        );
        scrollPane.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-background:transparent;" +
            "-fx-border-color:transparent;"
        );

        VBox.setVgrow(
            scrollPane,
            Priority.ALWAYS
        );

        VBox content =
            new VBox(16);

        content.setMaxWidth(760);
        content.setPadding(
            new Insets(
                0,
                24,
                54,
                24
            )
        );
        content.setTranslateY(-28);

        VBox detailsCard =
            new VBox(16);

        detailsCard.setPadding(
            new Insets(
                24,
                24,
                24,
                24
            )
        );
        detailsCard.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:22;" +
            "-fx-border-color:#E4EAF0;" +
            "-fx-border-radius:22;" +
            "-fx-effect:dropshadow(" +
            "gaussian,rgba(16,42,67,0.08),18,0,0,4" +
            ");"
        );

        Label detailsTitle =
            UIFactory.heading(
                "Profile Overview",
                17
            );

        Label detailsSubtitle =
            new Label(
                "Your account information at a glance"
            );

        detailsSubtitle.setStyle(
            "-fx-text-fill:#718096;" +
            "-fx-font-size:12px;"
        );

        Label nameValue =
            valueLabel(
                safe(
                    ApiClient.getCurrentUserName(),
                    "—"
                )
            );

        Label emailValue =
            valueLabel(
                safe(
                    ApiClient.getCurrentEmail(),
                    "—"
                )
            );

        Label phoneValue =
            valueLabel("—");

        Label firstRoleLabel =
            labelForFirstRoleDetail(
                normalizedRole
            );

        Label secondRoleLabel =
            labelForSecondRoleDetail(
                normalizedRole
            );

        Label firstRoleValue =
            valueLabel("—");

        Label secondRoleValue =
            valueLabel("—");

        GridPane detailsGrid =
            new GridPane();

        detailsGrid.setHgap(22);
        detailsGrid.setVgap(18);

        detailsGrid.add(
            infoBlock(
                "FULL NAME",
                nameValue
            ),
            0,
            0
        );

        detailsGrid.add(
            infoBlock(
                "EMAIL ADDRESS",
                emailValue
            ),
            1,
            0
        );

        detailsGrid.add(
            infoBlock(
                "PHONE NUMBER",
                phoneValue
            ),
            0,
            1
        );

        detailsGrid.add(
            infoBlock(
                firstRoleLabel.getText(),
                firstRoleValue
            ),
            1,
            1
        );

        detailsGrid.add(
            infoBlock(
                secondRoleLabel.getText(),
                secondRoleValue
            ),
            0,
            2
        );

        detailsGrid.setMaxWidth(
            Double.MAX_VALUE
        );

        detailsGrid.getColumnConstraints()
            .addAll(
                flexibleColumn(),
                flexibleColumn()
            );

        Label loading =
            new Label(
                "Loading profile information..."
            );

        loading.setStyle(
            "-fx-text-fill:#718096;" +
            "-fx-font-size:12px;"
        );

        detailsCard.getChildren()
            .addAll(
                detailsTitle,
                detailsSubtitle,
                detailsGrid,
                loading
            );

        Button editProfile =
            UIFactory.primaryBtn(
                "Edit Profile",
                accent,
                "white"
            );

        editProfile.setMaxWidth(
            Double.MAX_VALUE
        );

        editProfile.setOnAction(
            event ->
                openEditProfile(
                    normalizedRole
                )
        );

        Button logout =
            UIFactory.primaryBtn(
                "Log Out",
                AppColors.CORAL,
                "white"
            );

        logout.setMaxWidth(
            Double.MAX_VALUE
        );

        logout.setOnAction(event -> {
            ApiClient.clearSession();

            MainApp.replaceScene(
                new SplashScreen()
                    .getView()
            );
        });

        VBox actionsCard =
            new VBox(
                12,
                editProfile,
                logout
            );

        actionsCard.setPadding(
            new Insets(
                20,
                22,
                22,
                22
            )
        );
        actionsCard.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:18;" +
            "-fx-border-color:#E4EAF0;" +
            "-fx-border-radius:18;"
        );

        content.getChildren()
            .addAll(
                detailsCard,
                actionsCard
            );

        StackPane contentShell =
            new StackPane(content);

        contentShell.setAlignment(
            Pos.TOP_CENTER
        );

        scrollPane.setContent(
            contentShell
        );

        root.getChildren()
            .addAll(
                header,
                scrollPane
            );

        overlay.getChildren().add(
            root
        );

        loadProfile(
            normalizedRole,
            detailsCard,
            loading,
            nameValue,
            emailValue,
            phoneValue,
            firstRoleValue,
            secondRoleValue
        );

        PageTransitions.playEntrance(
            content,
            45
        );

        return overlay;
    }

    private VBox buildHeader(
        String role,
        String accent,
        StackPane overlay,
        Runnable onBack
    ) {
        VBox header =
            new VBox(14);

        header.setPadding(
            new Insets(
                34,
                30,
                66,
                30
            )
        );

        Stop[] stops = {
            new Stop(
                0,
                Color.web(accent)
            ),
            new Stop(
                1,
                Color.web(
                    darkAccent(role)
                )
            )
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

        Button back =
            new Button("← Back");

        back.setStyle(
            "-fx-background-color:rgba(255,255,255,0.16);" +
            "-fx-text-fill:white;" +
            "-fx-background-radius:10;" +
            "-fx-padding:8 14;" +
            "-fx-font-size:13px;" +
            "-fx-cursor:hand;"
        );

        back.setOnAction(event -> {
            if (onBack != null) {
                onBack.run();
            }
        });

        String currentName =
            safe(
                ApiClient.getCurrentUserName(),
                roleTitle(role)
            );

        ProfilePhotoControl photo =
            new ProfilePhotoControl(
                currentName,
                accent,
                82
            );

        photo.loadCurrentPhoto();

        ProfilePhotoEvents.revisionProperty()
            .addListener(
                (
                    observable,
                    oldValue,
                    newValue
                ) ->
                    photo.loadCurrentPhoto()
            );

        Label name =
            new Label(currentName);

        name.setFont(
            Font.font(
                "Georgia",
                FontWeight.BOLD,
                22
            )
        );
        name.setStyle(
            "-fx-text-fill:white;"
        );

        Label roleLabel =
            new Label(
                roleTitle(role)
            );

        roleLabel.setStyle(
            "-fx-text-fill:rgba(255,255,255,0.78);" +
            "-fx-font-size:13px;"
        );

        VBox identity =
            new VBox(
                7,
                photo,
                name,
                roleLabel
            );

        identity.setAlignment(
            Pos.CENTER
        );

        header.getChildren()
            .addAll(
                back,
                identity
            );

        return header;
    }

    private void loadProfile(
        String role,
        VBox detailsCard,
        Label loading,
        Label nameValue,
        Label emailValue,
        Label phoneValue,
        Label firstRoleValue,
        Label secondRoleValue
    ) {
        Thread worker =
            new Thread(() -> {
                try {
                    HttpResponse<String> response =
                        ApiClient.get(
                            "/users/me"
                        );

                    Platform.runLater(() -> {
                        detailsCard.getChildren()
                            .remove(loading);

                        if (
                            !ApiClient.isSuccess(
                                response
                            )
                        ) {
                            return;
                        }

                        String body =
                            response.body();

                        setValue(
                            nameValue,
                            JsonParser.getString(
                                body,
                                "fullName"
                            )
                        );

                        setValue(
                            emailValue,
                            JsonParser.getString(
                                body,
                                "email"
                            )
                        );

                        setValue(
                            phoneValue,
                            JsonParser.getString(
                                body,
                                "phone"
                            )
                        );

                        if (
                            "teacher".equals(role)
                        ) {
                            setValue(
                                firstRoleValue,
                                JsonParser.getString(
                                    body,
                                    "subject"
                                )
                            );

                            setValue(
                                secondRoleValue,
                                JsonParser.getString(
                                    body,
                                    "teachingLevel"
                                )
                            );
                        } else if (
                            "student".equals(role)
                        ) {
                            setValue(
                                firstRoleValue,
                                JsonParser.getString(
                                    body,
                                    "schoolLevel"
                                )
                            );

                            setValue(
                                secondRoleValue,
                                JsonParser.getString(
                                    body,
                                    "schoolName"
                                )
                            );
                        } else {
                            setValue(
                                firstRoleValue,
                                "Administrator"
                            );

                            setValue(
                                secondRoleValue,
                                "Active"
                            );
                        }
                    });
                } catch (Exception exception) {
                    Platform.runLater(
                        () ->
                            loading.setText(
                                "Profile information could not be loaded."
                            )
                    );
                }
            });

        worker.setName(
            "edulink-profile-overview"
        );
        worker.setDaemon(true);
        worker.start();
    }

    private VBox infoBlock(
        String title,
        Label value
    ) {
        Label heading =
            new Label(title);

        heading.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                10
            )
        );
        heading.setStyle(
            "-fx-text-fill:#8A98A6;"
        );

        VBox block =
            new VBox(
                5,
                heading,
                value
            );

        block.setPadding(
            new Insets(
                12,
                14,
                12,
                14
            )
        );
        block.setMaxWidth(
            Double.MAX_VALUE
        );
        block.setStyle(
            "-fx-background-color:#F7F9FB;" +
            "-fx-background-radius:12;"
        );

        return block;
    }

    private Label valueLabel(
        String value
    ) {
        Label label =
            new Label(value);

        label.setWrapText(true);
        label.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                13
            )
        );
        label.setStyle(
            "-fx-text-fill:" +
            AppColors.NAVY +
            ";"
        );

        return label;
    }

    private javafx.scene.layout.ColumnConstraints
    flexibleColumn() {
        javafx.scene.layout.ColumnConstraints
            column =
                new javafx.scene.layout.ColumnConstraints();

        column.setPercentWidth(50);
        column.setHgrow(
            Priority.ALWAYS
        );

        return column;
    }

    private void openEditProfile(
        String role
    ) {
        if ("teacher".equals(role)) {
            MainApp.setScene(
                new TeacherProfilePage()
                    .getView(
                        MainApp.backAction()
                    )
            );
        } else if ("admin".equals(role)) {
            MainApp.setScene(
                new AdminProfilePage()
                    .getView(
                        MainApp.backAction()
                    )
            );
        } else {
            MainApp.setScene(
                new StudentProfilePage()
                    .getView(
                        MainApp.backAction()
                    )
            );
        }
    }

    private String roleTitle(
        String role
    ) {
        return switch (role) {
            case "teacher" -> "Tutor";
            case "admin" -> "Administrator";
            default -> "Student";
        };
    }

    private String accentFor(
        String role
    ) {
        return switch (role) {
            case "teacher" -> AppColors.GREEN;
            case "admin" -> AppColors.GOLD;
            default -> AppColors.SKY;
        };
    }

    private String darkAccent(
        String role
    ) {
        return switch (role) {
            case "teacher" -> "#0E5C35";
            case "admin" -> "#A86E00";
            default -> "#1A6FA8";
        };
    }

    private Label labelForFirstRoleDetail(
        String role
    ) {
        return new Label(
            switch (role) {
                case "teacher" -> "SUBJECT";
                case "admin" -> "ACCOUNT TYPE";
                default -> "SCHOOL LEVEL";
            }
        );
    }

    private Label labelForSecondRoleDetail(
        String role
    ) {
        return new Label(
            switch (role) {
                case "teacher" -> "TEACHING LEVEL";
                case "admin" -> "ACCOUNT STATUS";
                default -> "SCHOOL NAME";
            }
        );
    }

    private String normalizeRole(
        String role
    ) {
        if (role == null) {
            return "student";
        }

        String normalized =
            role.trim().toLowerCase();

        if (
            normalized.equals("teacher") ||
            normalized.equals("admin")
        ) {
            return normalized;
        }

        return "student";
    }

    private String safe(
        String value,
        String fallback
    ) {
        return value == null ||
            value.isBlank()
                ? fallback
                : value;
    }

    private void setValue(
        Label label,
        String value
    ) {
        label.setText(
            value == null ||
            value.isBlank()
                ? "—"
                : value
        );
    }
}
