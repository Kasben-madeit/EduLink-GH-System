package com.edulinkgh.utils;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Window;

import java.util.Optional;

/** Branded six-digit email verification dialog used throughout the app. */
public final class OtpDialog {

    public enum Action {
        VERIFY,
        RESEND,
        CANCEL
    }

    public record Result(Action action, String code) {
    }

    private OtpDialog() {
    }

    public static Result show(
        Window owner,
        String title,
        String subtitle,
        String destination,
        String verifyButtonText
    ) {
        Dialog<ButtonType> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setResizable(false);

        ButtonType verifyType = new ButtonType(
            verifyButtonText,
            ButtonBar.ButtonData.OK_DONE
        );
        ButtonType resendType = new ButtonType(
            "Resend Code",
            ButtonBar.ButtonData.OTHER
        );
        dialog.getDialogPane().getButtonTypes().addAll(
            verifyType,
            resendType,
            ButtonType.CANCEL
        );

        StackPane iconCircle = new StackPane();
        iconCircle.setMinSize(54, 54);
        iconCircle.setPrefSize(54, 54);
        iconCircle.setMaxSize(54, 54);
        iconCircle.setStyle(
            "-fx-background-color:" + AppColors.LIGHT_GOLD + ";" +
            "-fx-background-radius:28;"
        );
        Label icon = new Label("✉");
        icon.setFont(Font.font("System", FontWeight.BOLD, 23));
        icon.setStyle("-fx-text-fill:" + AppColors.GOLD + ";");
        iconCircle.getChildren().add(icon);

        Label instruction = new Label(
            "A 6-digit security code was sent to " + destination + "."
        );
        instruction.setWrapText(true);
        instruction.setAlignment(Pos.CENTER);
        instruction.setMaxWidth(390);
        instruction.setStyle(
            "-fx-text-fill:" +
            (ThemeManager.isDarkMode() ? AppColors.DARK_MUTED : AppColors.GRAY_MID) +
            ";-fx-font-size:13px;"
        );

        Label hint = new Label(
            "The code expires in 10 minutes. Check Spam or Junk if it is not in the inbox."
        );
        hint.setWrapText(true);
        hint.setAlignment(Pos.CENTER);
        hint.setMaxWidth(390);
        hint.setStyle("-fx-text-fill:#8A98A6;-fx-font-size:11px;");

        TextField codeField = new TextField();
        codeField.setPromptText("••••••");
        codeField.setAlignment(Pos.CENTER);
        codeField.setMaxWidth(300);
        codeField.setPrefHeight(58);
        codeField.setFont(Font.font("Monospaced", FontWeight.BOLD, 25));
        codeField.setStyle(
            "-fx-letter-spacing:6px;" +
            "-fx-background-color:" +
            (ThemeManager.isDarkMode() ? AppColors.DARK_SURFACE_2 : "#F8FAFC") + ";" +
            "-fx-text-fill:" +
            (ThemeManager.isDarkMode() ? AppColors.DARK_TEXT : AppColors.NAVY) + ";" +
            "-fx-border-color:" + AppColors.GOLD + ";" +
            "-fx-border-width:2;" +
            "-fx-border-radius:14;" +
            "-fx-background-radius:14;" +
            "-fx-padding:12;"
        );

        Label validation = new Label("Enter the complete 6-digit code.");
        validation.setVisible(false);
        validation.setManaged(false);
        validation.setStyle(
            "-fx-text-fill:" + AppColors.CORAL + ";" +
            "-fx-font-size:11px;-fx-font-weight:bold;"
        );

        codeField.textProperty().addListener((observable, oldValue, newValue) -> {
            String digits = newValue.replaceAll("[^0-9]", "");
            if (digits.length() > 6) {
                digits = digits.substring(0, 6);
            }
            if (!digits.equals(newValue)) {
                codeField.setText(digits);
            }
            validation.setVisible(false);
            validation.setManaged(false);
        });

        VBox content = new VBox(
            12,
            iconCircle,
            instruction,
            hint,
            codeField,
            validation
        );
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(4, 0, 10, 0));
        content.setPrefWidth(430);
        dialog.getDialogPane().setContent(content);

        Button verifyButton = (Button) dialog.getDialogPane().lookupButton(verifyType);
        verifyButton.setDefaultButton(true);
        verifyButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (codeField.getText().length() != 6) {
                validation.setVisible(true);
                validation.setManaged(true);
                codeField.requestFocus();
                event.consume();
            }
        });

        ProfessionalDialog.apply(
            dialog,
            title,
            subtitle,
            AppColors.GOLD,
            500
        );

        Platform.runLater(codeField::requestFocus);
        Optional<ButtonType> selected = dialog.showAndWait();

        if (selected.isEmpty() || selected.get() == ButtonType.CANCEL) {
            return new Result(Action.CANCEL, "");
        }
        if (selected.get() == resendType) {
            return new Result(Action.RESEND, "");
        }
        return new Result(Action.VERIFY, codeField.getText());
    }
}
