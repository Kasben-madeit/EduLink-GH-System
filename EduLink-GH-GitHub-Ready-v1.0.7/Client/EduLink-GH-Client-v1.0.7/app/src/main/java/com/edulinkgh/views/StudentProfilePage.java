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

public class StudentProfilePage {

    public Parent getView(Runnable onBack) {
        StackPane overlay = new StackPane();

        VBox root = new VBox(0);
        root.setPrefSize(480, 820);
        root.setStyle("-fx-background-color:" + AppColors.BG + ";");

        // ── Header ─────────────────────────────────────────────────────────
        VBox header = new VBox(0);
        header.setPadding(new Insets(40, 28, 70, 28));
        Stop[] stops = {new Stop(0, Color.web(AppColors.SKY)), new Stop(1, Color.web("#1a6fa8"))};
        header.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0,0,1,1,true,CycleMethod.NO_CYCLE,stops), CornerRadii.EMPTY, Insets.EMPTY)));

        Button back = new Button("← Back");
        back.setStyle("-fx-background-color:rgba(255,255,255,0.18);-fx-text-fill:white;" +
            "-fx-background-radius:10;-fx-padding:8 14 8 14;-fx-font-size:13px;-fx-cursor:hand;");
        back.setOnAction(e -> { if (onBack != null) onBack.run(); });
        VBox.setMargin(back, new Insets(0,0,16,0));

        // Use real name from logged-in user
        String currentName  = ApiClient.getCurrentUserName() != null ? ApiClient.getCurrentUserName() : "Student";
        String currentEmail = ApiClient.getCurrentEmail()    != null ? ApiClient.getCurrentEmail()    : "";
        String initials = currentName.contains(" ")
            ? String.valueOf(currentName.charAt(0)) + currentName.charAt(currentName.indexOf(" ") + 1)
            : currentName.length() > 0 ? currentName.substring(0, 1) : "S";

        VBox avatarSection = new VBox(8);
        avatarSection.setAlignment(Pos.CENTER);
        ProfilePhotoControl profilePhoto = new ProfilePhotoControl(
            currentName,
            AppColors.SKY,
            76
        );
        profilePhoto.enableUpload(overlay);
        profilePhoto.loadCurrentPhoto();

        Button removePhoto =
            profilePhoto.createRemoveButton(
                overlay
            );

        Label nameLabel = new Label(currentName);
        nameLabel.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        nameLabel.setStyle("-fx-text-fill:white;");
        Label roleLabel = new Label("Student");
        roleLabel.setFont(Font.font(13));
        roleLabel.setStyle("-fx-text-fill:rgba(255,255,255,0.75);");
        avatarSection.getChildren().addAll(
            profilePhoto,
            removePhoto,
            nameLabel,
            roleLabel
        );
        header.getChildren().addAll(back, avatarSection);

        // ── Form card ───────────────────────────────────────────────────────
        ScrollPane sp = new ScrollPane();
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(sp, Priority.ALWAYS);

        VBox card = new VBox(18);
        card.setPadding(new Insets(32, 24, 48, 24));
        card.setStyle("-fx-background-color:white;-fx-background-radius:28 28 0 0;");
        card.setTranslateY(-28);

        // Fields
        VBox nameBox   = UIFactory.labeledField("Full Name",      "Your full name",  false);
        VBox emailBox  = UIFactory.labeledField("Email Address",  "your@email.com",  false);
        VBox phoneBox  = UIFactory.labeledField("Phone Number",   "024 XXX XXXX",    false);
        VBox schoolBox = UIFactory.labeledField("School Name",    "Your school",     false);

        TextField nameField   = (TextField) nameBox.getChildren().get(1);
        TextField emailField  = (TextField) emailBox.getChildren().get(1);
        TextField phoneField  = (TextField) phoneBox.getChildren().get(1);
        TextField schoolField = (TextField) schoolBox.getChildren().get(1);

        // Phone - digits only
        phoneField.textProperty().addListener((obs, oldVal, newVal) -> {
            String digits = newVal.replaceAll("[^0-9]", "");
            if (digits.length() > 10) digits = digits.substring(0, 10);
            if (!newVal.equals(digits)) phoneField.setText(digits);
        });

        // Pre-fill with logged-in user data
        nameField.setText(currentName);
        emailField.setText(currentEmail);
        emailField.setEditable(false);
        emailField.setFocusTraversable(false);
        emailField.setStyle(emailField.getStyle() + "-fx-background-color:#F4F6F8;-fx-text-fill:#64748B;");

        // School level selector
        Label levelLabel = new Label("SCHOOL LEVEL");
        levelLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        levelLabel.setStyle("-fx-text-fill:" + AppColors.NAVY + ";");
        HBox levelRow = new HBox(10);
        String[] levels = AcademicOptions.STUDENT_LEVELS;
        for (String lv : levels) {
            Button btn = new Button(lv);
            btn.setPadding(new Insets(9,18,9,18));
            String base = "-fx-background-radius:20;-fx-border-radius:20;-fx-border-width:2;" +
                "-fx-font-size:13px;-fx-font-weight:bold;-fx-cursor:hand;";
            btn.setStyle(base + "-fx-background-color:white;-fx-border-color:#E8E8E8;-fx-text-fill:#666;");
            btn.setOnAction(e -> levelRow.getChildren().forEach(c -> {
                boolean isMe = c == btn;
                ((Button)c).setStyle(base + (isMe
                    ? "-fx-background-color:"+AppColors.MINT+";-fx-border-color:"+AppColors.GREEN+";-fx-text-fill:"+AppColors.GREEN+";"
                    : "-fx-background-color:white;-fx-border-color:#E8E8E8;-fx-text-fill:#666;"));
            }));
            levelRow.getChildren().add(btn);
        }

        // Loading indicator while fetching profile
        Label loadingLbl = new Label("Loading your profile...");
        loadingLbl.setStyle("-fx-text-fill:#888;-fx-font-size:13px;");
        card.getChildren().addAll(
            UIFactory.heading("Personal Information", 16),
            nameBox, emailBox, phoneBox,
            UIFactory.heading("School Details", 16),
            schoolBox, levelLabel, levelRow,
            loadingLbl
        );

        // Load real profile from backend
        new Thread(() -> {
            try {
                HttpResponse<String> resp = ApiClient.get("/users/me");
                Platform.runLater(() -> {
                    card.getChildren().remove(loadingLbl);
                    if (ApiClient.isSuccess(resp)) {
                        String body = resp.body();
                        nameField.setText(JsonParser.getString(body, "fullName"));
                        emailField.setText(JsonParser.getString(body, "email"));
                        phoneField.setText(JsonParser.getString(body, "phone"));
                        schoolField.setText(JsonParser.getString(body, "schoolName"));
                        nameLabel.setText(JsonParser.getString(body, "fullName"));
                        profilePhoto.setDisplayName(JsonParser.getString(body, "fullName"));

                        // Update role label with school level
                        String lvl = JsonParser.getString(body, "schoolLevel");
                        if (!lvl.isEmpty()) {
                            roleLabel.setText("Student · " + lvl);
                            // Pre-select level button
                            levelRow.getChildren().forEach(c -> {
                                if (c instanceof Button b) {
                                    String base = "-fx-background-radius:20;-fx-border-radius:20;-fx-border-width:2;" +
                                        "-fx-font-size:13px;-fx-font-weight:bold;-fx-cursor:hand;";
                                    boolean isMe = b.getText().equals(lvl);
                                    b.setStyle(base + (isMe
                                        ? "-fx-background-color:"+AppColors.MINT+";-fx-border-color:"+AppColors.GREEN+";-fx-text-fill:"+AppColors.GREEN+";"
                                        : "-fx-background-color:white;-fx-border-color:#E8E8E8;-fx-text-fill:#666;"));
                                }
                            });
                        }
                    }

                    // Save button
                    Button save = UIFactory.primaryBtn("Save Changes ✓", AppColors.SKY, "white");
                    save.setStyle(save.getStyle()+"-fx-effect:dropshadow(gaussian,rgba(59,168,216,0.4),20,0,0,6);");
                    save.setOnAction(e -> {
                        save.setText("Saving..."); save.setDisable(true);

                        // Get selected level
                        String selectedLevel = levelRow.getChildren().stream()
                            .filter(c -> c instanceof Button b &&
                                b.getStyle().contains(AppColors.MINT))
                            .map(c -> ((Button)c).getText())
                            .findFirst().orElse("");

                        String json = "{" +
                            "\"fullName\":\"" + JsonParser.escape(nameField.getText()) + "\"," +
                            "\"phone\":\"" + JsonParser.escape(phoneField.getText()) + "\"," +
                            "\"schoolName\":\"" + JsonParser.escape(schoolField.getText()) + "\"," +
                            "\"schoolLevel\":\"" + selectedLevel + "\"" +
                            "}";

                        new Thread(() -> {
                            try {
                                HttpResponse<String> r = ApiClient.put("/users/me", json);
                                Platform.runLater(() -> {
                                    save.setText("Save Changes ✓"); save.setDisable(false);
                                    if (ApiClient.isSuccess(r)) {
                                        // Update stored name
                                        ApiClient.setCurrentUser(
                                            ApiClient.getCurrentRole(),
                                            ApiClient.getCurrentUserId(),
                                            nameField.getText(),
                                            emailField.getText());
                                        AlertUtil.showInline(overlay, "Profile updated successfully!", AlertUtil.Type.SUCCESS);
                                    } else {
                                        AlertUtil.showInline(overlay, JsonParser.getError(r.body()), AlertUtil.Type.ERROR);
                                    }
                                });
                            } catch (Exception ex) {
                                Platform.runLater(() -> {
                                    save.setText("Save Changes ✓"); save.setDisable(false);
                                    AlertUtil.showInline(overlay, "Cannot connect to server.", AlertUtil.Type.ERROR);
                                });
                            }
                        }).start();
                    });
                    card.getChildren().add(save);

                    FormSubmitUtil.bind(
                        card,
                        save
                    );
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    card.getChildren().remove(loadingLbl);
                    AlertUtil.showInline(overlay, "Could not load profile.", AlertUtil.Type.ERROR);
                });
            }
        }).start();

        sp.setContent(card);
        root.getChildren().addAll(header, sp);
        overlay.getChildren().add(root);
        StackPane.setAlignment(root, Pos.TOP_LEFT);
        return overlay;
    }
}
