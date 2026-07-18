package com.edulinkgh.utils;

import com.edulinkgh.MainApp;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.net.http.HttpResponse;
import java.util.Optional;

/** Reusable profile photograph selector, viewer and remover. */
public class ProfilePhotoControl extends StackPane {

    private final int size;
    private final Label initialsLabel;
    private final ImageView imageView;
    private final BooleanProperty hasPhoto = new SimpleBooleanProperty(false);
    private String displayName;

    public ProfilePhotoControl(
        String displayName,
        String backgroundColor,
        int size
    ) {
        this.size = size;
        this.displayName = displayName == null ? "User" : displayName;

        Circle background = new Circle(size / 2.0);
        background.setFill(Color.web(backgroundColor));
        background.setStyle(
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.20),14,0,0,4);"
        );

        initialsLabel = new Label(initials(this.displayName));
        initialsLabel.setFont(Font.font(
            "System",
            FontWeight.BOLD,
            Math.max(14, size * 0.30)
        ));
        initialsLabel.setStyle("-fx-text-fill:white;");

        imageView = new ImageView();
        imageView.setFitWidth(size);
        imageView.setFitHeight(size);
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);
        imageView.setVisible(false);
        imageView.setClip(new Circle(size / 2.0, size / 2.0, size / 2.0));

        StackPane cameraBadge = new StackPane();
        cameraBadge.setMinSize(28, 28);
        cameraBadge.setPrefSize(28, 28);
        cameraBadge.setMaxSize(28, 28);
        cameraBadge.setStyle(
            "-fx-background-color:" + AppColors.NAVY + ";" +
            "-fx-background-radius:15;" +
            "-fx-border-color:white;" +
            "-fx-border-width:2;" +
            "-fx-border-radius:15;"
        );

        Label camera = new Label("＋");
        camera.setFont(Font.font("System", FontWeight.BOLD, 17));
        camera.setStyle("-fx-text-fill:white;");
        cameraBadge.getChildren().add(camera);
        StackPane.setAlignment(cameraBadge, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(cameraBadge, new Insets(0, -2, -2, 0));

        getChildren().addAll(background, initialsLabel, imageView, cameraBadge);
        setMinSize(size, size);
        setPrefSize(size, size);
        setMaxSize(size, size);
        setStyle("-fx-cursor:hand;");
        setAccessibleText("Choose or replace profile picture");
    }

    public void setDisplayName(String name) {
        displayName = name == null || name.isBlank() ? "User" : name;
        initialsLabel.setText(initials(displayName));
    }

    public ReadOnlyBooleanProperty hasPhotoProperty() {
        return hasPhoto;
    }

    public void enableUpload(StackPane overlay) {
        setOnMouseClicked(event -> chooseAndUpload(overlay));
        setOnKeyPressed(event -> {
            if (
                event.getCode().isKeypadKey() ||
                "Enter".equals(event.getCode().getName())
            ) {
                chooseAndUpload(overlay);
            }
        });
    }

    public Button createRemoveButton(StackPane overlay) {
        Button remove = new Button("Remove picture");
        remove.setStyle(
            "-fx-background-color:rgba(255,255,255,0.14);" +
            "-fx-text-fill:white;" +
            "-fx-border-color:rgba(255,255,255,0.35);" +
            "-fx-border-radius:10;" +
            "-fx-background-radius:10;" +
            "-fx-padding:6 12;" +
            "-fx-font-size:11px;" +
            "-fx-font-weight:bold;" +
            "-fx-cursor:hand;"
        );
        remove.visibleProperty().bind(hasPhoto);
        remove.managedProperty().bind(hasPhoto);
        remove.setOnAction(event -> confirmRemoval(overlay));
        return remove;
    }

    public void loadCurrentPhoto() {
        Thread thread = new Thread(() -> {
            try {
                HttpResponse<byte[]> response = ApiClient.getBytes("/users/me/photo");
                if (
                    response.statusCode() >= 200 &&
                    response.statusCode() < 300 &&
                    response.body() != null &&
                    response.body().length > 0
                ) {
                    Image image = new Image(new ByteArrayInputStream(response.body()));
                    Platform.runLater(() -> showImage(image));
                } else {
                    Platform.runLater(this::clearImage);
                }
            } catch (Exception ignored) {
                Platform.runLater(this::clearImage);
            }
        });
        thread.setName("edulink-profile-photo-load");
        thread.setDaemon(true);
        thread.start();
    }

    private void chooseAndUpload(StackPane overlay) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose Profile Picture");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter(
                "Image files",
                "*.jpg",
                "*.jpeg",
                "*.png"
            )
        );

        File file = chooser.showOpenDialog(MainApp.primaryStage);
        if (file == null) {
            return;
        }
        if (file.length() > 5L * 1024L * 1024L) {
            AlertUtil.showInline(
                overlay,
                "Choose an image smaller than 5MB.",
                AlertUtil.Type.WARNING
            );
            return;
        }

        Image previousImage = imageView.getImage();
        boolean previouslyHadPhoto = hasPhoto.get();
        Image preview = new Image(file.toURI().toString(), size, size, false, true);
        showImage(preview);

        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.postFile(
                    "/users/me/photo",
                    "file",
                    file.toPath()
                );
                Platform.runLater(() -> {
                    if (ApiClient.isSuccess(response)) {
                        hasPhoto.set(true);
                        ProfilePhotoEvents.notifyChanged();
                        AlertUtil.showInline(
                            overlay,
                            "Profile picture updated.",
                            AlertUtil.Type.SUCCESS
                        );
                    } else {
                        restoreImage(previousImage, previouslyHadPhoto);
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(response.body()),
                            AlertUtil.Type.ERROR
                        );
                    }
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    restoreImage(previousImage, previouslyHadPhoto);
                    AlertUtil.showInline(
                        overlay,
                        "The profile picture could not be uploaded.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });
        thread.setName("edulink-profile-photo-upload");
        thread.setDaemon(true);
        thread.start();
    }

    private void confirmRemoval(StackPane overlay) {
        Dialog<ButtonType> dialog = new Dialog<>();
        if (MainApp.primaryStage != null) {
            dialog.initOwner(MainApp.primaryStage);
        }

        ButtonType removeType = new ButtonType(
            "Remove Picture",
            ButtonBar.ButtonData.OK_DONE
        );
        dialog.getDialogPane().getButtonTypes().addAll(
            removeType,
            ButtonType.CANCEL
        );

        Label message = new Label(
            "Your initials will be shown until you upload another picture."
        );
        message.setWrapText(true);
        message.setStyle(
            "-fx-text-fill:" +
            (ThemeManager.isDarkMode() ? AppColors.DARK_MUTED : AppColors.GRAY_MID) +
            ";-fx-font-size:13px;"
        );

        VBox content = new VBox(10, message);
        content.setPadding(new Insets(4, 0, 8, 0));
        content.setPrefWidth(390);
        dialog.getDialogPane().setContent(content);

        ProfessionalDialog.apply(
            dialog,
            "Remove Profile Picture",
            "This will remove the picture from your EduLink GH account.",
            AppColors.CORAL,
            470
        );

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == removeType) {
            deletePhoto(overlay);
        }
    }

    private void deletePhoto(StackPane overlay) {
        Thread worker = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.delete("/users/me/photo");
                Platform.runLater(() -> {
                    if (ApiClient.isSuccess(response)) {
                        clearImage();
                        ProfilePhotoEvents.notifyChanged();
                        AlertUtil.showInline(
                            overlay,
                            "Profile picture removed.",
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
                Platform.runLater(() -> AlertUtil.showInline(
                    overlay,
                    "The profile picture could not be removed.",
                    AlertUtil.Type.ERROR
                ));
            }
        });
        worker.setName("edulink-profile-photo-delete");
        worker.setDaemon(true);
        worker.start();
    }

    private void showImage(Image image) {
        if (image == null || image.isError()) {
            clearImage();
            return;
        }
        imageView.setImage(image);
        imageView.setVisible(true);
        hasPhoto.set(true);
    }

    private void restoreImage(Image image, boolean visible) {
        imageView.setImage(image);
        imageView.setVisible(visible && image != null);
        hasPhoto.set(visible && image != null);
    }

    private void clearImage() {
        imageView.setImage(null);
        imageView.setVisible(false);
        hasPhoto.set(false);
    }

    private String initials(String name) {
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
