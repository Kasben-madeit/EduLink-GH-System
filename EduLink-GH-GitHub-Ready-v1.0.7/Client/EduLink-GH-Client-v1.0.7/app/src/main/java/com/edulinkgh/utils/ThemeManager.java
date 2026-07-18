package com.edulinkgh.utils;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.collections.ListChangeListener;
import javafx.collections.WeakListChangeListener;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.paint.Color;

import java.lang.ref.WeakReference;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.prefs.Preferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Application-wide light and dark appearance manager.
 *
 * Every page root is tracked, including cached pages that are temporarily
 * detached from the scene. This prevents a page from keeping its old dark
 * inline styles after the user switches back to light mode.
 */
public final class ThemeManager {

    private static final String PREF_KEY = "appearanceThemeV4";
    private static final String LIGHT = "LIGHT";
    private static final String DARK = "DARK";
    private static final String MANAGED_KEY =
        "edulink.theme.component.managed";

    private static final Preferences PREFS =
        Preferences.userNodeForPackage(ThemeManager.class);

    private static final Map<Node, String> LIGHT_STYLES =
        Collections.synchronizedMap(new WeakHashMap<>());

    private static final Map<Node, ChangeListener<String>> STYLE_LISTENERS =
        Collections.synchronizedMap(new WeakHashMap<>());

    private static final Map<Parent, ListChangeListener<Node>> CHILD_LISTENERS =
        Collections.synchronizedMap(new WeakHashMap<>());

    private static final Set<Node> INTERNAL_STYLE_UPDATES =
        Collections.synchronizedSet(
            Collections.newSetFromMap(
                new WeakHashMap<Node, Boolean>()
            )
        );

    private static final Set<Node> TRACKED_ROOTS =
        Collections.synchronizedSet(
            Collections.newSetFromMap(
                new WeakHashMap<Node, Boolean>()
            )
        );

    private static final Map<String, String> DARK_STYLE_CACHE =
        new ConcurrentHashMap<>();

    private static final ReadOnlyBooleanWrapper DARK_MODE =
        new ReadOnlyBooleanWrapper(
            DARK.equalsIgnoreCase(
                PREFS.get(PREF_KEY, LIGHT)
            )
        );

    private static Scene activeScene;

    private ThemeManager() {
    }

    public static boolean isDarkMode() {
        return DARK_MODE.get();
    }

    public static ReadOnlyBooleanProperty darkModeProperty() {
        return DARK_MODE.getReadOnlyProperty();
    }

    public static void markThemeManaged(Node node) {
        if (node != null) {
            node.getProperties().put(MANAGED_KEY, true);
        }
    }

    public static void initialize(Scene scene) {
        activeScene = scene;
        apply(scene);
    }

    public static void setDarkMode(boolean enabled) {
        if (DARK_MODE.get() == enabled) {
            return;
        }

        DARK_MODE.set(enabled);
        PREFS.put(PREF_KEY, enabled ? DARK : LIGHT);

        if (activeScene != null) {
            installStylesheets(activeScene);
            activeScene.setFill(
                Color.web(
                    enabled
                        ? AppColors.DARK_BG
                        : AppColors.BG
                )
            );
        }

        for (Node root : trackedRootsSnapshot()) {
            if (enabled) {
                applyDarkToNode(root);
            } else {
                restoreLightToNode(root);
            }
        }

        if (
            activeScene != null &&
            activeScene.getRoot() != null
        ) {
            applyToNode(activeScene.getRoot());
        }
    }

    public static void toggle() {
        setDarkMode(!isDarkMode());
    }

    public static void applyToCurrentScene() {
        if (activeScene != null) {
            apply(activeScene);
        }
    }

    public static void apply(Scene scene) {
        if (scene == null) {
            return;
        }

        activeScene = scene;
        installStylesheets(scene);
        scene.setFill(
            Color.web(
                isDarkMode()
                    ? AppColors.DARK_BG
                    : AppColors.BG
            )
        );

        if (scene.getRoot() != null) {
            applyToNode(scene.getRoot());
        }
    }

    /**
     * Applies the currently selected appearance to a page before it is shown.
     * Light mode now actively restores a cached page instead of doing nothing.
     */
    public static void applyToNode(Node node) {
        if (node == null) {
            return;
        }

        TRACKED_ROOTS.add(node);

        if (isDarkMode()) {
            applyDarkToNode(node);
        } else {
            restoreLightToNode(node);
        }
    }

    public static void applyToNodeAsync(Node node) {
        applyToNode(node);
    }

    private static List<Node> trackedRootsSnapshot() {
        synchronized (TRACKED_ROOTS) {
            return new ArrayList<>(TRACKED_ROOTS);
        }
    }

    private static void prepareLightNode(Node node) {
        if (node == null) {
            return;
        }

        if (!isThemeManaged(node)) {
            observeStyleChanges(node);
            LIGHT_STYLES.putIfAbsent(
                node,
                normalizeStyle(node.getStyle())
            );
        }

        if (node instanceof Parent parent) {
            observeAddedChildren(parent);
            for (Node child : parent.getChildrenUnmodifiable()) {
                prepareLightNode(child);
            }
        }
    }

    private static void applyDarkToNode(Node node) {
        if (node == null) {
            return;
        }

        if (!isThemeManaged(node)) {
            observeStyleChanges(node);

            String currentStyle = normalizeStyle(node.getStyle());
            LIGHT_STYLES.putIfAbsent(node, currentStyle);

            String lightStyle = LIGHT_STYLES.getOrDefault(
                node,
                currentStyle
            );

            String darkStyle = DARK_STYLE_CACHE.computeIfAbsent(
                lightStyle,
                ThemeManager::toDarkStyle
            );

            setStyleInternally(node, darkStyle);
        }

        if (node instanceof Parent parent) {
            observeAddedChildren(parent);
            for (Node child : parent.getChildrenUnmodifiable()) {
                applyDarkToNode(child);
            }
        }
    }

    private static void restoreLightToNode(Node node) {
        if (node == null) {
            return;
        }

        if (!isThemeManaged(node)) {
            observeStyleChanges(node);

            String lightStyle = LIGHT_STYLES.get(node);
            if (lightStyle == null) {
                lightStyle = normalizeStyle(node.getStyle());
                LIGHT_STYLES.put(node, lightStyle);
            } else {
                setStyleInternally(node, lightStyle);
            }
        }

        if (node instanceof Parent parent) {
            observeAddedChildren(parent);
            for (Node child : parent.getChildrenUnmodifiable()) {
                restoreLightToNode(child);
            }
        }
    }

    private static void observeStyleChanges(Node node) {
        synchronized (STYLE_LISTENERS) {
            if (STYLE_LISTENERS.containsKey(node)) {
                return;
            }

            WeakReference<Node> nodeReference =
                new WeakReference<>(node);

            ChangeListener<String> listener =
                (observable, oldStyle, newStyle) -> {
                    Node target = nodeReference.get();

                    if (
                        target == null ||
                        isInternalStyleUpdate(target) ||
                        isThemeManaged(target)
                    ) {
                        return;
                    }

                    String lightStyle = normalizeStyle(newStyle);
                    LIGHT_STYLES.put(target, lightStyle);

                    if (isDarkMode()) {
                        String darkStyle =
                            DARK_STYLE_CACHE.computeIfAbsent(
                                lightStyle,
                                ThemeManager::toDarkStyle
                            );
                        setStyleInternally(target, darkStyle);
                    }
                };

            STYLE_LISTENERS.put(node, listener);
            node.styleProperty().addListener(
                new WeakChangeListener<>(listener)
            );
        }
    }

    private static void observeAddedChildren(Parent parent) {
        synchronized (CHILD_LISTENERS) {
            if (CHILD_LISTENERS.containsKey(parent)) {
                return;
            }

            ListChangeListener<Node> listener = change -> {
                while (change.next()) {
                    if (!change.wasAdded()) {
                        continue;
                    }

                    for (Node added : change.getAddedSubList()) {
                        if (isDarkMode()) {
                            applyDarkToNode(added);
                        } else {
                            prepareLightNode(added);
                        }
                    }
                }
            };

            CHILD_LISTENERS.put(parent, listener);
            parent.getChildrenUnmodifiable().addListener(
                new WeakListChangeListener<>(listener)
            );
        }
    }

    private static void setStyleInternally(
        Node node,
        String style
    ) {
        String safeStyle = normalizeStyle(style);

        if (safeStyle.equals(normalizeStyle(node.getStyle()))) {
            return;
        }

        INTERNAL_STYLE_UPDATES.add(node);
        try {
            node.setStyle(safeStyle);
        } finally {
            INTERNAL_STYLE_UPDATES.remove(node);
        }
    }

    private static boolean isInternalStyleUpdate(Node node) {
        return INTERNAL_STYLE_UPDATES.contains(node);
    }

    private static boolean isThemeManaged(Node node) {
        return Boolean.TRUE.equals(
            node.getProperties().get(MANAGED_KEY)
        );
    }

    private static String normalizeStyle(String style) {
        return style == null ? "" : style;
    }

    private static void installStylesheets(Scene scene) {
        scene.getStylesheets().clear();

        URL base = ThemeManager.class.getResource(
            "/com/edulinkgh/css/main.css"
        );
        if (base != null) {
            scene.getStylesheets().add(base.toExternalForm());
        }

        if (isDarkMode()) {
            URL dark = ThemeManager.class.getResource(
                "/com/edulinkgh/css/dark.css"
            );
            if (dark != null) {
                scene.getStylesheets().add(dark.toExternalForm());
            }
        }
    }

    private static String toDarkStyle(String style) {
        if (style == null || style.isBlank()) {
            return style == null ? "" : style;
        }

        String result = style;

        for (String lightBackground : new String[]{
            "white", "#ffffff", "#f7f9fc", "#f4f6fa",
            "#fafafa", "#f8f8f8", "#f5f8fa", "#eef2f6",
            "#f0f0f0", "#fafcff", "#fafcfd", "#f8f9fa",
            "#f8fafc", "#f4f6f8", "#e8ecf0", "#e7edf3",
            "#e8e8e8", "#e6ecf2", "rgba(255,255,255,0.96)"
        }) {
            result = replaceColorProperty(
                result,
                "-fx-background-color",
                lightBackground,
                "#f7f9fc".equalsIgnoreCase(lightBackground) ||
                "#f4f6fa".equalsIgnoreCase(lightBackground)
                    ? AppColors.DARK_BG
                    : AppColors.DARK_SURFACE
            );
        }

        result = replaceColorProperty(
            result,
            "-fx-background-color",
            "#e3f4eb",
            AppColors.DARK_GREEN_SOFT
        );
        result = replaceColorProperty(
            result,
            "-fx-background-color",
            "#f0fbf5",
            AppColors.DARK_GREEN_SOFT
        );
        result = replaceColorProperty(
            result,
            "-fx-background-color",
            "#fff4d8",
            AppColors.DARK_GOLD_SOFT
        );
        result = replaceColorProperty(
            result,
            "-fx-background-color",
            "#fff8e8",
            AppColors.DARK_GOLD_SOFT
        );

        for (String lightBorder : new String[]{
            "#eeeeee", "#f0f0f0", "#f5f5f5", "#e8e8e8",
            "#e8edf5", "#e6ecf2", "#e5ecf2", "#e0e0e0",
            "#dce5ee", "#d0d8e8", "#cccccc", "#b8dfc9",
            "#cfdae4"
        }) {
            result = replaceColorProperty(
                result,
                "-fx-border-color",
                lightBorder,
                AppColors.DARK_BORDER
            );
        }

        for (String darkText : new String[]{
            "#0d1b40", "#102a43", "#17324d", "#1a2d6b",
            "#1f4b67", "#334e68", "#444444"
        }) {
            result = replaceColorProperty(
                result,
                "-fx-text-fill",
                darkText,
                AppColors.DARK_TEXT
            );
        }

        for (String muted : new String[]{
            "#555", "#555555", "#5f6f7f", "#61758a", "#666",
            "#666666", "#718096", "#777777", "#8796a5", "#888",
            "#888888", "#8a98a6", "#9aa8b6", "#9baac7",
            "#a7b4c1", "#aaaaaa", "#bbbbbb", "#cccccc", "#7f91a3"
        }) {
            result = replaceColorProperty(
                result,
                "-fx-text-fill",
                muted,
                AppColors.DARK_MUTED
            );
        }

        return result;
    }

    private static String replaceColorProperty(
        String source,
        String property,
        String oldColor,
        String newColor
    ) {
        String regex =
            "(?i)" +
            Pattern.quote(property) +
            "\\s*:\\s*" +
            Pattern.quote(oldColor);

        return source.replaceAll(
            regex,
            Matcher.quoteReplacement(property + ":" + newColor)
        );
    }
}
