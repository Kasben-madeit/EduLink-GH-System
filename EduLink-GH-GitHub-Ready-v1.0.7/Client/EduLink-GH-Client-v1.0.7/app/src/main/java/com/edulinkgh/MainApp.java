package com.edulinkgh;

import com.edulinkgh.utils.ThemeManager;
import com.edulinkgh.utils.ReleaseInfo;
import com.edulinkgh.utils.RegistrationDraft;
import com.edulinkgh.utils.ThemeSelector;
import com.edulinkgh.views.SplashScreen;

import javafx.application.Application;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.ArrayDeque;
import java.util.Deque;

public class MainApp extends Application {

    private static final int MAX_HISTORY = 30;

    public static Stage primaryStage;

    /**
     * Stores complete scene roots rather than rebuilding pages.
     * This preserves the exact previous page, entered form values,
     * scroll position and selected tab.
     */
    private static final Deque<Parent> NAVIGATION_HISTORY =
        new ArrayDeque<>();

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        NAVIGATION_HISTORY.clear();

        Rectangle2D screen =
            Screen.getPrimary().getVisualBounds();

        double initialWidth = Math.min(
            1240,
            screen.getWidth() * 0.90
        );

        double initialHeight = Math.min(
            860,
            screen.getHeight() * 0.90
        );

        stage.setTitle(
            ReleaseInfo.APP_NAME +
                " v" +
                ReleaseInfo.CLIENT_BUILD +
                " — " +
                ReleaseInfo.MOTTO
        );

        stage.setMinWidth(
            Math.min(900, screen.getWidth())
        );

        stage.setMinHeight(
            Math.min(680, screen.getHeight())
        );

        Scene scene = new Scene(
            wrapPage(
                new SplashScreen().getView()
            ),
            initialWidth,
            initialHeight
        );

        ThemeManager.initialize(scene);

        stage.setOnCloseRequest(
            event ->
                RegistrationDraft.get().clear()
        );

        stage.setScene(scene);
        stage.centerOnScreen();
        stage.show();
    }

    @Override
    public void stop() {
        RegistrationDraft.get().clear();
        NAVIGATION_HISTORY.clear();
    }

    /**
     * Opens a page and remembers the complete current page.
     */
    public static void setScene(Parent page) {
        Scene scene = requireScene();
        Parent currentRoot = scene.getRoot();

        if (currentRoot != null) {
            NAVIGATION_HISTORY.push(currentRoot);

            while (
                NAVIGATION_HISTORY.size() >
                MAX_HISTORY
            ) {
                NAVIGATION_HISTORY.removeLast();
            }
        }

        showRoot(
            scene,
            wrapPage(page),
            false
        );
    }

    /**
     * Opens a page as a fresh navigation starting point.
     * Used after login and logout so Back cannot return to an
     * authentication page or a previous user's workspace.
     */
    public static void replaceScene(Parent page) {
        NAVIGATION_HISTORY.clear();

        showRoot(
            requireScene(),
            wrapPage(page),
            false
        );
    }

    /**
     * Restores the exact page that was open previously.
     */
    public static void goBack() {
        if (NAVIGATION_HISTORY.isEmpty()) {
            return;
        }

        showRoot(
            requireScene(),
            NAVIGATION_HISTORY.pop(),
            true
        );
    }

    public static boolean canGoBack() {
        return !NAVIGATION_HISTORY.isEmpty();
    }

    public static Runnable backAction() {
        return MainApp::goBack;
    }

    private static Scene requireScene() {
        if (
            primaryStage == null ||
            primaryStage.getScene() == null
        ) {
            throw new IllegalStateException(
                "The application window is not ready."
            );
        }

        return primaryStage.getScene();
    }

    private static void showRoot(
        Scene scene,
        Parent root,
        boolean backwards
    ) {
        Parent previous = scene.getRoot();

        if (previous == null || previous == root) {
            scene.setRoot(root);
            ThemeManager.apply(scene);
            return;
        }

        StackPane transitionLayer = new StackPane(
            previous,
            root
        );

        root.setOpacity(0);
        root.setTranslateX(backwards ? -36 : 36);
        previous.setTranslateX(0);

        scene.setRoot(transitionLayer);
        ThemeManager.apply(scene);

        FadeTransition fadeIn = new FadeTransition(
            Duration.millis(220),
            root
        );
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.setInterpolator(Interpolator.EASE_BOTH);

        TranslateTransition slideIn = new TranslateTransition(
            Duration.millis(240),
            root
        );
        slideIn.setFromX(backwards ? -36 : 36);
        slideIn.setToX(0);
        slideIn.setInterpolator(Interpolator.EASE_BOTH);

        FadeTransition fadeOut = new FadeTransition(
            Duration.millis(180),
            previous
        );
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0.55);

        TranslateTransition slideOut = new TranslateTransition(
            Duration.millis(240),
            previous
        );
        slideOut.setFromX(0);
        slideOut.setToX(backwards ? 24 : -24);
        slideOut.setInterpolator(Interpolator.EASE_BOTH);

        ParallelTransition transition = new ParallelTransition(
            fadeIn,
            slideIn,
            fadeOut,
            slideOut
        );

        transition.setOnFinished(event -> {
            previous.setOpacity(1);
            previous.setTranslateX(0);
            root.setOpacity(1);
            root.setTranslateX(0);
            scene.setRoot(root);
            ThemeManager.apply(scene);
        });

        transition.play();
    }

    private static Parent wrapPage(Parent page) {
        BorderPane frame = new BorderPane();
        frame.getStyleClass().add("app-frame");

        if (page instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
            region.setMaxHeight(Double.MAX_VALUE);
        }

        HBox appearanceBar = new HBox();
        appearanceBar.getStyleClass().add(
            "appearance-toolbar"
        );
        appearanceBar.setAlignment(
            Pos.CENTER_RIGHT
        );
        appearanceBar.setPadding(
            new Insets(6, 16, 6, 16)
        );
        appearanceBar.setMinHeight(46);
        appearanceBar.setPrefHeight(46);
        appearanceBar.setMaxHeight(46);

        var themeButton =
            ThemeSelector.create();

        appearanceBar.getChildren()
            .add(themeButton);

        frame.setTop(appearanceBar);
        frame.setCenter(page);

        return frame;
    }

    public static void main(String[] args) {
        System.setProperty(
            "prism.allowhidpi",
            "true"
        );
        System.setProperty(
            "prism.lcdtext",
            "true"
        );
        launch(args);
    }
}
