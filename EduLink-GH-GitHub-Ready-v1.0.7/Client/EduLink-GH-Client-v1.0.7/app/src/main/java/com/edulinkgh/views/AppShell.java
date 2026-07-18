package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.ThemeManager;
import com.edulinkgh.utils.UIFactory;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared desktop shell for student, teacher and administrator dashboards.
 *
 * Dashboard pages are cached after first creation so switching between
 * sidebar items does not rebuild the complete interface every time.
 */
public class AppShell {

    private static final double SIDEBAR_WIDTH = 224;

    private final String role;
    private final Map<String, Button> navigationButtons =
        new LinkedHashMap<>();
    private final Map<String, ScrollPane> pageCache =
        new HashMap<>();

    private String activeTab;
    private BorderPane root;

    public AppShell(String role) {
        this.role = role == null
            ? "student"
            : role.toLowerCase();

        if ("teacher".equals(this.role)) {
            activeTab = "teacher";
        } else if ("admin".equals(this.role)) {
            activeTab = "admin";
        } else {
            activeTab = "student";
        }
    }

    public Parent getView() {
        if (root != null) {
            return root;
        }

        root = new BorderPane();
        root.setMinSize(900, 650);
        root.setPrefSize(1180, 780);
        root.setStyle(
            "-fx-background-color:" + AppColors.BG + ";"
        );

        root.setLeft(buildSidebar());
        switchTo(activeTab);
        return root;
    }

    private String[][] tabsForRole() {
        if ("teacher".equals(role)) {
            return new String[][]{
                {"teacher", "My Sessions", "S", "Manage classes and learners"}
            };
        }

        if ("admin".equals(role)) {
            return new String[][]{
                {"admin", "Admin Dashboard", "A", "Verify tutors and monitor activity"}
            };
        }

        return new String[][]{
            {"student", "Dashboard", "H", "Learning overview"},
            {"find", "Find Tutors", "T", "Search and compare tutors"},
            {"match", "Smart Match", "M", "Get personalised recommendations"}
        };
    }

    private VBox buildSidebar() {
        navigationButtons.clear();

        VBox sidebar = new VBox(10);
        sidebar.setMinWidth(SIDEBAR_WIDTH);
        sidebar.setPrefWidth(SIDEBAR_WIDTH);
        sidebar.setMaxWidth(SIDEBAR_WIDTH);
        sidebar.setPadding(new Insets(22, 14, 18, 14));
        sidebar.setStyle(
            "-fx-background-color:white;" +
            "-fx-border-color:#E5ECF2;" +
            "-fx-border-width:0 1 0 0;"
        );

        HBox brand = new HBox(11);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 6, 16, 6));

        StackPane logo = new StackPane();
        logo.setMinSize(42, 42);
        logo.setPrefSize(42, 42);
        logo.setMaxSize(42, 42);
        logo.setStyle(
            "-fx-background-color:" + AppColors.GREEN + ";" +
            "-fx-background-radius:12;" +
            "-fx-effect:dropshadow(gaussian,rgba(20,108,67,0.20),12,0,0,3);"
        );

        Label logoText = new Label("EL");
        logoText.setFont(
            Font.font("System", FontWeight.BOLD, 13)
        );
        logoText.setStyle("-fx-text-fill:white;");
        logo.getChildren().add(logoText);

        VBox brandCopy = new VBox(1);
        brandCopy.getChildren().addAll(
            UIFactory.boldLabel(
                "EduLink GH",
                AppColors.NAVY,
                15
            ),
            UIFactory.subLabel(
                "Learning made simpler",
                "#718096",
                9
            )
        );

        brand.getChildren().addAll(logo, brandCopy);

        Label menuLabel = new Label("WORKSPACE");
        menuLabel.setFont(
            Font.font("System", FontWeight.BOLD, 10)
        );
        menuLabel.setStyle(
            "-fx-text-fill:#9AA8B6;" +
            "-fx-padding:4 8 4 8;"
        );

        VBox navigation = new VBox(7);
        for (String[] tab : tabsForRole()) {
            Button button = buildNavigationButton(tab);
            navigationButtons.put(tab[0], button);
            navigation.getChildren().add(button);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox utilitySection = new VBox(7);
        utilitySection.getChildren().addAll(
            buildUtilityButton(
                "N",
                "Notifications",
                "View reminders and updates",
                () -> MainApp.setScene(
                    new NotificationsPanel().getView(
                        MainApp.backAction()
                    )
                )
            ),
            buildUtilityButton(
                "S",
                "Settings",
                "Theme, account and support",
                () -> MainApp.setScene(
                    new SettingsPage().getView(
                        role,
                        MainApp.backAction()
                    )
                )
            )
        );

        VBox accountCard = new VBox(3);
        accountCard.setPadding(new Insets(12));
        accountCard.setStyle(
            "-fx-background-color:#F5F8FA;" +
            "-fx-background-radius:12;" +
            "-fx-border-color:#E5ECF2;" +
            "-fx-border-radius:12;"
        );

        String userName = ApiClient.getCurrentUserName();
        if (userName == null || userName.isBlank()) {
            userName = formatRole(role);
        }

        accountCard.getChildren().addAll(
            UIFactory.boldLabel(
                userName,
                AppColors.NAVY,
                12
            ),
            UIFactory.subLabel(
                formatRole(role) + " account",
                "#718096",
                10
            )
        );

        sidebar.getChildren().addAll(
            brand,
            menuLabel,
            navigation,
            spacer,
            utilitySection,
            accountCard
        );

        return sidebar;
    }

    private Button buildNavigationButton(String[] tab) {
        String tabId = tab[0];
        Button button = new Button();

        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setPadding(new Insets(11, 12, 11, 12));
        button.setTooltip(new Tooltip(tab[3]));

        updateNavigationButton(
            button,
            tab,
            tabId.equals(activeTab)
        );

        button.setOnAction(event -> switchTo(tabId));
        return button;
    }

    private void updateNavigationButton(
        Button button,
        String[] tab,
        boolean selected
    ) {
        button.setStyle(navigationStyle(selected));

        StackPane icon = letterIcon(
            tab[2],
            selected ? AppColors.GREEN : "#7F91A3",
            selected ? AppColors.MINT : "#EEF2F6"
        );

        VBox copy = new VBox(1);

        Label title = new Label(tab[1]);
        title.setFont(
            Font.font(
                "System",
                selected
                    ? FontWeight.BOLD
                    : FontWeight.SEMI_BOLD,
                12
            )
        );
        title.setStyle(
            "-fx-text-fill:" +
            (selected ? AppColors.GREEN : AppColors.NAVY) +
            ";"
        );

        Label description = new Label(tab[3]);
        description.setFont(Font.font(9));
        description.setStyle("-fx-text-fill:#8796A5;");

        copy.getChildren().addAll(title, description);

        HBox content = new HBox(10, icon, copy);
        content.setAlignment(Pos.CENTER_LEFT);
        button.setGraphic(content);
    }

    private void refreshNavigationButtons() {
        for (String[] tab : tabsForRole()) {
            Button button = navigationButtons.get(tab[0]);
            if (button != null) {
                updateNavigationButton(
                    button,
                    tab,
                    tab[0].equals(activeTab)
                );
            }
        }
    }

    private Button buildUtilityButton(
        String letter,
        String title,
        String description,
        Runnable action
    ) {
        Button button = new Button();
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setPadding(new Insets(10, 11, 10, 11));
        button.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-background-radius:11;" +
            "-fx-cursor:hand;"
        );

        StackPane icon = letterIcon(
            letter,
            AppColors.NAVY,
            "#EEF2F6"
        );

        VBox copy = new VBox(1);
        copy.getChildren().addAll(
            UIFactory.boldLabel(title, AppColors.NAVY, 11),
            UIFactory.subLabel(description, "#8796A5", 9)
        );

        HBox content = new HBox(10, icon, copy);
        content.setAlignment(Pos.CENTER_LEFT);
        button.setGraphic(content);
        button.setOnAction(event -> action.run());
        return button;
    }

    private StackPane letterIcon(
        String letter,
        String textColor,
        String backgroundColor
    ) {
        StackPane icon = new StackPane();
        icon.setMinSize(30, 30);
        icon.setPrefSize(30, 30);
        icon.setMaxSize(30, 30);
        icon.setStyle(
            "-fx-background-color:" + backgroundColor + ";" +
            "-fx-background-radius:9;"
        );

        Label label = new Label(letter);
        label.setFont(
            Font.font("System", FontWeight.BOLD, 11)
        );
        label.setStyle("-fx-text-fill:" + textColor + ";");
        icon.getChildren().add(label);
        return icon;
    }

    private String navigationStyle(boolean selected) {
        return
            "-fx-background-color:" +
            (selected ? AppColors.MINT : "transparent") +
            ";" +
            "-fx-background-radius:12;" +
            "-fx-border-color:" +
            (selected ? "#B8DFC9" : "transparent") +
            ";" +
            "-fx-border-radius:12;" +
            "-fx-cursor:hand;";
    }

    private void switchTo(String tabId) {
        if (root == null || !isAllowed(tabId)) {
            return;
        }

        if (tabId.equals(activeTab) && root.getCenter() != null) {
            ThemeManager.applyToNode(root.getCenter());
            return;
        }

        activeTab = tabId;
        refreshNavigationButtons();

        ScrollPane view = pageCache.computeIfAbsent(
            tabId,
            this::createPage
        );

        ThemeManager.applyToNode(view);
        root.setCenter(view);
    }

    private ScrollPane createPage(String tabId) {
        if ("teacher".equals(tabId)) {
            return new TeacherDashboard(this).getView();
        }

        if ("admin".equals(tabId)) {
            return new AdminDashboard().getView();
        }

        if ("find".equals(tabId)) {
            return new FindTeachers(this).getView();
        }

        if ("match".equals(tabId)) {
            return new SmartMatchPage(this).getView();
        }

        return new StudentDashboard(this).getView();
    }

    private boolean isAllowed(String tabId) {
        for (String[] tab : tabsForRole()) {
            if (tab[0].equals(tabId)) {
                return true;
            }
        }
        return false;
    }

    private String formatRole(String roleValue) {
        if (roleValue == null || roleValue.isBlank()) {
            return "Student";
        }

        return roleValue.substring(0, 1).toUpperCase() +
            roleValue.substring(1).toLowerCase();
    }


    public void invalidatePage(String tabId) {
        if (tabId != null) {
            pageCache.remove(tabId);
        }
    }

    public void refreshPage(String tabId) {
        invalidatePage(tabId);

        if (
            root != null &&
            tabId != null &&
            tabId.equals(activeTab)
        ) {
            ScrollPane view = createPage(tabId);
            pageCache.put(tabId, view);
            ThemeManager.applyToNode(view);
            root.setCenter(view);
        }
    }

    public void navigateTo(String tabId) {
        switchTo(tabId);
    }

    public String getRole() {
        return role;
    }

    public BorderPane getRoot() {
        return root;
    }
}
