package com.edulinkgh.utils;

import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

public class SkeletonLoader {

    /** Single shimmer rectangle */
    public static Region shimmer(double w, double h, double radius) {
        Region r = new Region();
        r.setPrefSize(w, h);
        r.setMinHeight(h);
        r.setStyle("-fx-background-color: #E8ECF0; -fx-background-radius: " + radius + ";");
        addShimmer(r);
        return r;
    }

    private static void addShimmer(Region r) {
        FadeTransition ft = new FadeTransition(Duration.millis(900), r);
        ft.setFromValue(1.0); ft.setToValue(0.4);
        ft.setAutoReverse(true); ft.setCycleCount(Animation.INDEFINITE);
        ft.play();
    }

    /** Skeleton card mimicking a teacher card */
    public static VBox teacherCardSkeleton() {
        VBox card = new VBox(12);
        card.setPadding(new Insets(20));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 20;" +
            "-fx-effect: dropshadow(gaussian,rgba(0,0,0,0.06),16,0,0,3);");

        HBox top = new HBox(14);
        Region circle = shimmer(54, 54, 27);
        VBox lines = new VBox(8);
        lines.getChildren().addAll(shimmer(160, 14, 7), shimmer(100, 10, 5));
        top.getChildren().addAll(circle, lines);

        card.getChildren().addAll(top, shimmer(Double.MAX_VALUE, 36, 10), shimmer(Double.MAX_VALUE, 40, 10));
        return card;
    }

    /** Skeleton for a stat tile */
    public static VBox statTileSkeleton() {
        VBox tile = new VBox(8);
        tile.setPadding(new Insets(16));
        tile.setStyle("-fx-background-color: white; -fx-background-radius: 16;");
        tile.getChildren().addAll(shimmer(28, 28, 6), shimmer(80, 18, 6), shimmer(100, 11, 5));
        return tile;
    }

    /** Full page skeleton for dashboards */
    public static VBox dashboardSkeleton() {
        VBox v = new VBox(16);
        v.setPadding(new Insets(20));

        // Banner
        Region banner = shimmer(Double.MAX_VALUE, 140, 20);
        v.getChildren().add(banner);

        // 2-col stats grid
        GridPane grid = new GridPane(); grid.setHgap(12); grid.setVgap(12);
        ColumnConstraints cc = new ColumnConstraints(); cc.setPercentWidth(50);
        grid.getColumnConstraints().addAll(cc, cc);
        for (int i = 0; i < 4; i++) grid.add(statTileSkeleton(), i%2, i/2);
        v.getChildren().add(grid);

        // Cards
        v.getChildren().addAll(teacherCardSkeleton(), teacherCardSkeleton(), teacherCardSkeleton());
        return v;
    }
}
