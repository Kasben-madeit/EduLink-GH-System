package com.edulinkgh.views;

import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.ReleaseInfo;
import com.edulinkgh.utils.UIFactory;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/** Product information page shown from Settings. */
public class AboutPage {

    public Parent getView(Runnable onBack) {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color:" + AppColors.BG + ";");

        VBox root = new VBox();
        VBox header = header(onBack);

        VBox content = new VBox(18);
        content.setMaxWidth(900);
        content.setPadding(new Insets(28, 28, 60, 28));

        VBox mission = card(
            "Built for learning in Ghana",
            "EduLink GH helps students find verified tutors, book lessons, manage payments and follow their learning activity in one organised platform."
        );

        FlowPane features = new FlowPane(14, 14);
        features.getChildren().addAll(
            feature("Verified Tutors", "Qualification review and clear tutor profiles."),
            feature("Smart Matching", "Recommendations based on subject, level, goal and availability."),
            feature("Secure Accounts", "Email verification, device checks and optional two-factor authentication."),
            feature("Session Management", "Booking, Mobile Money simulation, learning history and reviews."),
            feature("Ghana Focus", "Primary, JHS, SHS, University, BECE and WASSCE support."),
            feature("Accessible Design", "Responsive JavaFX pages, light and dark appearance, and offline startup.")
        );

        VBox technology = card(
            "Technology",
            "The desktop application is written in Java with JavaFX. The central service is written in Java with Spring Boot and stores live data in MySQL."
        );

        Label release = new Label(ReleaseInfo.footerText());
        release.setMaxWidth(Double.MAX_VALUE);
        release.setAlignment(Pos.CENTER);
        release.setPadding(new Insets(16));
        release.setStyle("-fx-text-fill:#718096;-fx-font-size:12px;");

        content.getChildren().addAll(mission, features, technology, release);

        StackPane shell = new StackPane(content);
        shell.setAlignment(Pos.TOP_CENTER);
        ScrollPane scroll = new ScrollPane(shell);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.getChildren().addAll(header, scroll);
        overlay.getChildren().add(root);
        return overlay;
    }

    private VBox header(Runnable onBack) {
        VBox header = new VBox(6);
        header.setPadding(new Insets(34, 34, 42, 34));
        header.setStyle(
            "-fx-background-color:linear-gradient(to right," + AppColors.NAVY + "," + AppColors.NAVY2 + ");"
        );
        Button back = new Button("← Back");
        back.setStyle("-fx-background-color:rgba(255,255,255,0.14);-fx-text-fill:white;-fx-background-radius:10;-fx-padding:8 14;");
        back.setOnAction(event -> { if (onBack != null) onBack.run(); });
        Label title = new Label("About " + ReleaseInfo.APP_NAME);
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 28));
        title.setStyle("-fx-text-fill:white;");
        Label subtitle = new Label(ReleaseInfo.MOTTO);
        subtitle.setStyle("-fx-text-fill:#D2DEE7;-fx-font-size:13px;");
        VBox.setMargin(back, new Insets(0, 0, 14, 0));
        header.getChildren().addAll(back, title, subtitle);
        return header;
    }

    private VBox card(String title, String body) {
        VBox card = UIFactory.card(22, 24);
        card.setSpacing(8);
        Label heading = UIFactory.heading(title, 18);
        Label description = new Label(body);
        description.setWrapText(true);
        description.setStyle("-fx-text-fill:#5F6F7F;-fx-font-size:13px;");
        card.getChildren().addAll(heading, description);
        return card;
    }

    private VBox feature(String title, String body) {
        VBox card = card(title, body);
        card.setPrefWidth(280);
        card.setMaxWidth(280);
        return card;
    }
}
