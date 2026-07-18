package com.edulinkgh.utils;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * One-click light/dark switch displayed in the top-right corner of every page.
 */
public final class ThemeSelector {

    private ThemeSelector() {
    }

    public static Button create() {
        Button button = new Button();
        button.getStyleClass().add("theme-selector-button");
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setPadding(Insets.EMPTY);
        button.setMinSize(62, 34);
        button.setPrefSize(62, 34);
        button.setMaxSize(62, 34);

        StackPane track = new StackPane();
        track.setMinSize(58, 30);
        track.setPrefSize(58, 30);
        track.setMaxSize(58, 30);

        StackPane knob = new StackPane();
        knob.setMinSize(24, 24);
        knob.setPrefSize(24, 24);
        knob.setMaxSize(24, 24);

        Label icon = new Label();
        icon.setFont(
            Font.font("Segoe UI Symbol", FontWeight.BOLD, 13)
        );

        ThemeManager.markThemeManaged(button);
        ThemeManager.markThemeManaged(track);
        ThemeManager.markThemeManaged(knob);
        ThemeManager.markThemeManaged(icon);
        knob.getChildren().add(icon);
        track.getChildren().add(knob);
        button.setGraphic(track);

        Runnable refresh = () -> {
            boolean dark = ThemeManager.isDarkMode();

            track.setStyle(
                dark
                    ? "-fx-background-color:#243443;" +
                      "-fx-border-color:#3E5365;" +
                      "-fx-border-width:1;" +
                      "-fx-border-radius:16;" +
                      "-fx-background-radius:16;"
                    : "-fx-background-color:#E7EDF3;" +
                      "-fx-border-color:#CFDAE4;" +
                      "-fx-border-width:1;" +
                      "-fx-border-radius:16;" +
                      "-fx-background-radius:16;"
            );

            knob.setStyle(
                dark
                    ? "-fx-background-color:#102A43;" +
                      "-fx-background-radius:13;" +
                      "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.28),8,0,0,2);"
                    : "-fx-background-color:white;" +
                      "-fx-background-radius:13;" +
                      "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.20),8,0,0,2);"
            );

            StackPane.setAlignment(
                knob,
                dark ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT
            );
            StackPane.setMargin(knob, new Insets(0, 3, 0, 3));

            icon.setText(dark ? "☾" : "☀");
            icon.setStyle(
                "-fx-text-fill:" +
                (dark ? "#F4C65D" : "#D78B16") +
                ";"
            );

            button.setTooltip(
                new Tooltip(
                    dark
                        ? "Dark mode is on — click to switch off"
                        : "Dark mode is off — click to switch on"
                )
            );
            button.setAccessibleText(
                dark ? "Turn dark mode off" : "Turn dark mode on"
            );
        };

        refresh.run();

        ThemeManager.darkModeProperty().addListener(
            (observable, oldValue, newValue) -> refresh.run()
        );

        button.setOnAction(event -> ThemeManager.toggle());

        return button;
    }
}
