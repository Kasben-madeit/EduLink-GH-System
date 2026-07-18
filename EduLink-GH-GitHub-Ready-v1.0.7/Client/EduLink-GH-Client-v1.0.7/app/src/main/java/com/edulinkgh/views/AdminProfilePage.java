package com.edulinkgh.views;

import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.FormSubmitUtil;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.PageTransitions;
import com.edulinkgh.utils.ProfilePhotoControl;
import com.edulinkgh.utils.UIFactory;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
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

/** Profile page for the signed-in administrator. */
public final class AdminProfilePage {

    public Parent getView(Runnable onBack) {
        StackPane overlay = new StackPane();
        VBox root = new VBox();
        root.setStyle("-fx-background-color:" + AppColors.BG + ";");

        VBox header = new VBox(10);
        header.setPadding(new Insets(38, 30, 66, 30));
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
        back.setStyle(
            "-fx-background-color:rgba(255,255,255,0.14);" +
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

        String currentName = ApiClient.getCurrentUserName() == null
            ? "Administrator"
            : ApiClient.getCurrentUserName();

        ProfilePhotoControl profilePhoto = new ProfilePhotoControl(
            currentName,
            AppColors.GOLD,
            76
        );
        profilePhoto.enableUpload(overlay);
        profilePhoto.loadCurrentPhoto();
        Button removePhoto = profilePhoto.createRemoveButton(overlay);

        Label nameLabel = new Label(currentName);
        nameLabel.setFont(Font.font("Georgia", FontWeight.BOLD, 21));
        nameLabel.setStyle("-fx-text-fill:white;");

        Label roleLabel = new Label("Administrator");
        roleLabel.setStyle("-fx-text-fill:#C2CFDD;-fx-font-size:12px;");

        VBox identity = new VBox(7, profilePhoto, removePhoto, nameLabel, roleLabel);
        identity.setAlignment(Pos.CENTER);
        header.getChildren().addAll(back, identity);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        VBox card = new VBox(18);
        card.setPadding(new Insets(32, 26, 50, 26));
        card.setMaxWidth(760);
        card.setTranslateY(-28);
        card.setStyle("-fx-background-color:white;-fx-background-radius:28;");

        VBox nameBox = UIFactory.labeledField("Full Name", "Administrator name", false);
        VBox emailBox = UIFactory.labeledField("Email Address", "admin@email.com", false);
        VBox phoneBox = UIFactory.labeledField("Phone Number", "0241234567", false);

        TextField nameField = (TextField) nameBox.getChildren().get(1);
        TextField emailField = (TextField) emailBox.getChildren().get(1);
        TextField phoneField = (TextField) phoneBox.getChildren().get(1);

        emailField.setEditable(false);
        emailField.setFocusTraversable(false);
        emailField.setStyle(
            emailField.getStyle() +
            "-fx-background-color:#F4F6F8;" +
            "-fx-text-fill:#64748B;"
        );

        phoneField.textProperty().addListener((observable, oldValue, newValue) -> {
            String digits = newValue.replaceAll("[^0-9]", "");
            if (digits.length() > 10) {
                digits = digits.substring(0, 10);
            }
            if (!digits.equals(newValue)) {
                phoneField.setText(digits);
            }
        });

        Label loading = new Label("Loading your profile...");
        loading.setStyle("-fx-text-fill:#718096;-fx-font-size:12px;");

        Button save = UIFactory.primaryBtn("Save Changes", AppColors.NAVY, "white");
        save.setDisable(true);

        card.getChildren().addAll(
            UIFactory.heading("Account Information", 17),
            nameBox,
            emailBox,
            phoneBox,
            loading,
            save
        );

        save.setOnAction(event -> {
            if (nameField.getText().trim().isEmpty()) {
                AlertUtil.showInline(overlay, "Enter your full name.", AlertUtil.Type.ERROR);
                return;
            }
            if (!phoneField.getText().matches("\\d{10}")) {
                AlertUtil.showInline(
                    overlay,
                    "Phone number must contain exactly 10 digits.",
                    AlertUtil.Type.ERROR
                );
                return;
            }

            save.setText("Saving...");
            save.setDisable(true);

            String json = "{" +
                "\"fullName\":\"" + JsonParser.escape(nameField.getText().trim()) + "\"," +
                "\"phone\":\"" + JsonParser.escape(phoneField.getText()) + "\"" +
                "}";

            Thread worker = new Thread(() -> {
                try {
                    HttpResponse<String> response = ApiClient.put("/users/me", json);
                    Platform.runLater(() -> {
                        save.setText("Save Changes");
                        save.setDisable(false);
                        if (ApiClient.isSuccess(response)) {
                            nameLabel.setText(nameField.getText().trim());
                            profilePhoto.setDisplayName(nameField.getText().trim());
                            ApiClient.setCurrentUser(
                                ApiClient.getCurrentRole(),
                                ApiClient.getCurrentUserId(),
                                nameField.getText().trim(),
                                emailField.getText()
                            );
                            AlertUtil.showInline(
                                overlay,
                                "Profile updated successfully.",
                                AlertUtil.Type.SUCCESS
                            );
                        } else {
                            AlertUtil.showInline(
                                overlay,
                                JsonParser.getError(response.body()),
                                AlertUtil.Type.ERROR
                            );
                        }
                    });
                } catch (Exception exception) {
                    Platform.runLater(() -> {
                        save.setText("Save Changes");
                        save.setDisable(false);
                        AlertUtil.showInline(
                            overlay,
                            "The profile could not be updated.",
                            AlertUtil.Type.ERROR
                        );
                    });
                }
            });
            worker.setName("edulink-admin-profile-save");
            worker.setDaemon(true);
            worker.start();
        });

        FormSubmitUtil.bind(card, save);

        Thread loader = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.get("/users/me");
                Platform.runLater(() -> {
                    card.getChildren().remove(loading);
                    if (ApiClient.isSuccess(response)) {
                        String body = response.body();
                        nameField.setText(JsonParser.getString(body, "fullName"));
                        emailField.setText(JsonParser.getString(body, "email"));
                        phoneField.setText(JsonParser.getString(body, "phone"));
                        nameLabel.setText(nameField.getText());
                        profilePhoto.setDisplayName(nameField.getText());
                    } else {
                        emailField.setText(ApiClient.getCurrentEmail());
                        nameField.setText(currentName);
                    }
                    save.setDisable(false);
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    card.getChildren().remove(loading);
                    nameField.setText(currentName);
                    emailField.setText(ApiClient.getCurrentEmail());
                    save.setDisable(false);
                    AlertUtil.showInline(
                        overlay,
                        "The profile could not be loaded.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });
        loader.setName("edulink-admin-profile-load");
        loader.setDaemon(true);
        loader.start();

        StackPane contentShell = new StackPane(card);
        contentShell.setAlignment(Pos.TOP_CENTER);
        contentShell.setPadding(new Insets(0, 24, 60, 24));
        scrollPane.setContent(contentShell);
        root.getChildren().addAll(header, scrollPane);
        overlay.getChildren().add(root);
        PageTransitions.playEntrance(card, 45);
        return overlay;
    }
}
