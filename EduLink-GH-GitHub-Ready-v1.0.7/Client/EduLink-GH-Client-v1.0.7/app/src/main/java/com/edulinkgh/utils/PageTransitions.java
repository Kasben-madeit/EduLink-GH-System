package com.edulinkgh.utils;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.util.Duration;

/** Subtle page-entry animations used by the public authentication screens. */
public final class PageTransitions {

    private PageTransitions() {
    }

    public static void playEntrance(Node node) {
        playEntrance(node, 40);
    }

    public static void playEntrance(
        Node node,
        int delayMillis
    ) {
        if (node == null) {
            return;
        }

        Platform.runLater(() -> {
            node.setOpacity(0);
            node.setTranslateY(18);
            node.setScaleX(0.988);
            node.setScaleY(0.988);

            FadeTransition fade =
                new FadeTransition(
                    Duration.millis(360),
                    node
                );
            fade.setFromValue(0);
            fade.setToValue(1);

            TranslateTransition move =
                new TranslateTransition(
                    Duration.millis(420),
                    node
                );
            move.setFromY(18);
            move.setToY(0);

            ScaleTransition scale =
                new ScaleTransition(
                    Duration.millis(420),
                    node
                );
            scale.setFromX(0.988);
            scale.setFromY(0.988);
            scale.setToX(1);
            scale.setToY(1);

            fade.setInterpolator(
                Interpolator.EASE_BOTH
            );
            move.setInterpolator(
                Interpolator.EASE_BOTH
            );
            scale.setInterpolator(
                Interpolator.EASE_BOTH
            );

            ParallelTransition transition =
                new ParallelTransition(
                    fade,
                    move,
                    scale
                );

            transition.setDelay(
                Duration.millis(
                    Math.max(0, delayMillis)
                )
            );

            transition.play();
        });
    }
}
