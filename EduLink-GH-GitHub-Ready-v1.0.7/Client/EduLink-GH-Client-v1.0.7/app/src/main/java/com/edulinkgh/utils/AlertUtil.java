package com.edulinkgh.utils;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;

public final class AlertUtil {

    private static final String INLINE_TOAST_ID =
        "edulink-inline-toast";

    private AlertUtil() {
        // Utility class
    }

    public enum Type {
        SUCCESS,
        ERROR,
        INFO,
        WARNING
    }

    public static void show(
        Stage stage,
        String message,
        Type type
    ) {
        ToastTheme theme = themeFor(type);
        HBox toast = createToast(message, theme, null);

        Popup popup = new Popup();
        popup.getContent().add(toast);
        popup.setAutoHide(true);

        double width = 390;
        double x =
            stage.getX() +
            Math.max(20, stage.getWidth() - width - 28);

        double y =
            stage.getY() + 72;

        popup.show(stage, x, y);

        SequentialTransition animation =
            createPopupAnimation(toast);

        animation.setOnFinished(event ->
            popup.hide()
        );

        animation.play();
    }

    /**
     * Shows a compact toast over a StackPane.
     * The toast has a fixed preferred height so it cannot stretch vertically.
     */
    public static void showInline(
        StackPane overlay,
        String message,
        Type type
    ) {
        if (overlay == null) {
            return;
        }

        removeExistingToast(overlay);

        ToastTheme theme = themeFor(type);

        final HBox[] toastHolder = new HBox[1];

        Button closeButton = createCloseButton(() -> {
            HBox toast = toastHolder[0];
            if (toast != null) {
                overlay.getChildren().remove(toast);
            }
        });

        HBox toast = createToast(
            message,
            theme,
            closeButton
        );

        toastHolder[0] = toast;
        toast.setId(INLINE_TOAST_ID);

        /*
         * This is the important layout fix:
         * StackPane normally stretches resizable children.
         */
        toast.setMinHeight(Region.USE_PREF_SIZE);
        toast.setPrefHeight(Region.USE_COMPUTED_SIZE);
        toast.setMaxHeight(Region.USE_PREF_SIZE);

        toast.setMinWidth(300);
        toast.setPrefWidth(390);
        toast.setMaxWidth(420);

        StackPane.setAlignment(
            toast,
            Pos.TOP_RIGHT
        );

        StackPane.setMargin(
            toast,
            new Insets(24, 24, 0, 24)
        );

        overlay.getChildren().add(toast);

        SequentialTransition animation =
            createInlineAnimation(toast);

        animation.setOnFinished(event ->
            overlay.getChildren().remove(toast)
        );

        closeButton.setOnAction(event -> {
            animation.stop();
            overlay.getChildren().remove(toast);
        });

        animation.play();
    }

    private static HBox createToast(
        String message,
        ToastTheme theme,
        Button closeButton
    ) {
        HBox toast = new HBox(12);
        toast.setAlignment(Pos.CENTER_LEFT);
        toast.setPadding(
            new Insets(14, 14, 14, 14)
        );

        toast.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:14;" +
            "-fx-border-color:" +
            theme.accentColor() +
            " transparent transparent " +
            theme.accentColor() +
            ";" +
            "-fx-border-width:1 1 1 5;" +
            "-fx-border-radius:14;" +
            "-fx-effect:dropshadow(" +
            "gaussian,rgba(15,35,55,0.20),18,0,0,5" +
            ");"
        );

        StackPane iconCircle = new StackPane();
        iconCircle.setMinSize(34, 34);
        iconCircle.setPrefSize(34, 34);
        iconCircle.setMaxSize(34, 34);
        iconCircle.setStyle(
            "-fx-background-color:" +
            theme.softColor() +
            ";" +
            "-fx-background-radius:17;"
        );

        Label icon = new Label(theme.icon());
        icon.setFont(Font.font(16));
        icon.setStyle(
            "-fx-text-fill:" +
            theme.accentColor() +
            ";"
        );

        iconCircle.getChildren().add(icon);

        VBox textBox = new VBox(2);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        Label title = new Label(theme.title());
        title.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                13
            )
        );
        title.setStyle(
            "-fx-text-fill:#17324D;"
        );

        Label body = new Label(
            message == null || message.isBlank()
                ? "Something went wrong."
                : message
        );

        body.setFont(Font.font(12));
        body.setStyle(
            "-fx-text-fill:#5F6F7F;"
        );
        body.setWrapText(true);
        body.setMaxWidth(300);

        textBox.getChildren().addAll(
            title,
            body
        );

        toast.getChildren().addAll(
            iconCircle,
            textBox
        );

        if (closeButton != null) {
            toast.getChildren().add(closeButton);
        }

        return toast;
    }

    private static Button createCloseButton(
        Runnable onClose
    ) {
        Button close = new Button("×");
        close.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                17
            )
        );

        close.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-text-fill:#8A98A6;" +
            "-fx-padding:0 2 0 8;" +
            "-fx-cursor:hand;"
        );

        close.setMinWidth(24);
        close.setPrefWidth(24);
        close.setMaxWidth(24);

        close.setOnAction(event -> onClose.run());

        return close;
    }

    private static SequentialTransition createInlineAnimation(
        HBox toast
    ) {
        toast.setOpacity(0);
        toast.setTranslateX(36);

        FadeTransition fadeIn =
            new FadeTransition(
                Duration.millis(220),
                toast
            );
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);

        TranslateTransition slideIn =
            new TranslateTransition(
                Duration.millis(220),
                toast
            );
        slideIn.setFromX(36);
        slideIn.setToX(0);

        ParallelTransition enter =
            new ParallelTransition(
                fadeIn,
                slideIn
            );

        PauseTransition hold =
            new PauseTransition(
                Duration.millis(3600)
            );

        FadeTransition fadeOut =
            new FadeTransition(
                Duration.millis(260),
                toast
            );
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);

        TranslateTransition slideOut =
            new TranslateTransition(
                Duration.millis(260),
                toast
            );
        slideOut.setFromX(0);
        slideOut.setToX(20);

        ParallelTransition exit =
            new ParallelTransition(
                fadeOut,
                slideOut
            );

        return new SequentialTransition(
            enter,
            hold,
            exit
        );
    }

    private static SequentialTransition createPopupAnimation(
        HBox toast
    ) {
        toast.setOpacity(0);

        FadeTransition fadeIn =
            new FadeTransition(
                Duration.millis(220),
                toast
            );
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);

        PauseTransition hold =
            new PauseTransition(
                Duration.millis(3200)
            );

        FadeTransition fadeOut =
            new FadeTransition(
                Duration.millis(260),
                toast
            );
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);

        return new SequentialTransition(
            fadeIn,
            hold,
            fadeOut
        );
    }

    private static void removeExistingToast(
        StackPane overlay
    ) {
        overlay.getChildren().removeIf(node ->
            INLINE_TOAST_ID.equals(node.getId())
        );
    }

    private static ToastTheme themeFor(Type type) {
        return switch (type) {
            case SUCCESS -> new ToastTheme(
                "Success",
                "✓",
                AppColors.GREEN,
                "#EAF8F0"
            );

            case ERROR -> new ToastTheme(
                "Something went wrong",
                "!",
                AppColors.CORAL,
                "#FDEDEA"
            );

            case WARNING -> new ToastTheme(
                "Please check",
                "!",
                AppColors.GOLD,
                "#FFF6E3"
            );

            case INFO -> new ToastTheme(
                "Information",
                "i",
                AppColors.SKY,
                "#EAF6FC"
            );
        };
    }

    private record ToastTheme(
        String title,
        String icon,
        String accentColor,
        String softColor
    ) {
    }
}
