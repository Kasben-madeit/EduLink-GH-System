package com.edulinkgh.utils;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.ByteArrayInputStream;
import java.net.http.HttpResponse;

/** Small circular dashboard button that opens the signed-in user's profile. */
public final class ProfileShortcutButton extends Button {

    private static final int SIZE = 42;

    private final ImageView imageView;

    public ProfileShortcutButton(
        String displayName,
        String accentColor,
        Runnable action
    ) {
        String safeName =
            displayName == null || displayName.isBlank()
                ? "User"
                : displayName;

        setText("");
        setMinSize(48, 48);
        setPrefSize(48, 48);
        setMaxSize(48, 48);
        setAlignment(Pos.CENTER);
        setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:26;" +
            "-fx-border-color:#DCE5EE;" +
            "-fx-border-width:1.5;" +
            "-fx-border-radius:26;" +
            "-fx-padding:2;" +
            "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.16),12,0,0,3);"
        );

        StackPane avatar = new StackPane();
        avatar.setMinSize(SIZE, SIZE);
        avatar.setPrefSize(SIZE, SIZE);
        avatar.setMaxSize(SIZE, SIZE);

        Circle background = new Circle(SIZE / 2.0, Color.web(accentColor));

        Label initialsLabel = new Label(initials(safeName));
        initialsLabel.setFont(Font.font("System", FontWeight.BOLD, 13));
        initialsLabel.setStyle("-fx-text-fill:white;");

        imageView = new ImageView();
        imageView.setFitWidth(SIZE);
        imageView.setFitHeight(SIZE);
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);
        imageView.setVisible(false);
        imageView.setClip(new Circle(SIZE / 2.0, SIZE / 2.0, SIZE / 2.0));

        avatar.getChildren().addAll(background, initialsLabel, imageView);
        setGraphic(avatar);
        setTooltip(new Tooltip("Open profile"));
        setAccessibleText("Open profile");

        setOnAction(event -> {
            if (action != null) {
                action.run();
            }
        });

        ProfilePhotoEvents.revisionProperty().addListener(
            (observable, oldValue, newValue) -> loadPhoto()
        );

        loadPhoto();
    }

    private void loadPhoto() {
        Thread worker = new Thread(() -> {
            try {
                HttpResponse<byte[]> response = ApiClient.getBytes("/users/me/photo");
                if (
                    response.statusCode() >= 200 &&
                    response.statusCode() < 300 &&
                    response.body() != null &&
                    response.body().length > 0
                ) {
                    Image image = new Image(new ByteArrayInputStream(response.body()));
                    Platform.runLater(() -> {
                        imageView.setImage(image);
                        imageView.setVisible(!image.isError());
                    });
                } else {
                    Platform.runLater(this::showInitials);
                }
            } catch (Exception ignored) {
                Platform.runLater(this::showInitials);
            }
        });
        worker.setName("edulink-profile-shortcut");
        worker.setDaemon(true);
        worker.start();
    }

    private void showInitials() {
        imageView.setImage(null);
        imageView.setVisible(false);
    }

    private static String initials(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            return "U";
        }
        String[] parts = trimmed.split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (
            parts[0].substring(0, 1) +
            parts[parts.length - 1].substring(0, 1)
        ).toUpperCase();
    }
}
