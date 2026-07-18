package com.edulinkgh.views;

import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.UIFactory;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.http.HttpResponse;

/** Sends user feedback to the central EduLink GH database. */
public class FeedbackPage {

    public Parent getView(Runnable onBack) {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color:" + AppColors.BG + ";");

        VBox root = new VBox();
        VBox header = new VBox(5);
        header.setPadding(new Insets(34, 34, 44, 34));
        header.setStyle("-fx-background-color:linear-gradient(to right," + AppColors.NAVY + "," + AppColors.NAVY2 + ");");

        Button back = new Button("← Back");
        back.setStyle("-fx-background-color:rgba(255,255,255,0.14);-fx-text-fill:white;-fx-background-radius:10;-fx-padding:8 14;");
        back.setOnAction(event -> { if (onBack != null) onBack.run(); });
        Label title = new Label("Send Feedback");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 28));
        title.setStyle("-fx-text-fill:white;");
        Label subtitle = new Label("Share an idea, report a problem or tell us what is working well.");
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-text-fill:#D2DEE7;-fx-font-size:13px;");
        VBox.setMargin(back, new Insets(0, 0, 14, 0));
        header.getChildren().addAll(back, title, subtitle);

        VBox card = UIFactory.card(26, 28);
        card.setSpacing(14);
        card.setMaxWidth(720);

        Label categoryLabel = UIFactory.boldLabel("Category", AppColors.NAVY, 12);
        ComboBox<String> category = new ComboBox<>();
        category.getItems().addAll(
            "Suggestion",
            "Problem",
            "Tutor or session",
            "Payment",
            "Account and security",
            "Other"
        );
        category.setValue("Suggestion");
        category.setMaxWidth(Double.MAX_VALUE);

        Label messageLabel = UIFactory.boldLabel("Your feedback", AppColors.NAVY, 12);
        TextArea message = new TextArea();
        message.setPromptText("Describe your feedback clearly...");
        message.setWrapText(true);
        message.setPrefRowCount(8);
        message.setMaxWidth(Double.MAX_VALUE);
        message.setStyle("-fx-background-radius:12;-fx-border-radius:12;-fx-border-color:#D8E1EA;");

        Label counter = new Label("0 / 1500");
        counter.setStyle("-fx-text-fill:#8A98A6;-fx-font-size:11px;");
        message.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue.length() > 1500) {
                message.setText(newValue.substring(0, 1500));
            }
            counter.setText(message.getText().length() + " / 1500");
        });

        Button send = UIFactory.primaryBtn("Send Feedback", AppColors.GREEN, "white");
        send.setOnAction(event -> submit(overlay, category, message, send));

        card.getChildren().addAll(
            categoryLabel,
            category,
            messageLabel,
            message,
            counter,
            send
        );

        StackPane content = new StackPane(card);
        content.setAlignment(Pos.TOP_CENTER);
        content.setPadding(new Insets(30, 24, 60, 24));
        VBox.setVgrow(content, Priority.ALWAYS);

        root.getChildren().addAll(header, content);
        overlay.getChildren().add(root);
        return overlay;
    }

    private void submit(
        StackPane overlay,
        ComboBox<String> category,
        TextArea message,
        Button send
    ) {
        String feedback = message.getText().trim();
        if (feedback.length() < 10) {
            AlertUtil.showInline(
                overlay,
                "Please provide at least 10 characters of feedback.",
                AlertUtil.Type.WARNING
            );
            message.requestFocus();
            return;
        }

        send.setDisable(true);
        send.setText("Sending...");
        String body = JsonParser.buildJson(
            "category", category.getValue(),
            "message", feedback
        );

        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.post("/feedback", body);
                Platform.runLater(() -> {
                    send.setDisable(false);
                    send.setText("Send Feedback");
                    if (ApiClient.isSuccess(response)) {
                        message.clear();
                        AlertUtil.showInline(
                            overlay,
                            "Thank you. Your feedback has been submitted.",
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
                    send.setDisable(false);
                    send.setText("Send Feedback");
                    AlertUtil.showInline(
                        overlay,
                        "Feedback could not be sent. Check your connection and try again.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }
}
