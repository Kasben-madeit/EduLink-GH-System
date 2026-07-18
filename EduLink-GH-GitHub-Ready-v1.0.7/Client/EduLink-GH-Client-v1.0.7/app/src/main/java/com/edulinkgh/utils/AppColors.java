package com.edulinkgh.utils;

import javafx.scene.paint.Color;

/** Cohesive EduLink GH colour system. */
public final class AppColors {

    private AppColors() {
    }

    // Brand palette
    public static final String GREEN      = "#146C43";
    public static final String NAVY       = "#102A43";
    public static final String GOLD       = "#F4B942";
    public static final String CORAL      = "#E45B48";
    public static final String SKY        = "#3A8DCA";

    // Supporting light colours
    public static final String CREAM      = "#FFF8E8";
    public static final String MINT       = "#E3F4EB";
    public static final String LIGHT_GOLD = "#FFF4D8";
    public static final String BG         = "#F7F9FC";
    public static final String WHITE      = "#FFFFFF";
    public static final String GRAY_LIGHT = "#EEF2F6";
    public static final String GRAY_MID   = "#718096";
    public static final String GRAY_DARK  = "#334E68";
    public static final String NAVY2      = "#1F4B67";

    // Dark theme
    public static final String DARK_BG          = "#121A24";
    public static final String DARK_SURFACE     = "#1A2633";
    public static final String DARK_SURFACE_2   = "#22303D";
    public static final String DARK_BORDER      = "#344657";
    public static final String DARK_TEXT        = "#EDF3F8";
    public static final String DARK_MUTED       = "#AAB8C5";
    public static final String DARK_GREEN_SOFT  = "#17392C";
    public static final String DARK_GOLD_SOFT   = "#3B311D";

    public static Color toColor(String hex) {
        return Color.web(hex);
    }

    public static String bg(String hex) {
        return "-fx-background-color: " + hex + ";";
    }

    public static String text(String hex) {
        return "-fx-text-fill: " + hex + ";";
    }

    public static String radius(int radius) {
        return "-fx-background-radius: " + radius + ";";
    }
}
