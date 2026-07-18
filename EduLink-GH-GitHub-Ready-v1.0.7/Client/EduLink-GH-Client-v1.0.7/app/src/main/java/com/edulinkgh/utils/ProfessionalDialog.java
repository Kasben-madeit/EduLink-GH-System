package com.edulinkgh.utils;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/** Applies the EduLink GH visual system to JavaFX dialogs. */
public final class ProfessionalDialog {

    private ProfessionalDialog() {
    }

    public static void apply(
        Dialog<?> dialog,
        String title,
        String subtitle,
        String accent,
        double width
    ) {
        DialogPane pane = dialog.getDialogPane();
        Node originalContent = pane.getContent();
        boolean dark = ThemeManager.isDarkMode();

        try {
            dialog.initStyle(StageStyle.TRANSPARENT);
        } catch (IllegalStateException ignored) {
            // The dialog may already have been initialised by JavaFX.
        }

        dialog.setTitle(ReleaseInfo.APP_NAME);
        dialog.setHeaderText(null);
        pane.setHeader(null);
        pane.setGraphic(null);
        pane.setMinWidth(width);
        pane.setPrefWidth(width);
        pane.setMaxWidth(width);

        String surface = dark ? AppColors.DARK_SURFACE : AppColors.WHITE;
        String text = dark ? AppColors.DARK_TEXT : AppColors.NAVY;
        String muted = dark ? AppColors.DARK_MUTED : AppColors.GRAY_MID;
        String border = dark ? AppColors.DARK_BORDER : "#E2E8F0";

        VBox header = new VBox(5);
        header.setPadding(new Insets(24, 26, 20, 26));
        header.setStyle(
            "-fx-background-color:linear-gradient(to right," +
            AppColors.NAVY + "," + AppColors.NAVY2 + ");" +
            "-fx-background-radius:20 20 0 0;" +
            "-fx-border-color:transparent transparent " + accent + " transparent;" +
            "-fx-border-width:0 0 4 0;"
        );

        Label heading = new Label(title);
        heading.setFont(Font.font("Georgia", FontWeight.BOLD, 22));
        heading.setStyle("-fx-text-fill:white;");

        Label description = new Label(subtitle == null ? "" : subtitle);
        description.setWrapText(true);
        description.setFont(Font.font(12));
        description.setStyle("-fx-text-fill:#D2DEE7;");

        header.getChildren().addAll(heading, description);

        VBox body = new VBox(header);
        body.setStyle(
            "-fx-background-color:" + surface + ";" +
            "-fx-background-radius:20;"
        );

        if (originalContent != null) {
            VBox contentHolder = new VBox(originalContent);
            contentHolder.setPadding(new Insets(22, 26, 12, 26));
            contentHolder.setStyle("-fx-background-color:" + surface + ";");
            body.getChildren().add(contentHolder);
            styleFormControls(originalContent, dark);
        }

        pane.setContent(body);
        pane.setStyle(
            "-fx-background-color:" + surface + ";" +
            "-fx-background-radius:20;" +
            "-fx-border-color:" + border + ";" +
            "-fx-border-radius:20;" +
            "-fx-border-width:1;" +
            "-fx-effect:dropshadow(gaussian,rgba(10,30,50,0.28),32,0,0,10);" +
            "-fx-font-family:'System';"
        );

        pane.lookupAll(".label").forEach(node -> {
            if (node != heading && node != description && node instanceof Label label) {
                String current = label.getStyle() == null ? "" : label.getStyle();
                if (!current.contains("-fx-text-fill")) {
                    label.setStyle(current + "-fx-text-fill:" + text + ";");
                }
            }
        });

        dialog.setOnShown(event -> {
            Scene scene = pane.getScene();
            if (scene != null) {
                scene.setFill(Color.TRANSPARENT);
            }

            styleButtons(pane, accent, dark, muted);
            animate(pane);
        });
    }

    private static void styleButtons(
        DialogPane pane,
        String accent,
        boolean dark,
        String muted
    ) {
        for (ButtonType type : pane.getButtonTypes()) {
            Node node = pane.lookupButton(type);
            if (!(node instanceof Button button)) {
                continue;
            }

            button.setMinHeight(38);
            button.setPrefHeight(38);
            button.setFont(Font.font("System", FontWeight.BOLD, 12));
            button.setCursor(javafx.scene.Cursor.HAND);

            ButtonBar.ButtonData data = type.getButtonData();
            if (data == ButtonBar.ButtonData.OK_DONE || data == ButtonBar.ButtonData.FINISH) {
                button.setStyle(
                    "-fx-background-color:" + accent + ";" +
                    "-fx-text-fill:white;" +
                    "-fx-background-radius:11;" +
                    "-fx-padding:9 18;"
                );
            } else if (data == ButtonBar.ButtonData.OTHER) {
                button.setStyle(
                    "-fx-background-color:" + accent + "18;" +
                    "-fx-text-fill:" + accent + ";" +
                    "-fx-border-color:" + accent + "55;" +
                    "-fx-border-radius:11;" +
                    "-fx-background-radius:11;" +
                    "-fx-padding:9 18;"
                );
            } else {
                button.setStyle(
                    "-fx-background-color:transparent;" +
                    "-fx-text-fill:" + muted + ";" +
                    "-fx-border-color:" + (dark ? AppColors.DARK_BORDER : "#CBD5E1") + ";" +
                    "-fx-border-radius:11;" +
                    "-fx-background-radius:11;" +
                    "-fx-padding:9 18;"
                );
            }
        }
    }

    private static void styleFormControls(Node node, boolean dark) {
        String surface = dark ? AppColors.DARK_SURFACE_2 : "#F8FAFC";
        String text = dark ? AppColors.DARK_TEXT : AppColors.NAVY;
        String border = dark ? AppColors.DARK_BORDER : "#D8E1EA";
        String controlStyle =
            "-fx-background-color:" + surface + ";" +
            "-fx-text-fill:" + text + ";" +
            "-fx-prompt-text-fill:#8A9AAA;" +
            "-fx-border-color:" + border + ";" +
            "-fx-border-radius:11;" +
            "-fx-background-radius:11;" +
            "-fx-padding:10 12;";

        if (node instanceof TextInputControl input) {
            input.setStyle(controlStyle + input.getStyle());
        } else if (node instanceof ComboBoxBase<?> combo) {
            combo.setStyle(controlStyle + combo.getStyle());
        } else if (node instanceof CheckBox checkBox) {
            checkBox.setStyle(
                "-fx-text-fill:" + text + ";" + checkBox.getStyle()
            );
        }

        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                styleFormControls(child, dark);
            }
        }
    }

    private static void animate(Region pane) {
        pane.setOpacity(0);
        pane.setScaleX(0.96);
        pane.setScaleY(0.96);

        FadeTransition fade = new FadeTransition(Duration.millis(180), pane);
        fade.setFromValue(0);
        fade.setToValue(1);

        ScaleTransition scale = new ScaleTransition(Duration.millis(200), pane);
        scale.setFromX(0.96);
        scale.setFromY(0.96);
        scale.setToX(1);
        scale.setToY(1);

        new ParallelTransition(fade, scale).play();
    }
}
