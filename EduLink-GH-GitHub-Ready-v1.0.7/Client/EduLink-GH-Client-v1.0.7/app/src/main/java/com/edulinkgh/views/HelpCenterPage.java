package com.edulinkgh.views;

import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.UIFactory;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class HelpCenterPage {

    public Parent getView(String role, Runnable onBack) {
        StackPane overlay = new StackPane();
        overlay.setStyle(
            "-fx-background-color:" + AppColors.BG + ";"
        );

        VBox root = new VBox(0);
        root.setMaxWidth(Double.MAX_VALUE);

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(24, 28, 24, 28));
        header.setStyle(
            "-fx-background-color:" + AppColors.NAVY + ";"
        );

        Button back = new Button("← Back");
        back.setStyle(
            "-fx-background-color:rgba(255,255,255,0.14);" +
            "-fx-text-fill:white;" +
            "-fx-background-radius:10;" +
            "-fx-padding:8 14;"
        );
        back.setOnAction(event -> {
            if (onBack != null) {
                onBack.run();
            }
        });

        VBox titleBox = new VBox(2);
        Label title = new Label("EduLink GH Help Center");
        title.setFont(
            Font.font("Georgia", FontWeight.BOLD, 24)
        );
        title.setStyle("-fx-text-fill:white;");
        Label subtitle = new Label(
            "Quick guides for using the tutoring platform"
        );
        subtitle.setStyle("-fx-text-fill:#B8C7D8;");
        titleBox.getChildren().addAll(title, subtitle);

        header.getChildren().addAll(back, titleBox);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(
            ScrollPane.ScrollBarPolicy.NEVER
        );
        scrollPane.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-background:transparent;"
        );
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        StackPane shell = new StackPane();
        shell.setPadding(new Insets(28));
        shell.setAlignment(Pos.TOP_CENTER);

        VBox content = new VBox(16);
        content.setMaxWidth(900);

        content.getChildren().addAll(
            buildIntro(role),
            buildGuide(
                "Finding the right tutor",
                "Use Find Teachers to search by subject, level and rating. " +
                "Smart Match can rank verified tutors using your learning needs."
            ),
            buildGuide(
                "Booking a session",
                "Open a tutor profile, select an available session and enrol. " +
                "Your booking then appears on the student dashboard."
            ),
            buildGuide(
                "Payments",
                "The current school-project version uses a simulated payment ledger. " +
                "A real Mobile Money gateway is documented as a future integration."
            ),
            buildGuide(
                "Tutor verification",
                "Tutors upload qualifications and remain pending until an administrator verifies them."
            ),
            buildGuide(
                "Ratings and reviews",
                "Students can rate tutors after participating in lessons. Ratings improve tutor discovery and trust."
            ),
            buildFeatureCard()
        );

        shell.getChildren().add(content);
        scrollPane.setContent(shell);
        root.getChildren().addAll(header, scrollPane);
        overlay.getChildren().add(root);
        return overlay;
    }

    private VBox buildIntro(String role) {
        VBox box = card();
        Label title = UIFactory.heading(
            "Welcome, " + capitalize(role),
            20
        );
        Label body = new Label(
            "EduLink GH brings tutor discovery, session booking, payments, " +
            "reviews and administration into one organised Ghana-focused platform."
        );
        body.setWrapText(true);
        body.setStyle(
            "-fx-text-fill:#61758A;" +
            "-fx-font-size:13px;"
        );
        box.getChildren().addAll(title, body);
        return box;
    }

    private VBox buildGuide(String titleText, String bodyText) {
        VBox box = card();
        Label title = UIFactory.boldLabel(
            titleText,
            AppColors.NAVY,
            15
        );
        Label body = new Label(bodyText);
        body.setWrapText(true);
        body.setStyle(
            "-fx-text-fill:#61758A;" +
            "-fx-font-size:12.5px;"
        );
        box.getChildren().addAll(title, body);
        return box;
    }

    private VBox buildFeatureCard() {
        VBox box = card();
        box.setStyle(
            box.getStyle() +
            "-fx-border-color:" + AppColors.GOLD + "66;"
        );

        Label title = UIFactory.boldLabel(
            "Creative project features",
            AppColors.NAVY,
            16
        );
        Label body = new Label(
            "• Smart Tutor Match\n" +
            "• Primary, JHS, SHS, BECE, WASSCE and University support\n" +
            "• Tutor qualification verification\n" +
            "• Booking lifecycle and simulated Mobile Money payments\n" +
            "• Student, tutor and administrator dashboards\n" +
            "• Persistent light and dark themes"
        );
        body.setWrapText(true);
        body.setStyle(
            "-fx-text-fill:#61758A;" +
            "-fx-font-size:13px;" +
            "-fx-line-spacing:5px;"
        );
        box.getChildren().addAll(title, body);
        return box;
    }

    private VBox card() {
        VBox box = new VBox(9);
        box.setPadding(new Insets(20));
        box.setMaxWidth(Double.MAX_VALUE);
        box.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:16;" +
            "-fx-border-color:#E6ECF2;" +
            "-fx-border-width:1;" +
            "-fx-border-radius:16;" +
            "-fx-effect:dropshadow(gaussian,rgba(16,42,67,0.06),16,0,0,3);"
        );
        return box;
    }

    private String capitalize(String value) {
        if (value == null || value.isBlank()) {
            return "User";
        }
        return value.substring(0, 1).toUpperCase() +
            value.substring(1).toLowerCase();
    }
}
