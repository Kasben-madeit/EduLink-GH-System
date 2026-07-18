package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.AcademicOptions;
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
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class FindTeachers {

    private final AppShell shell;

    private VBox listContainer;
    private StackPane overlay;
    private List<String> allTeachers = new ArrayList<>();

    private final TextField searchField = new TextField();
    private final ComboBox<String> subjectBox = new ComboBox<>();
    private final ComboBox<String> levelBox = new ComboBox<>();
    private final ComboBox<String> ratingBox = new ComboBox<>();
    private final ComboBox<String> sortBox = new ComboBox<>();
    private final ToggleButton verifiedOnly = new ToggleButton();

    public FindTeachers(AppShell shell) {
        this.shell = shell;
    }

    public ScrollPane getView() {
        overlay = new StackPane();

        VBox content = new VBox(18);
        content.setPadding(new Insets(22, 24, 100, 24));
        content.setMaxWidth(1100);

        content.getChildren().addAll(
            buildHeading(),
            buildFilterCard()
        );

        listContainer = new VBox(14);
        VBox skeleton = SkeletonLoader.dashboardSkeleton();
        listContainer.getChildren().add(skeleton);
        content.getChildren().add(listContainer);

        StackPane shell = new StackPane(content);
        shell.setAlignment(Pos.TOP_CENTER);
        overlay.getChildren().add(shell);

        ScrollPane scrollPane = new ScrollPane(overlay);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(
            ScrollPane.ScrollBarPolicy.NEVER
        );
        scrollPane.setStyle(
            "-fx-background-color:" + AppColors.BG + ";" +
            "-fx-background:" + AppColors.BG + ";"
        );

        loadTeachers(skeleton);
        return scrollPane;
    }

    private VBox buildHeading() {
        VBox heading = new VBox(5);

        Label eyebrow = new Label("TUTOR DISCOVERY");
        eyebrow.setFont(
            Font.font("System", FontWeight.BOLD, 11)
        );
        eyebrow.setStyle(
            "-fx-text-fill:" + AppColors.GREEN + ";"
        );

        Label title = new Label("Find a Tutor");
        title.setFont(
            Font.font("Georgia", FontWeight.BOLD, 24)
        );
        title.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );

        Label subtitle = new Label(
            "Search verified tutors for school subjects and university courses."
        );
        subtitle.setFont(Font.font(13));
        subtitle.setStyle("-fx-text-fill:#718096;");
        subtitle.setWrapText(true);

        heading.getChildren().addAll(
            eyebrow,
            title,
            subtitle
        );
        return heading;
    }

    private VBox buildFilterCard() {
        VBox card = new VBox(14);
        card.setPadding(new Insets(18));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:16;" +
            "-fx-border-color:#E5ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:16;" +
            "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.06),16,0,0,3);"
        );

        searchField.setPromptText(
            "Search by tutor name, subject or qualification"
        );
        searchField.setMaxWidth(Double.MAX_VALUE);
        UIFactory.styleTextField(searchField);
        searchField.textProperty().addListener(
            (observable, oldValue, newValue) -> applyFilters()
        );

        configureFilters();

        GridPane filterGrid = new GridPane();
        filterGrid.setHgap(10);
        filterGrid.setVgap(10);

        filterGrid.add(buildFilter("Subject", subjectBox), 0, 0);
        filterGrid.add(buildFilter("Level / exam", levelBox), 1, 0);
        filterGrid.add(buildFilter("Minimum rating", ratingBox), 2, 0);
        filterGrid.add(buildFilter("Sort by", sortBox), 3, 0);

        for (int column = 0; column < 4; column++) {
            javafx.scene.layout.ColumnConstraints constraints =
                new javafx.scene.layout.ColumnConstraints();
            constraints.setPercentWidth(25);
            filterGrid.getColumnConstraints().add(constraints);
        }

        HBox verifiedRow = new HBox(10);
        verifiedRow.setAlignment(Pos.CENTER_LEFT);

        verifiedOnly.setText("Verified tutors only");
        styleVerifiedToggle(false);
        verifiedOnly.selectedProperty().addListener(
            (observable, oldValue, selected) -> {
                styleVerifiedToggle(selected);
                applyFilters();
            }
        );

        Label note = UIFactory.subLabel(
            "Verified tutors have had their qualifications approved by an administrator.",
            "#718096",
            11
        );
        note.setWrapText(true);
        HBox.setHgrow(note, Priority.ALWAYS);

        verifiedRow.getChildren().addAll(
            verifiedOnly,
            note
        );

        card.getChildren().addAll(
            searchField,
            filterGrid,
            verifiedRow
        );
        return card;
    }

    private void configureFilters() {
        if (subjectBox.getItems().isEmpty()) {
            subjectBox.getItems().add(
                "All Subjects"
            );
            subjectBox.getItems().addAll(
                AcademicOptions.TUTOR_SUBJECTS
            );
            subjectBox.setValue("All Subjects");
        }

        if (levelBox.getItems().isEmpty()) {
            levelBox.getItems().addAll(
                "All Levels",
                "Primary",
                "JHS",
                "SHS",
                "University",
                "BECE Preparation",
                "WASSCE Preparation"
            );
            levelBox.setValue("All Levels");
        }

        if (ratingBox.getItems().isEmpty()) {
            ratingBox.getItems().addAll(
                "Any Rating",
                "3.5+",
                "4.0+",
                "4.5+"
            );
            ratingBox.setValue("Any Rating");
        }

        if (sortBox.getItems().isEmpty()) {
            sortBox.getItems().addAll(
                "Best Match",
                "Highest Rated",
                "Most Experienced",
                "Most Reviewed"
            );
            sortBox.setValue("Best Match");
        }

        for (ComboBox<String> box : List.of(
            subjectBox,
            levelBox,
            ratingBox,
            sortBox
        )) {
            box.setMaxWidth(Double.MAX_VALUE);
            box.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
            );
        }
    }

    private VBox buildFilter(
        String labelText,
        ComboBox<String> box
    ) {
        VBox wrapper = new VBox(5);
        wrapper.setMaxWidth(Double.MAX_VALUE);
        wrapper.getChildren().addAll(
            UIFactory.boldLabel(
                labelText,
                AppColors.NAVY,
                11
            ),
            box
        );
        return wrapper;
    }

    private void styleVerifiedToggle(boolean selected) {
        verifiedOnly.setStyle(
            "-fx-background-color:" +
            (selected ? AppColors.GREEN : "#EEF2F6") + ";" +
            "-fx-text-fill:" +
            (selected ? "white" : AppColors.NAVY) + ";" +
            "-fx-background-radius:11;" +
            "-fx-font-size:11px;" +
            "-fx-font-weight:bold;" +
            "-fx-padding:7 12;"
        );
    }

    private void loadTeachers(VBox skeleton) {
        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response =
                    ApiClient.getPublic("/teachers");

                Platform.runLater(() -> {
                    listContainer.getChildren().remove(skeleton);
                    if (ApiClient.isSuccess(response)) {
                        allTeachers =
                            JsonParser.parseArray(response.body());
                        applyFilters();
                    } else {
                        renderEmpty(
                            "Tutors could not be loaded",
                            "Try again after checking the backend."
                        );
                    }
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    listContainer.getChildren().remove(skeleton);
                    renderEmpty(
                        "Backend not reachable",
                        "Tutors are temporarily unavailable. Please try again shortly."
                    );
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private void applyFilters() {
        if (listContainer == null) {
            return;
        }

        String search = safe(searchField.getText())
            .toLowerCase(Locale.ROOT)
            .trim();

        String subjectChoice = subjectBox.getValue();
        String levelChoice = levelBox.getValue();
        double minimumRating = parseMinimumRating();

        List<String> filtered = allTeachers.stream()
            .filter(teacher -> matchesSearch(teacher, search))
            .filter(teacher -> matchesSubject(teacher, subjectChoice))
            .filter(teacher -> matchesLevel(teacher, levelChoice))
            .filter(teacher ->
                JsonParser.getDouble(
                    teacher,
                    "averageRating"
                ) >= minimumRating
            )
            .filter(teacher ->
                !verifiedOnly.isSelected() ||
                JsonParser.getBoolean(
                    teacher,
                    "qualificationVerified"
                )
            )
            .collect(Collectors.toList());

        sortTeachers(filtered);
        renderTeachers(filtered);
    }

    private boolean matchesSearch(
        String teacher,
        String search
    ) {
        if (search.isEmpty()) {
            return true;
        }

        return safe(JsonParser.getString(teacher, "fullName"))
                .toLowerCase(Locale.ROOT)
                .contains(search) ||
            safe(JsonParser.getString(teacher, "subject"))
                .toLowerCase(Locale.ROOT)
                .contains(search) ||
            safe(JsonParser.getString(teacher, "qualification"))
                .toLowerCase(Locale.ROOT)
                .contains(search);
    }

    private boolean matchesSubject(
        String teacher,
        String choice
    ) {
        if (choice == null || "All Subjects".equals(choice)) {
            return true;
        }

        return safe(JsonParser.getString(teacher, "subject"))
            .toLowerCase(Locale.ROOT)
            .contains(choice.toLowerCase(Locale.ROOT));
    }

    private boolean matchesLevel(
        String teacher,
        String choice
    ) {
        if (choice == null || "All Levels".equals(choice)) {
            return true;
        }

        String actual = safe(
            JsonParser.getString(teacher, "teachingLevel")
        ).toLowerCase(Locale.ROOT);

        String expected = choice;
        if ("BECE Preparation".equals(choice)) {
            expected = "JHS";
        } else if ("WASSCE Preparation".equals(choice)) {
            expected = "SHS";
        }

        return actual.contains(expected.toLowerCase(Locale.ROOT)) ||
            actual.contains("all");
    }

    private double parseMinimumRating() {
        String rating = ratingBox.getValue();
        if (rating == null || rating.startsWith("Any")) {
            return 0.0;
        }
        try {
            return Double.parseDouble(rating.replace("+", ""));
        } catch (NumberFormatException ignored) {
            return 0.0;
        }
    }

    private void sortTeachers(List<String> teachers) {
        String sort = sortBox.getValue();

        Comparator<String> comparator;
        if ("Most Experienced".equals(sort)) {
            comparator = Comparator.comparingLong(
                (String teacher) -> JsonParser.getLong(
                    teacher,
                    "sessionCount"
                )
            ).reversed();
        } else if ("Most Reviewed".equals(sort)) {
            comparator = Comparator.comparingLong(
                (String teacher) -> JsonParser.getLong(
                    teacher,
                    "reviewCount"
                )
            ).reversed();
        } else {
            comparator = Comparator.comparingDouble(
                (String teacher) -> JsonParser.getDouble(
                    teacher,
                    "averageRating"
                )
            ).reversed();
        }

        teachers.sort(comparator);
    }

    private void renderTeachers(List<String> teachers) {
        listContainer.getChildren().clear();

        Label count = UIFactory.subLabel(
            teachers.size() +
            (teachers.size() == 1 ? " tutor found" : " tutors found"),
            "#718096",
            12
        );
        listContainer.getChildren().add(count);

        if (teachers.isEmpty()) {
            renderEmpty(
                "No tutors found",
                "Adjust the search or filters and try again."
            );
            return;
        }

        for (String teacher : teachers) {
            listContainer.getChildren().add(
                buildTeacherCard(teacher)
            );
        }
    }

    private void renderEmpty(String title, String subtitle) {
        VBox empty = new VBox(9);
        empty.setAlignment(Pos.CENTER);
        empty.setPadding(new Insets(42, 20, 42, 20));
        empty.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:16;" +
            "-fx-border-color:#E5ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:16;"
        );
        empty.getChildren().addAll(
            UIFactory.boldLabel(title, AppColors.NAVY, 16),
            UIFactory.subLabel(subtitle, "#718096", 12)
        );
        listContainer.getChildren().add(empty);
    }

    private VBox buildTeacherCard(String json) {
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
        long sessions =
            JsonParser.getLong(json, "sessionCount");
        boolean verified =
            JsonParser.getBoolean(
                json,
                "qualificationVerified"
            );

        VBox card = new VBox(13);
        card.setPadding(new Insets(19));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:17;" +
            "-fx-border-color:#E5ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:17;" +
            "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.07),18,0,0,4);"
        );

        HBox top = new HBox(14);
        top.setAlignment(Pos.CENTER_LEFT);

        StackPane avatar = UIFactory.avatar(
            initials(name),
            AppColors.GREEN,
            52
        );

        VBox information = new VBox(3);
        HBox.setHgrow(information, Priority.ALWAYS);

        HBox nameRow = new HBox(8);
        nameRow.setAlignment(Pos.CENTER_LEFT);
        nameRow.getChildren().add(
            UIFactory.boldLabel(
                name.isBlank() ? "Tutor" : name,
                AppColors.NAVY,
                16
            )
        );
        if (verified) {
            nameRow.getChildren().add(
                UIFactory.badge(
                    "Verified",
                    AppColors.GREEN
                )
            );
        }

        Label subjectLevel = UIFactory.subLabel(
            subject + (level.isBlank() ? "" : " · " + level),
            "#718096",
            12
        );

        HBox ratingRow = new HBox(6);
        ratingRow.setAlignment(Pos.CENTER_LEFT);
        ratingRow.getChildren().addAll(
            UIFactory.stars(rating),
            UIFactory.boldLabel(
                String.format("%.1f", rating),
                AppColors.NAVY,
                12
            ),
            UIFactory.subLabel(
                reviews + " reviews",
                "#718096",
                11
            )
        );

        information.getChildren().addAll(
            nameRow,
            subjectLevel,
            ratingRow
        );

        top.getChildren().addAll(avatar, information);

        Label qualificationLabel = new Label(
            qualification.isBlank()
                ? "Qualification not listed"
                : qualification
        );
        qualificationLabel.setWrapText(true);
        qualificationLabel.setPadding(
            new Insets(10, 12, 10, 12)
        );
        qualificationLabel.setMaxWidth(Double.MAX_VALUE);
        qualificationLabel.setStyle(
            "-fx-background-color:" + AppColors.MINT + ";" +
            "-fx-text-fill:" + AppColors.GREEN + ";" +
            "-fx-background-radius:10;" +
            "-fx-font-size:12px;" +
            "-fx-font-weight:bold;"
        );

        HBox bottom = new HBox(10);
        bottom.setAlignment(Pos.CENTER_LEFT);

        Label experience = UIFactory.subLabel(
            sessions + " sessions taught",
            "#718096",
            11
        );
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button book = UIFactory.smallBtn(
            "View Sessions",
            AppColors.GREEN,
            "white"
        );
        book.setOnAction(event ->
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

        bottom.getChildren().addAll(
            experience,
            spacer,
            book
        );

        card.getChildren().addAll(
            top,
            qualificationLabel,
            bottom
        );
        return card;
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

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
