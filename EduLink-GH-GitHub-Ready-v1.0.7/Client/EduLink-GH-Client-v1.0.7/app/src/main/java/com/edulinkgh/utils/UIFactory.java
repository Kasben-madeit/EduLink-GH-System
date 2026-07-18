package com.edulinkgh.utils;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/** Shared UI components used across EduLink GH. */
public final class UIFactory {

    private UIFactory() {
    }

    public static Button primaryBtn(
        String text,
        String backgroundColor,
        String textColor
    ) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPadding(new Insets(13, 22, 13, 22));
        button.setStyle(
            "-fx-background-color:" + backgroundColor + ";" +
            "-fx-text-fill:" + textColor + ";" +
            "-fx-font-size:14px;" +
            "-fx-font-weight:bold;" +
            "-fx-background-radius:13;" +
            "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.14),12,0,0,3);"
        );
        return button;
    }

    public static Button outlineBtn(String text) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPadding(new Insets(12, 22, 12, 22));
        button.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-text-fill:#B8C7D8;" +
            "-fx-font-size:14px;" +
            "-fx-font-weight:bold;" +
            "-fx-background-radius:13;" +
            "-fx-border-color:rgba(255,255,255,0.20);" +
            "-fx-border-radius:13;" +
            "-fx-border-width:1.2;"
        );
        return button;
    }

    public static Button smallBtn(
        String text,
        String backgroundColor,
        String textColor
    ) {
        Button button = new Button(text);
        button.setPadding(new Insets(8, 14, 8, 14));
        button.setStyle(
            "-fx-background-color:" + backgroundColor + ";" +
            "-fx-text-fill:" + textColor + ";" +
            "-fx-font-size:12px;" +
            "-fx-font-weight:bold;" +
            "-fx-background-radius:10;"
        );
        return button;
    }

    public static Button ghostBtn(String text, String color) {
        Button button = new Button(text);
        button.setPadding(new Insets(8, 13, 8, 13));
        button.setStyle(
            "-fx-background-color:" + color + "18;" +
            "-fx-text-fill:" + color + ";" +
            "-fx-font-size:12px;" +
            "-fx-font-weight:bold;" +
            "-fx-background-radius:10;" +
            "-fx-border-color:" + color + "30;" +
            "-fx-border-radius:10;"
        );
        return button;
    }

    public static Label heading(String text, int size) {
        Label label = new Label(text);
        label.setFont(
            Font.font("Georgia", FontWeight.BOLD, size)
        );
        label.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );
        return label;
    }

    public static Label subLabel(
        String text,
        String color,
        int size
    ) {
        Label label = new Label(text);
        label.setFont(Font.font("System", size));
        label.setStyle("-fx-text-fill:" + color + ";");
        return label;
    }

    public static Label boldLabel(
        String text,
        String color,
        int size
    ) {
        Label label = new Label(text);
        label.setFont(
            Font.font("System", FontWeight.BOLD, size)
        );
        label.setStyle("-fx-text-fill:" + color + ";");
        return label;
    }

    public static StackPane avatar(
        String initials,
        String color,
        int size
    ) {
        Circle circle = new Circle(size / 2.0);
        circle.setFill(Color.web(color));
        circle.setStyle(
            "-fx-effect:dropshadow(gaussian," +
            color + "55,10,0,0,3);"
        );

        Label label = new Label(initials);
        label.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                Math.max(11, (int) (size * 0.32))
            )
        );
        label.setStyle("-fx-text-fill:white;");

        StackPane avatar = new StackPane(circle, label);
        avatar.setMinSize(size, size);
        avatar.setPrefSize(size, size);
        avatar.setMaxSize(size, size);
        return avatar;
    }

    public static Label badge(String text, String color) {
        Label label = new Label(text);
        label.setPadding(new Insets(4, 10, 4, 10));
        label.setFont(
            Font.font("System", FontWeight.BOLD, 11)
        );
        label.setStyle(
            "-fx-background-color:" + color + "18;" +
            "-fx-text-fill:" + color + ";" +
            "-fx-border-color:" + color + "35;" +
            "-fx-border-radius:16;" +
            "-fx-background-radius:16;" +
            "-fx-border-width:1;"
        );
        return label;
    }

    public static VBox card(double vertical, double horizontal) {
        VBox box = new VBox();
        box.setPadding(
            new Insets(vertical, horizontal, vertical, horizontal)
        );
        box.setMaxWidth(Double.MAX_VALUE);
        box.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:16;" +
            "-fx-border-color:#E6ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:16;" +
            "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.07),16,0,0,3);"
        );
        return box;
    }

    public static Background gradientBg(
        String from,
        String to,
        boolean diagonal
    ) {
        Stop[] stops = {
            new Stop(0, Color.web(from)),
            new Stop(1, Color.web(to))
        };
        LinearGradient gradient = new LinearGradient(
            0,
            0,
            diagonal ? 1 : 0,
            1,
            true,
            CycleMethod.NO_CYCLE,
            stops
        );
        return new Background(
            new BackgroundFill(
                gradient,
                new CornerRadii(20),
                Insets.EMPTY
            )
        );
    }

    public static void roundedCard(
        Region region,
        String color,
        double radius
    ) {
        region.setStyle(
            "-fx-background-color:" + color + ";" +
            "-fx-background-radius:" + radius + ";"
        );
    }

    public static VBox labeledField(
        String labelText,
        String placeholder,
        boolean password
    ) {
        VBox box = new VBox(6);
        box.setMaxWidth(Double.MAX_VALUE);

        Label label = new Label(labelText);
        label.setFont(
            Font.font("System", FontWeight.BOLD, 12)
        );
        label.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );

        TextInputControl field;
        if (password) {
            field = new PasswordField();
        } else {
            field = new TextField();
        }

        field.setPromptText(placeholder);
        field.setMaxWidth(Double.MAX_VALUE);
        styleTextField(field);

        box.getChildren().addAll(label, field);
        return box;
    }

    public static void styleTextField(TextInputControl field) {
        field.setStyle(
            "-fx-background-color:white;" +
            "-fx-border-color:#DCE5EE;" +
            "-fx-border-radius:12;" +
            "-fx-background-radius:12;" +
            "-fx-border-width:1.4;" +
            "-fx-padding:11 13;" +
            "-fx-font-size:14px;" +
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );
    }

    public static HBox stars(double rating) {
        HBox row = new HBox(2);
        row.setAlignment(Pos.CENTER_LEFT);

        for (int index = 1; index <= 5; index++) {
            Label star = new Label("★");
            star.setFont(Font.font(14));
            star.setStyle(
                "-fx-text-fill:" +
                (index <= Math.round(rating)
                    ? AppColors.GOLD
                    : "#D7DEE6") + ";"
            );
            row.getChildren().add(star);
        }

        return row;
    }

    public static StackPane progressBar(
        double percent,
        String color
    ) {
        Region track = new Region();
        track.setMaxWidth(Double.MAX_VALUE);
        track.setPrefHeight(6);
        track.setStyle(
            "-fx-background-color:#E6ECF2;" +
            "-fx-background-radius:10;"
        );

        Region fill = new Region();
        fill.setPrefHeight(6);
        fill.setStyle(
            "-fx-background-color:" + color + ";" +
            "-fx-background-radius:10;"
        );

        StackPane pane = new StackPane(track, fill);
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);

        track.widthProperty().addListener(
            (observable, oldValue, newValue) ->
                fill.setPrefWidth(
                    newValue.doubleValue() * percent / 100.0
                )
        );

        return pane;
    }

    public static Region divider() {
        Region divider = new Region();
        divider.setPrefHeight(1);
        divider.setStyle(
            "-fx-background-color:#E6ECF2;"
        );
        HBox.setHgrow(divider, Priority.ALWAYS);
        VBox.setVgrow(divider, Priority.NEVER);
        return divider;
    }
}
