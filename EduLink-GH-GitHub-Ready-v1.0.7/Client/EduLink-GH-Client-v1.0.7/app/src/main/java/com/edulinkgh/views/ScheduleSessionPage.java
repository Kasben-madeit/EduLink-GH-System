package com.edulinkgh.views;

import com.edulinkgh.utils.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ScheduleSessionPage {

    public Parent getView(Runnable onBack) {
        StackPane overlay = new StackPane();

        VBox root = new VBox(0);
        root.setPrefSize(480, 820);
        root.setStyle("-fx-background-color:" + AppColors.BG + ";");

        // Header
        VBox header = new VBox(4);
        header.setPadding(new Insets(40, 28, 56, 28));
        Stop[] stops = {new Stop(0, Color.web(AppColors.GREEN)), new Stop(1, Color.web("#0e5c35"))};
        header.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0,0,1,1,true,CycleMethod.NO_CYCLE,stops), CornerRadii.EMPTY, Insets.EMPTY)));

        Button back = new Button("← Back");
        back.setStyle("-fx-background-color:rgba(255,255,255,0.18);-fx-text-fill:white;" +
            "-fx-background-radius:10;-fx-padding:8 14 8 14;-fx-font-size:13px;-fx-cursor:hand;");
        back.setOnAction(e -> { if (onBack != null) onBack.run(); });

        Label title = new Label("Schedule a Session");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 26));
        title.setStyle("-fx-text-fill:white;");
        Label sub = new Label("Fill in the details for your new session");
        sub.setFont(Font.font(13)); sub.setStyle("-fx-text-fill:#9DE8C0;");

        VBox.setMargin(back,  new Insets(0,0,18,0));
        VBox.setMargin(title, new Insets(0,0,4,0));
        header.getChildren().addAll(back, title, sub);

        // Form card
        ScrollPane sp = new ScrollPane();
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(sp, Priority.ALWAYS);

        VBox card = new VBox(18);
        card.setPadding(new Insets(32, 24, 56, 24));
        card.setStyle("-fx-background-color:white;-fx-background-radius:28 28 0 0;");
        card.setTranslateY(-24);

        // Subject / university course field
        Label subjectLabel = new Label(
            "Subject / University Course *"
        );
        subjectLabel.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                12
            )
        );
        subjectLabel.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );

        ComboBox<String> subjectField =
            new ComboBox<>();

        subjectField.getItems().addAll(
            AcademicOptions.TUTOR_SUBJECTS
        );
        subjectField.setEditable(true);
        subjectField.setPromptText(
            "Select or type a subject / course"
        );
        subjectField.setMaxWidth(Double.MAX_VALUE);

        VBox subjectBox = new VBox(
            6,
            subjectLabel,
            subjectField
        );

        // Description field
        Label descLabel = new Label("Description");
        descLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        descLabel.setStyle("-fx-text-fill:" + AppColors.NAVY + ";");
        TextArea descField = new TextArea();
        descField.setPromptText("What will you cover in this session?");
        descField.setPrefRowCount(3);
        descField.setWrapText(true);
        descField.getStyleClass().add(
            "session-description-field"
        );
        ThemeManager.markThemeManaged(
            descField
        );
        VBox descBox = new VBox(6);
        descBox.getChildren().addAll(descLabel, descField);

        // Date picker
        Label dateLabel = new Label("Session Date *");
        dateLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        dateLabel.setStyle("-fx-text-fill:" + AppColors.NAVY + ";");
        DatePicker datePicker = new DatePicker(LocalDate.now().plusDays(1));
        datePicker.setMaxWidth(Double.MAX_VALUE);
        datePicker.setStyle(
            "-fx-background-color:white;-fx-border-color:#E8EDF5;" +
            "-fx-border-radius:14;-fx-background-radius:14;-fx-border-width:2;" +
            "-fx-font-size:14px;"
        );
        VBox dateBox = new VBox(6);
        dateBox.getChildren().addAll(dateLabel, datePicker);

        // Time field
        VBox timeBox = UIFactory.labeledField("Session Time * (HH:MM)", "e.g. 15:00", false);
        TextField timeField = (TextField) timeBox.getChildren().get(1);
        timeField.setText("15:00");

        // Duration
        Label durLabel = new Label("Duration (minutes) *");
        durLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        durLabel.setStyle("-fx-text-fill:" + AppColors.NAVY + ";");
        HBox durRow = new HBox(10);
        ToggleGroup durGroup = new ToggleGroup();
        for (String dur : new String[]{"30","45","60","90","120"}) {
            ToggleButton tb = new ToggleButton(dur + " min");
            tb.setUserData(dur);
            tb.setToggleGroup(durGroup);
            tb.setPadding(new Insets(8, 14, 8, 14));
            String base = "-fx-background-radius:20;-fx-border-radius:20;-fx-border-width:2;" +
                "-fx-font-size:12px;-fx-font-weight:bold;-fx-cursor:hand;";
            String unsel = base + "-fx-background-color:white;-fx-border-color:#E8E8E8;-fx-text-fill:#666;";
            String sel   = base + "-fx-background-color:" + AppColors.MINT + ";-fx-border-color:" + AppColors.GREEN + ";-fx-text-fill:" + AppColors.GREEN + ";";
            tb.setStyle(unsel);
            tb.selectedProperty().addListener((obs,o,nv) -> tb.setStyle(nv ? sel : unsel));
            if (dur.equals("60")) tb.setSelected(true);
            durRow.getChildren().add(tb);
        }
        VBox durBox = new VBox(8);
        durBox.getChildren().addAll(durLabel, durRow);

        // Fee
        VBox feeBox = UIFactory.labeledField("Session Fee (GHC) *", "e.g. 45.00", false);
        TextField feeField = (TextField) feeBox.getChildren().get(1);
        feeField.setText("45.00");

        // Submit button
        Button scheduleBtn = UIFactory.primaryBtn("📅  Schedule Session", AppColors.GREEN, "white");
        scheduleBtn.setStyle(scheduleBtn.getStyle() +
            "-fx-effect:dropshadow(gaussian,rgba(26,122,74,0.4),20,0,0,6);");

        scheduleBtn.setOnAction(e -> {
            // Validate
            String selectedSubject =
                subjectField.getEditor()
                    .getText()
                    .trim();

            if (selectedSubject.isEmpty()) {
                AlertUtil.showInline(
                    overlay,
                    "Please select or enter a subject or university course.",
                    AlertUtil.Type.ERROR
                );
                return;
            }
            if (datePicker.getValue() == null) {
                AlertUtil.showInline(overlay, "Please select a date.", AlertUtil.Type.ERROR);
                return;
            }
            if (!timeField.getText().matches("^([01]\\d|2[0-3]):[0-5]\\d$")) {
                AlertUtil.showInline(overlay, "Please enter time in HH:MM format (e.g. 15:00).", AlertUtil.Type.ERROR);
                return;
            }
            if (durGroup.getSelectedToggle() == null) {
                AlertUtil.showInline(overlay, "Please select a duration.", AlertUtil.Type.ERROR);
                return;
            }

            scheduleBtn.setText("Scheduling...");
            scheduleBtn.setDisable(true);

            // Build scheduled datetime
            String dateStr = datePicker.getValue().toString();
            String timeStr = timeField.getText().trim();
            String scheduledAt = dateStr + "T" + timeStr + ":00";

            String duration = (String) durGroup.getSelectedToggle().getUserData();
            double fee = 0;
            try { fee = Double.parseDouble(feeField.getText().trim()); }
            catch (NumberFormatException ex) { fee = 45.0; }

            String json = "{"
                + "\"subject\":\"" + JsonParser.escape(selectedSubject) + "\","
                + "\"description\":\"" + JsonParser.escape(descField.getText().trim()) + "\","
                + "\"scheduledAt\":\"" + scheduledAt + "\","
                + "\"durationMinutes\":" + duration + ","
                + "\"feeGhc\":" + fee
                + "}";

            final String finalJson = json;
            final double finalFee = fee;
            new Thread(() -> {
                try {
                    HttpResponse<String> resp = ApiClient.post("/sessions/create", finalJson);
                    Platform.runLater(() -> {
                        scheduleBtn.setText("📅  Schedule Session");
                        scheduleBtn.setDisable(false);
                        if (ApiClient.isSuccess(resp)) {
                            AlertUtil.showInline(overlay,
                                "Session scheduled successfully! Students can now enroll.",
                                AlertUtil.Type.SUCCESS);
                            // Clear form
                            subjectField.setValue(null);
                            subjectField.getEditor().clear();
                            descField.clear();
                            timeField.setText("15:00");
                            feeField.setText("45.00");
                        } else {
                            AlertUtil.showInline(overlay,
                                JsonParser.getError(resp.body()), AlertUtil.Type.ERROR);
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        scheduleBtn.setText("📅  Schedule Session");
                        scheduleBtn.setDisable(false);
                        AlertUtil.showInline(overlay,
                            "Cannot connect to server.", AlertUtil.Type.ERROR);
                    });
                }
            }).start();
        });

        FormSubmitUtil.bind(
            card,
            scheduleBtn
        );

        card.getChildren().addAll(
            subjectBox, descBox, dateBox, timeBox, durBox, feeBox, scheduleBtn
        );

        sp.setContent(card);
        root.getChildren().addAll(header, sp);
        overlay.getChildren().add(root);
        StackPane.setAlignment(root, Pos.TOP_LEFT);
        return overlay;
    }
}
