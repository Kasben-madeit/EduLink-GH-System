package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.ConnectionMonitor;
import com.edulinkgh.utils.ClientUpdateService;
import com.edulinkgh.utils.RegistrationDraft;
import com.edulinkgh.utils.ReleaseInfo;
import com.edulinkgh.utils.UIFactory;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

/** First screen shown when EduLink GH opens. */
public class SplashScreen {

    public Parent getView() {
        StackPane root = new StackPane();
        root.setMinSize(900, 650);
        root.setStyle(
            "-fx-background-color:" + AppColors.NAVY + ";"
        );

        Stop[] backgroundStops = {
            new Stop(0, Color.web(AppColors.NAVY)),
            new Stop(0.58, Color.web("#163E4D")),
            new Stop(1, Color.web(AppColors.GREEN))
        };

        root.setBackground(
            new Background(
                new BackgroundFill(
                    new LinearGradient(
                        0,
                        0,
                        1,
                        1,
                        true,
                        CycleMethod.NO_CYCLE,
                        backgroundStops
                    ),
                    CornerRadii.EMPTY,
                    Insets.EMPTY
                )
            )
        );

        HBox hero = new HBox(54);
        hero.setAlignment(Pos.CENTER);
        hero.setPadding(new Insets(46));
        hero.setMaxWidth(1120);

        VBox copy = new VBox(0);
        copy.setAlignment(Pos.CENTER_LEFT);
        copy.setMaxWidth(570);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox brand = new HBox(12);
        brand.setAlignment(Pos.CENTER_LEFT);

        StackPane logo = new StackPane();
        logo.setMinSize(58, 58);
        logo.setPrefSize(58, 58);
        logo.setMaxSize(58, 58);
        logo.setStyle(
            "-fx-background-color:" + AppColors.GOLD + ";" +
            "-fx-background-radius:18;" +
            "-fx-effect:dropshadow(gaussian,rgba(244,185,66,0.34),22,0,0,6);"
        );

        Label logoText = new Label("EL");
        logoText.setFont(
            Font.font("System", FontWeight.EXTRA_BOLD, 18)
        );
        logoText.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );
        logo.getChildren().add(logoText);

        VBox brandText = new VBox(1);
        Label appName = new Label("EduLink GH");
        appName.setFont(
            Font.font("System", FontWeight.BOLD, 19)
        );
        appName.setStyle("-fx-text-fill:white;");

        Label localTag = new Label("BUILT FOR LEARNERS IN GHANA");
        localTag.setFont(
            Font.font("System", FontWeight.BOLD, 10)
        );
        localTag.setStyle(
            "-fx-text-fill:" + AppColors.GOLD + ";"
        );
        brandText.getChildren().addAll(appName, localTag);
        brand.getChildren().addAll(logo, brandText);

        Label title = new Label(
            "Find the right tutor.\nLearn with confidence."
        );
        title.setFont(
            Font.font("Georgia", FontWeight.BOLD, 40)
        );
        title.setStyle("-fx-text-fill:white;");
        title.setWrapText(true);

        Label description = new Label(
            "Discover verified tutors for Primary, JHS, SHS and University, " +
            "book sessions, make simulated Mobile Money payments and " +
            "track your learning in one organised platform."
        );
        description.setFont(Font.font(15));
        description.setStyle("-fx-text-fill:#D2DEE7;");
        description.setWrapText(true);
        description.setMaxWidth(550);

        FlowPane featurePills = new FlowPane(9, 9);
        featurePills.setMaxWidth(560);
        for (String feature : new String[]{
            "Verified tutors",
            "BECE & WASSCE support",
            "Smart tutor matching",
            "Secure accounts"
        }) {
            Label pill = new Label(feature);
            pill.setPadding(new Insets(7, 12, 7, 12));
            pill.setFont(
                Font.font("System", FontWeight.SEMI_BOLD, 11)
            );
            pill.setStyle(
                "-fx-background-color:rgba(255,255,255,0.10);" +
                "-fx-text-fill:#E9F1F5;" +
                "-fx-background-radius:18;" +
                "-fx-border-color:rgba(255,255,255,0.14);" +
                "-fx-border-radius:18;"
            );
            featurePills.getChildren().add(pill);
        }

        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER_LEFT);

        Button createAccount = UIFactory.primaryBtn(
            RegistrationDraft.get().hasAnyDetails()
                ? "Continue Account Setup"
                : "Create an Account",
            AppColors.GOLD,
            AppColors.NAVY
        );
        createAccount.setPrefWidth(190);
        createAccount.setOnAction(event ->
            MainApp.setScene(new RegisterPage().getView())
        );

        Button signIn = new Button("Sign In");
        signIn.setPrefWidth(140);
        signIn.setPadding(new Insets(13, 20, 13, 20));
        signIn.setStyle(
            "-fx-background-color:rgba(255,255,255,0.10);" +
            "-fx-text-fill:white;" +
            "-fx-font-size:13px;" +
            "-fx-font-weight:bold;" +
            "-fx-border-color:rgba(255,255,255,0.35);" +
            "-fx-border-radius:12;" +
            "-fx-background-radius:12;" +
            "-fx-cursor:hand;"
        );
        signIn.setOnAction(event ->
            MainApp.setScene(new LoginPage().getView())
        );

        actions.getChildren().addAll(
            createAccount,
            signIn
        );

        HBox connectionRow = new HBox(10);
        connectionRow.setAlignment(
            Pos.CENTER_LEFT
        );
        connectionRow.setPadding(
            new Insets(10, 13, 10, 13)
        );
        connectionRow.setMaxWidth(550);

        Label connectionDot = new Label("●");
        connectionDot.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                12
            )
        );

        Label connectionMessage =
            new Label(
                "Checking your connection..."
            );
        connectionMessage.setFont(
            Font.font(12)
        );
        connectionMessage.setWrapText(true);
        HBox.setHgrow(
            connectionMessage,
            Priority.ALWAYS
        );

        Button retryConnection =
            new Button("Retry");
        retryConnection.setPadding(
            new Insets(7, 14, 7, 14)
        );
        retryConnection.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-text-fill:white;" +
            "-fx-font-weight:bold;" +
            "-fx-border-color:rgba(255,255,255,0.45);" +
            "-fx-border-radius:9;" +
            "-fx-background-radius:9;" +
            "-fx-cursor:hand;"
        );
        retryConnection.setOnAction(
            event ->
                ConnectionMonitor.retryNow()
        );

        connectionRow.getChildren().addAll(
            connectionDot,
            connectionMessage,
            retryConnection
        );

        HBox updateRow = new HBox(12);
        updateRow.setAlignment(Pos.CENTER_LEFT);
        updateRow.setPadding(new Insets(11, 13, 11, 13));
        updateRow.setMaxWidth(550);
        updateRow.setVisible(false);
        updateRow.setManaged(false);
        updateRow.setStyle(
            "-fx-background-color:rgba(244,185,66,0.16);" +
            "-fx-background-radius:12;" +
            "-fx-border-color:rgba(244,185,66,0.42);" +
            "-fx-border-radius:12;"
        );

        Label updateMessage = new Label();
        updateMessage.setWrapText(true);
        updateMessage.setStyle(
            "-fx-text-fill:#FFF4CF;" +
            "-fx-font-size:12px;" +
            "-fx-font-weight:bold;"
        );
        HBox.setHgrow(updateMessage, Priority.ALWAYS);

        Button downloadUpdate = new Button("Download");
        downloadUpdate.setStyle(
            "-fx-background-color:" + AppColors.GOLD + ";" +
            "-fx-text-fill:" + AppColors.NAVY + ";" +
            "-fx-font-weight:bold;" +
            "-fx-background-radius:9;" +
            "-fx-padding:8 14;" +
            "-fx-cursor:hand;"
        );

        updateRow.getChildren().addAll(
            updateMessage,
            downloadUpdate
        );

        Runnable refreshConnectionState =
            () -> {
                ConnectionMonitor.State state =
                    ConnectionMonitor.getState();

                switch (state) {
                    case ONLINE -> {
                        connectionDot.setStyle(
                            "-fx-text-fill:#7BE5A7;"
                        );
                        connectionMessage.setText(
                            "Connected to EduLink"
                        );
                        connectionMessage.setStyle(
                            "-fx-text-fill:#DDF8E7;"
                        );
                        connectionRow.setStyle(
                            "-fx-background-color:rgba(31,167,90,0.18);" +
                            "-fx-background-radius:12;" +
                            "-fx-border-color:rgba(123,229,167,0.30);" +
                            "-fx-border-radius:12;"
                        );
                        retryConnection.setVisible(false);
                        retryConnection.setManaged(false);
                        createAccount.setDisable(false);
                        signIn.setDisable(false);
                    }
                    case OFFLINE -> {
                        connectionDot.setStyle(
                            "-fx-text-fill:#FFD166;"
                        );
                        connectionMessage.setText(
                            "EduLink cannot connect. Turn on Wi-Fi or check your internet connection, then try again."
                        );
                        connectionMessage.setStyle(
                            "-fx-text-fill:#FFF1C7;"
                        );
                        connectionRow.setStyle(
                            "-fx-background-color:rgba(255,209,102,0.14);" +
                            "-fx-background-radius:12;" +
                            "-fx-border-color:rgba(255,209,102,0.32);" +
                            "-fx-border-radius:12;"
                        );
                        retryConnection.setVisible(true);
                        retryConnection.setManaged(true);
                        retryConnection.setDisable(false);
                        createAccount.setDisable(true);
                        signIn.setDisable(true);
                    }
                    case CHECKING -> {
                        connectionDot.setStyle(
                            "-fx-text-fill:#D2DEE7;"
                        );
                        connectionMessage.setText(
                            "Checking your connection..."
                        );
                        connectionMessage.setStyle(
                            "-fx-text-fill:#D2DEE7;"
                        );
                        connectionRow.setStyle(
                            "-fx-background-color:rgba(255,255,255,0.08);" +
                            "-fx-background-radius:12;" +
                            "-fx-border-color:rgba(255,255,255,0.14);" +
                            "-fx-border-radius:12;"
                        );
                        retryConnection.setVisible(false);
                        retryConnection.setManaged(false);
                        createAccount.setDisable(true);
                        signIn.setDisable(true);
                    }
                }
            };

        ConnectionMonitor.stateProperty()
            .addListener(
                (
                    observable,
                    oldState,
                    newState
                ) ->
                    refreshConnectionState.run()
            );

        refreshConnectionState.run();
        ConnectionMonitor.start();

        ClientUpdateService.checkOnceAsync(
            updateInfo -> {
                updateMessage.setText(
                    "Update v" +
                    updateInfo.version() +
                    " available · Installed v" +
                    ReleaseInfo.CLIENT_BUILD
                );

                updateRow.setVisible(true);
                updateRow.setManaged(true);

                downloadUpdate.setOnAction(event -> {
                    downloadUpdate.setDisable(true);
                    downloadUpdate.setText("Downloading...");

                    ClientUpdateService.downloadAsync(
                        updateInfo,
                        downloadedFile -> {
                            downloadUpdate.setText("Downloaded");

                            AlertUtil.showInline(
                                root,
                                "Update downloaded to " +
                                    downloadedFile +
                                    ". Close EduLink GH, extract the ZIP, then open the folder EduLink-GH-Client-v" +
                                    updateInfo.version() +
                                    ".",
                                AlertUtil.Type.SUCCESS
                            );
                        },
                        error -> {
                            downloadUpdate.setDisable(false);
                            downloadUpdate.setText("Try Again");

                            AlertUtil.showInline(
                                root,
                                error,
                                AlertUtil.Type.ERROR
                            );
                        }
                    );
                });
            }
        );

        copy.getChildren().addAll(
            brand,
            title,
            description,
            featurePills,
            actions,
            connectionRow,
            updateRow
        );
        VBox.setMargin(brand, new Insets(0, 0, 34, 0));
        VBox.setMargin(title, new Insets(0, 0, 17, 0));
        VBox.setMargin(description, new Insets(0, 0, 24, 0));
        VBox.setMargin(featurePills, new Insets(0, 0, 30, 0));
        VBox.setMargin(connectionRow, new Insets(18, 0, 0, 0));
        VBox.setMargin(updateRow, new Insets(10, 0, 0, 0));

        VBox showcase = new VBox(18);
        showcase.setPadding(new Insets(26));
        showcase.setPrefWidth(380);
        showcase.setMaxWidth(410);
        showcase.setStyle(
            "-fx-background-color:rgba(255,255,255,0.96);" +
            "-fx-background-radius:24;" +
            "-fx-effect:dropshadow(gaussian,rgba(4,25,37,0.28),30,0,0,10);"
        );

        Label showcaseTag = new Label("WHY EDULINK GH");
        showcaseTag.setFont(
            Font.font("System", FontWeight.BOLD, 10)
        );
        showcaseTag.setStyle(
            "-fx-text-fill:" + AppColors.GREEN + ";"
        );

        Label showcaseTitle = new Label(
            "One platform for the complete tutoring journey"
        );
        showcaseTitle.setFont(
            Font.font("Georgia", FontWeight.BOLD, 22)
        );
        showcaseTitle.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );
        showcaseTitle.setWrapText(true);

        showcase.getChildren().addAll(
            showcaseTag,
            showcaseTitle,
            featureRow("01", "Discover", "Compare tutors by subject, level and rating."),
            featureRow("02", "Match", "Get recommendations based on your learning goal."),
            featureRow("03", "Book", "Choose a session and complete a MoMo demo payment."),
            featureRow("04", "Progress", "Track sessions, hours and learning activity.")
        );

        Region fill = new Region();
        VBox.setVgrow(fill, Priority.ALWAYS);
        showcase.getChildren().add(fill);

        Label note = new Label(
            "Designed for school learners and university students."
        );
        note.setFont(Font.font(11));
        note.setStyle("-fx-text-fill:#718096;");
        note.setWrapText(true);
        showcase.getChildren().add(note);

        Label installedVersion = new Label(
            "Installed client · v" +
            ReleaseInfo.CLIENT_BUILD
        );
        installedVersion.setFont(
            Font.font(
                "System",
                FontWeight.SEMI_BOLD,
                11
            )
        );
        installedVersion.setStyle(
            "-fx-text-fill:rgba(255,255,255,0.76);" +
            "-fx-background-color:rgba(4,25,37,0.24);" +
            "-fx-background-radius:12;" +
            "-fx-padding:7 12;"
        );
        StackPane.setAlignment(
            installedVersion,
            Pos.BOTTOM_RIGHT
        );
        StackPane.setMargin(
            installedVersion,
            new Insets(0, 18, 14, 0)
        );

        hero.getChildren().addAll(copy, showcase);
        root.getChildren().addAll(
            hero,
            installedVersion
        );

        copy.setOpacity(0);
        showcase.setOpacity(0);
        copy.setTranslateY(18);
        showcase.setTranslateX(24);

        FadeTransition copyFade =
            new FadeTransition(Duration.millis(650), copy);
        copyFade.setFromValue(0);
        copyFade.setToValue(1);

        TranslateTransition copyMove =
            new TranslateTransition(Duration.millis(650), copy);
        copyMove.setFromY(18);
        copyMove.setToY(0);

        FadeTransition cardFade =
            new FadeTransition(Duration.millis(700), showcase);
        cardFade.setFromValue(0);
        cardFade.setToValue(1);
        cardFade.setDelay(Duration.millis(120));

        TranslateTransition cardMove =
            new TranslateTransition(Duration.millis(700), showcase);
        cardMove.setFromX(24);
        cardMove.setToX(0);
        cardMove.setDelay(Duration.millis(120));

        Platform.runLater(() ->
            new ParallelTransition(
                copyFade,
                copyMove,
                cardFade,
                cardMove
            ).play()
        );

        return root;
    }

    private HBox featureRow(
        String number,
        String title,
        String description
    ) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 0, 10, 0));

        StackPane numberBox = new StackPane();
        numberBox.setMinSize(38, 38);
        numberBox.setPrefSize(38, 38);
        numberBox.setMaxSize(38, 38);
        numberBox.setStyle(
            "-fx-background-color:" + AppColors.MINT + ";" +
            "-fx-background-radius:11;"
        );

        Label numberLabel = new Label(number);
        numberLabel.setFont(
            Font.font("System", FontWeight.BOLD, 11)
        );
        numberLabel.setStyle(
            "-fx-text-fill:" + AppColors.GREEN + ";"
        );
        numberBox.getChildren().add(numberLabel);

        VBox copy = new VBox(2);
        HBox.setHgrow(copy, Priority.ALWAYS);
        copy.getChildren().addAll(
            UIFactory.boldLabel(title, AppColors.NAVY, 13),
            UIFactory.subLabel(description, "#718096", 11)
        );

        row.getChildren().addAll(numberBox, copy);
        return row;
    }
}
