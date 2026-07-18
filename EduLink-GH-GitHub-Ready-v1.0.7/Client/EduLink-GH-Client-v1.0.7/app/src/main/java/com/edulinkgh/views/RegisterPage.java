package com.edulinkgh.views;

import com.edulinkgh.utils.OtpDialog;

import java.net.http.HttpResponse;
import java.util.Optional;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.AcademicOptions;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.DeviceIdentity;
import com.edulinkgh.utils.FormSubmitUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.PageTransitions;
import com.edulinkgh.utils.RegistrationDraft;
import com.edulinkgh.utils.UIFactory;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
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

public class RegisterPage {

    /*
     * The window and page background fill the entire screen.
     * The actual form stays centered at a stable width so controls do not
     * continuously stretch or shift while JavaFX performs layout passes.
     */
    private static final double CONTENT_MAX_WIDTH = 900.0;

    private final RegistrationDraft draft =
        RegistrationDraft.get();

    private String selectedRole = "student";
    private String selectedLevel = "";
    private String selectedSubject = "";
    private int currentStep = 1;

    private VBox cardContent;
    private HBox stepBar;
    private StackPane overlay;

    private TextField fullNameField;
    private TextField emailField;
    private TextField phoneField;
    private PasswordField passField;
    private PasswordField confirmField;
    private TextField schoolNameField;
    private ComboBox<String> qualificationBox;
    private java.io.File selectedCertificateFile;
    private boolean registrationCompleted;

    public Parent getView() {
        restoreDraftState();

        overlay = new StackPane();
        overlay.setStyle("-fx-background-color:" + AppColors.BG + ";");

        overlay.sceneProperty().addListener(
            (
                observable,
                oldScene,
                newScene
            ) -> {
                if (
                    oldScene != null &&
                    newScene == null &&
                    !registrationCompleted
                ) {
                    saveVisibleDraft();
                }
            }
        );

        VBox root = new VBox(0);

        // Fill the available desktop window while keeping a sensible minimum.
        root.setMinWidth(480);
        root.setPrefWidth(900);
        root.setMaxWidth(Double.MAX_VALUE);
        root.setMinHeight(820);
        root.setMaxHeight(Double.MAX_VALUE);
        root.setStyle("-fx-background-color:" + AppColors.BG + ";");

        StackPane headerShell = new StackPane();
        headerShell.setMaxWidth(Double.MAX_VALUE);

        VBox header = new VBox(0);
        header.setPadding(new Insets(40, 28, 56, 28));
        header.setMinWidth(480);
        header.setPrefWidth(CONTENT_MAX_WIDTH);
        header.setMaxWidth(CONTENT_MAX_WIDTH);

        Stop[] stops = {
            new Stop(0, Color.web(AppColors.GREEN)),
            new Stop(1, Color.web("#0e5c35"))
        };

        headerShell.setBackground(new Background(new BackgroundFill(
            new LinearGradient(
                0,
                0,
                1,
                1,
                true,
                CycleMethod.NO_CYCLE,
                stops
            ),
            CornerRadii.EMPTY,
            Insets.EMPTY
        )));

        Button back = new Button("← Back to Login");
        back.setStyle(
            "-fx-background-color:rgba(255,255,255,0.18);" +
            "-fx-text-fill:white;" +
            "-fx-background-radius:10;" +
            "-fx-padding:8 14 8 14;" +
            "-fx-font-size:13px;" +
            "-fx-cursor:hand;"
        );

        back.setOnAction(event -> {
            saveVisibleDraft();
            MainApp.setScene(
                new LoginPage().getView()
            );
        });

        Label title = new Label("Create Account");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 26));
        title.setStyle("-fx-text-fill:white;");

        Label subtitle = new Label(
            "Join thousands of learners across Ghana"
        );
        subtitle.setFont(Font.font(13));
        subtitle.setStyle("-fx-text-fill:#9DE8C0;");

        stepBar = buildStepBar();

        VBox.setMargin(back, new Insets(0, 0, 20, 0));
        VBox.setMargin(title, new Insets(0, 0, 6, 0));
        VBox.setMargin(subtitle, new Insets(0, 0, 18, 0));

        header.getChildren().addAll(
            back,
            title,
            subtitle,
            stepBar
        );

        headerShell.getChildren().add(header);
        StackPane.setAlignment(header, Pos.TOP_CENTER);

        ScrollPane sp = new ScrollPane();
        sp.setFitToWidth(true);
        sp.setMaxWidth(Double.MAX_VALUE);
        sp.setMaxHeight(Double.MAX_VALUE);

        sp.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-background:transparent;"
        );

        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(sp, Priority.ALWAYS);

        StackPane contentShell = new StackPane();
        contentShell.setMaxWidth(Double.MAX_VALUE);
        contentShell.setAlignment(Pos.TOP_CENTER);

        cardContent = new VBox(18);
        cardContent.setPadding(new Insets(32, 28, 56, 28));
        cardContent.setFillWidth(true);
        cardContent.setMinWidth(480);
        cardContent.setPrefWidth(CONTENT_MAX_WIDTH);
        cardContent.setMaxWidth(CONTENT_MAX_WIDTH);

        cardContent.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:28 28 0 0;"
        );

        cardContent.setTranslateY(-24);

        if (
            currentStep == 2 &&
            draft.hasStepOneDetails()
        ) {
            buildStep2();
        } else {
            currentStep = 1;
            draft.setCurrentStep(1);
            buildStep1();
        }

        updateStepBar();

        contentShell.getChildren().add(cardContent);
        sp.setContent(contentShell);
        root.getChildren().addAll(headerShell, sp);

        overlay.getChildren().add(root);

        // The page fills the window; the form itself stays centered and stable.
        StackPane.setAlignment(
            root,
            Pos.TOP_LEFT
        );

        PageTransitions.playEntrance(
            root,
            45
        );

        return overlay;
    }

    private HBox buildStepBar() {
        HBox bar = new HBox(8);
        bar.setMaxWidth(Double.MAX_VALUE);

        for (int i = 0; i < 2; i++) {
            Region section = new Region();
            section.setMinHeight(4);
            section.setPrefHeight(4);
            section.setMaxHeight(4);
            section.setMaxWidth(Double.MAX_VALUE);

            String color = i == 0
                ? AppColors.GOLD
                : "rgba(255,255,255,0.25)";

            section.setStyle(
                "-fx-background-color:" + color + ";" +
                "-fx-background-radius:4;"
            );

            HBox.setHgrow(section, Priority.ALWAYS);
            bar.getChildren().add(section);
        }

        return bar;
    }

    private void updateStepBar() {
        for (int i = 0; i < stepBar.getChildren().size(); i++) {
            Region section =
                (Region) stepBar.getChildren().get(i);

            String color = i < currentStep
                ? AppColors.GOLD
                : "rgba(255,255,255,0.25)";

            section.setStyle(
                "-fx-background-color:" + color + ";" +
                "-fx-background-radius:4;"
            );
        }
    }

    private void buildStep1() {
        cardContent.getChildren().clear();

        Label roleLabel = new Label("I AM A");
        roleLabel.setFont(
            Font.font("System", FontWeight.BOLD, 12)
        );
        roleLabel.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );

        HBox roleRow = new HBox(12);
        roleRow.setMaxWidth(Double.MAX_VALUE);
        roleRow.setFillHeight(true);

        String[][] roles = {
            {
                "student",
                "Student",
                "🎒",
                "I want to learn"
            },
            {
                "teacher",
                "Teacher",
                "👨‍🏫",
                "I want to teach"
            }
        };

        for (String[] role : roles) {
            VBox roleCard = buildRoleCard(
                role[0],
                role[1],
                role[2],
                role[3]
            );

            roleCard.setMinWidth(0);
            roleCard.setMaxWidth(Double.MAX_VALUE);

            HBox.setHgrow(roleCard, Priority.ALWAYS);
            roleRow.getChildren().add(roleCard);
        }

        VBox fnBox = UIFactory.labeledField(
            "Full Name",
            "e.g. Ama Asante",
            false
        );

        VBox emBox = UIFactory.labeledField(
            "Email Address",
            "you@email.com",
            false
        );

        VBox phBox = buildPhoneField();

        VBox pwBox = UIFactory.labeledField(
            "Password",
            "Min 8 chars, uppercase, number & symbol",
            true
        );

        VBox cfBox = UIFactory.labeledField(
            "Confirm Password",
            "Repeat your password",
            true
        );

        fullNameField =
            (TextField) fnBox.getChildren().get(1);

        emailField =
            (TextField) emBox.getChildren().get(1);

        passField =
            (PasswordField) pwBox.getChildren().get(1);

        confirmField =
            (PasswordField) cfBox.getChildren().get(1);

        fullNameField.setText(
            draft.getFullName()
        );
        emailField.setText(
            draft.getEmail()
        );
        phoneField.setText(
            draft.getPhone()
        );
        passField.setText(
            draft.getPassword()
        );
        confirmField.setText(
            draft.getConfirmation()
        );

        fullNameField.textProperty()
            .addListener(
                (
                    observable,
                    oldValue,
                    newValue
                ) ->
                    draft.setFullName(
                        newValue
                    )
            );

        emailField.textProperty()
            .addListener(
                (
                    observable,
                    oldValue,
                    newValue
                ) ->
                    draft.setEmail(
                        newValue
                    )
            );

        phoneField.textProperty()
            .addListener(
                (
                    observable,
                    oldValue,
                    newValue
                ) ->
                    draft.setPhone(
                        newValue
                    )
            );

        passField.textProperty()
            .addListener(
                (
                    observable,
                    oldValue,
                    newValue
                ) ->
                    draft.setPassword(
                        newValue
                    )
            );

        confirmField.textProperty()
            .addListener(
                (
                    observable,
                    oldValue,
                    newValue
                ) ->
                    draft.setConfirmation(
                        newValue
                    )
            );

        HBox strengthRow = new HBox(6);
        strengthRow.setMaxWidth(Double.MAX_VALUE);

        for (int i = 0; i < 4; i++) {
            Region bar = new Region();
            bar.setMinHeight(4);
            bar.setPrefHeight(4);
            bar.setMaxHeight(4);
            bar.setMaxWidth(Double.MAX_VALUE);

            bar.setStyle(
                "-fx-background-color:#E8E8E8;" +
                "-fx-background-radius:4;"
            );

            HBox.setHgrow(bar, Priority.ALWAYS);
            strengthRow.getChildren().add(bar);
        }

        Label strengthLabel =
            new Label("Password strength");

        strengthLabel.setFont(Font.font(11));
        strengthLabel.setStyle("-fx-text-fill:#888;");

        passField.textProperty().addListener(
            (obs, oldValue, newValue) -> {
                int strength =
                    getPasswordStrength(newValue);

                String[] colors = {
                    "#E8E8E8",
                    "#E8533A",
                    "#F5A623",
                    "#3BA8D8",
                    "#1A7A4A"
                };

                String[] labels = {
                    "",
                    "Weak — too simple",
                    "Fair — needs work",
                    "Good",
                    "Strong ✓"
                };

                for (int i = 0; i < 4; i++) {
                    Region bar =
                        (Region) strengthRow
                            .getChildren()
                            .get(i);

                    bar.setStyle(
                        "-fx-background-color:" +
                        (
                            i < strength
                                ? colors[strength]
                                : "#E8E8E8"
                        ) +
                        ";" +
                        "-fx-background-radius:4;"
                    );
                }

                strengthLabel.setText(
                    strength > 0
                        ? labels[strength]
                        : "Password strength"
                );

                strengthLabel.setStyle(
                    "-fx-text-fill:" +
                    colors[strength] +
                    ";" +
                    "-fx-font-size:11px;"
                );
            }
        );

        Button cont = UIFactory.primaryBtn(
            "Continue  →",
            AppColors.GREEN,
            "white"
        );

        // Prevent the Continue button from stretching off-screen
        cont.setMaxWidth(Double.MAX_VALUE);

        cont.setStyle(
            cont.getStyle() +
            "-fx-effect:dropshadow(" +
            "gaussian," +
            "rgba(26,122,74,0.4)," +
            "20,0,0,6" +
            ");"
        );

        cont.setOnAction(e -> {
            boolean ok = true;

            if (fullNameField.getText().trim().isEmpty()) {
                markError(
                    fullNameField,
                    "Full name is required."
                );
                ok = false;
            }

            if (!emailField.getText().matches(
                "^[\\w._%+\\-]+@[\\w.\\-]+\\.[a-zA-Z]{2,}$"
            )) {
                markError(
                    emailField,
                    "Enter a valid email address."
                );
                ok = false;
            }

            if (
                phoneField == null ||
                phoneField
                    .getText()
                    .replaceAll("\\s", "")
                    .length() < 10
            ) {
                if (phoneField != null) {
                    markError(
                        phoneField,
                        "Enter a valid 10-digit phone number."
                    );
                }

                ok = false;
            }

            int strength =
                getPasswordStrength(passField.getText());

            if (strength < 3) {
                markError(
                    passField,
                    "Password must be at least 8 chars " +
                    "with uppercase, number and symbol."
                );

                AlertUtil.showInline(
                    overlay,
                    "Password is too weak. Use at least " +
                    "8 characters with uppercase, " +
                    "a number and a symbol.",
                    AlertUtil.Type.ERROR
                );

                ok = false;
            }

            if (!passField
                    .getText()
                    .equals(confirmField.getText())) {

                markError(
                    confirmField,
                    "Passwords do not match."
                );

                ok = false;
            }

            if (!ok) {
                if (
                    getPasswordStrength(
                        draft.getPassword()
                    ) >= 3
                ) {
                    AlertUtil.showInline(
                        overlay,
                        "Please fix the highlighted fields.",
                        AlertUtil.Type.ERROR
                    );
                }

                return;
            }

            saveStepOneDraft();
            currentStep = 2;
            draft.setCurrentStep(2);
            updateStepBar();
            buildStep2();
        });

        FormSubmitUtil.bind(
            cardContent,
            cont
        );

        HBox loginRow = new HBox(4);
        loginRow.setAlignment(Pos.CENTER);

        Label already =
            new Label("Already have an account?");

        already.setStyle(
            "-fx-text-fill:#888;" +
            "-fx-font-size:14px;"
        );

        Button loginLink = new Button("Sign in");

        loginLink.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-text-fill:" + AppColors.GREEN + ";" +
            "-fx-font-size:14px;" +
            "-fx-font-weight:bold;" +
            "-fx-cursor:hand;" +
            "-fx-padding:0;"
        );

        loginLink.setOnAction(event -> {
            saveVisibleDraft();
            MainApp.setScene(
                new LoginPage().getView()
            );
        });

        loginRow.getChildren().addAll(
            already,
            loginLink
        );

        cardContent.getChildren().addAll(
            roleLabel,
            roleRow,
            fnBox,
            emBox,
            phBox,
            pwBox,
            strengthRow,
            strengthLabel,
            cfBox,
            cont,
            loginRow
        );
    }

    private VBox buildPhoneField() {
        Label lbl = new Label("Phone Number");

        lbl.setFont(
            Font.font("System", FontWeight.BOLD, 12)
        );

        lbl.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );

        phoneField = new TextField();
        phoneField.setPromptText("024 XXX XXXX");
        phoneField.setMaxWidth(Double.MAX_VALUE);

        UIFactory.styleTextField(phoneField);

        phoneField.textProperty().addListener(
            (obs, oldValue, newValue) -> {
                String digitsOnly =
                    newValue.replaceAll("[^0-9]", "");

                if (digitsOnly.length() > 10) {
                    digitsOnly =
                        digitsOnly.substring(0, 10);
                }

                if (!newValue.equals(digitsOnly)) {
                    phoneField.setText(digitsOnly);
                }
            }
        );

        VBox box = new VBox(6);

        Label hint =
            new Label("Numbers only — 10 digits");

        hint.setFont(Font.font(11));
        hint.setStyle("-fx-text-fill:#AAAAAA;");

        box.getChildren().addAll(
            lbl,
            phoneField,
            hint
        );

        return box;
    }

    private void buildStep2() {
        cardContent.getChildren().clear();

        Button editDetails =
            new Button(
                "← Edit account details"
            );

        editDetails.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-text-fill:" +
            AppColors.GREEN +
            ";" +
            "-fx-font-size:13px;" +
            "-fx-font-weight:bold;" +
            "-fx-cursor:hand;" +
            "-fx-padding:4 0 8 0;"
        );

        editDetails.setOnAction(event -> {
            saveVisibleDraft();
            currentStep = 1;
            draft.setCurrentStep(1);
            updateStepBar();
            buildStep1();
        });

        cardContent.getChildren()
            .add(editDetails);

        if ("student".equals(selectedRole)) {
            VBox school = UIFactory.labeledField(
                "School Name",
                "e.g. Accra Academy",
                false
            );

            Label levelLabel =
                new Label("SCHOOL LEVEL");

            levelLabel.setFont(
                Font.font(
                    "System",
                    FontWeight.BOLD,
                    12
                )
            );

            levelLabel.setStyle(
                "-fx-text-fill:" +
                AppColors.NAVY +
                ";"
            );

            schoolNameField =
                (TextField) school
                    .getChildren()
                    .get(1);

            schoolNameField.setText(
                draft.getSchoolName()
            );

            schoolNameField.setDisable(
                selectedLevel.isEmpty()
            );

            schoolNameField.setPromptText(
                selectedLevel.isEmpty()
                    ? "Select your school level first"
                    : "e.g. Accra Academy"
            );

            HBox levelRow = new HBox(10);
            levelRow.setMaxWidth(Double.MAX_VALUE);

            String[] levels =
                AcademicOptions.STUDENT_LEVELS;

            for (String level : levels) {
                levelRow.getChildren().add(
                    buildPillToggle(
                        level,
                        AppColors.GREEN,
                        AppColors.MINT,
                        levelRow
                    )
                );
            }

            schoolNameField.textProperty()
                .addListener(
                    (
                        observable,
                        oldValue,
                        newValue
                    ) ->
                        draft.setSchoolName(
                            newValue
                        )
                );

            Button create =
                UIFactory.primaryBtn(
                    "Create My Account 🎉",
                    AppColors.GOLD,
                    AppColors.NAVY
                );

            create.setMaxWidth(Double.MAX_VALUE);

            if (
                draft.hasPendingVerificationFor(
                    draft.getEmail()
                )
            ) {
                create.setText(
                    "Continue Email Verification"
                );
            }

            create.setStyle(
                create.getStyle() +
                "-fx-effect:dropshadow(" +
                "gaussian," +
                "rgba(245,166,35,0.4)," +
                "20,0,0,6" +
                ");"
            );

            create.setOnAction(e -> {
                if (selectedLevel.isEmpty()) {
                    AlertUtil.showInline(
                        overlay,
                        "Please select your school level.",
                        AlertUtil.Type.ERROR
                    );
                    return;
                }

                saveVisibleDraft();

                registerUser(
                    create,
                    schoolNameField.getText(),
                    null
                );
            });

            cardContent.getChildren().addAll(
                levelLabel,
                levelRow,
                school,
                create
            );

            FormSubmitUtil.bind(
                cardContent,
                create
            );

        } else {
            Label subjectLabel =
                new Label("SUBJECT YOU TEACH");

            subjectLabel.setFont(
                Font.font(
                    "System",
                    FontWeight.BOLD,
                    12
                )
            );

            subjectLabel.setStyle(
                "-fx-text-fill:" +
                AppColors.NAVY +
                ";"
            );

            FlowPane subjectFlow =
                new FlowPane(8, 8);

            subjectFlow.setMaxWidth(Double.MAX_VALUE);

            String[] subjects =
                AcademicOptions.TUTOR_SUBJECTS;

            for (String subject : subjects) {
                subjectFlow.getChildren().add(
                    buildFlowPill(
                        subject,
                        AppColors.GREEN,
                        AppColors.MINT,
                        subjectFlow
                    )
                );
            }

            Label levelLabel =
                new Label("TEACHING LEVEL");

            levelLabel.setFont(
                Font.font(
                    "System",
                    FontWeight.BOLD,
                    12
                )
            );

            levelLabel.setStyle(
                "-fx-text-fill:" +
                AppColors.NAVY +
                ";"
            );

            FlowPane levelFlow =
                new FlowPane(8, 8);

            levelFlow.setMaxWidth(Double.MAX_VALUE);

            String[] teachingLevels =
                AcademicOptions.TEACHING_LEVELS;

            for (String level : teachingLevels) {
                Button btn = new Button(level);

                btn.setPadding(
                    new Insets(8, 14, 8, 14)
                );

                String base =
                    "-fx-background-radius:20;" +
                    "-fx-border-radius:20;" +
                    "-fx-border-width:2;" +
                    "-fx-font-size:12px;" +
                    "-fx-font-weight:600;" +
                    "-fx-cursor:hand;";

                boolean initiallySelected =
                    level.equals(selectedLevel);

                btn.setStyle(
                    base +
                    (
                        initiallySelected
                            ? "-fx-background-color:" +
                                AppColors.LIGHT_GOLD +
                                ";" +
                                "-fx-border-color:" +
                                AppColors.GOLD +
                                ";" +
                                "-fx-text-fill:" +
                                AppColors.GOLD +
                                ";"
                            : "-fx-background-color:white;" +
                                "-fx-border-color:#E8E8E8;" +
                                "-fx-text-fill:#666;"
                    )
                );

                btn.setOnAction(e -> {
                    selectedLevel = level;
                    draft.setLevel(level);

                    levelFlow
                        .getChildren()
                        .forEach(child -> {
                            if (child instanceof Button button) {
                                button.setStyle(
                                    base +
                                    (
                                        button == btn
                                            ? "-fx-background-color:" +
                                                AppColors.LIGHT_GOLD +
                                                ";" +
                                                "-fx-border-color:" +
                                                AppColors.GOLD +
                                                ";" +
                                                "-fx-text-fill:" +
                                                AppColors.GOLD +
                                                ";"
                                            : "-fx-background-color:white;" +
                                                "-fx-border-color:#E8E8E8;" +
                                                "-fx-text-fill:#666;"
                                    )
                                );
                            }
                        });
                });

                levelFlow.getChildren().add(btn);
            }

            Label qualificationLabel =
                new Label("HIGHEST QUALIFICATION");

            qualificationLabel.setFont(
                Font.font(
                    "System",
                    FontWeight.BOLD,
                    12
                )
            );

            qualificationLabel.setStyle(
                "-fx-text-fill:" +
                AppColors.NAVY +
                ";"
            );

            qualificationBox =
                new ComboBox<>();

            qualificationBox.getItems().addAll(
                AcademicOptions.QUALIFICATIONS
            );

            qualificationBox.setPromptText(
                "Select highest qualification"
            );

            qualificationBox.setMaxWidth(
                Double.MAX_VALUE
            );

            if (
                !draft.getQualification()
                    .isBlank()
            ) {
                qualificationBox.setValue(
                    draft.getQualification()
                );
            }

            qualificationBox.valueProperty()
                .addListener(
                    (
                        observable,
                        oldValue,
                        newValue
                    ) ->
                        draft.setQualification(
                            newValue
                        )
                );

            Label universityRule = new Label(
                "University tutors require at least a Degree."
            );

            universityRule.setFont(Font.font(11));
            universityRule.setStyle(
                "-fx-text-fill:#718096;"
            );
            universityRule.setWrapText(true);

            VBox qual = new VBox(
                6,
                qualificationLabel,
                qualificationBox,
                universityRule
            );

            Label uploadLabel =
                new Label("UPLOAD CERTIFICATE");

            uploadLabel.setFont(
                Font.font(
                    "System",
                    FontWeight.BOLD,
                    12
                )
            );

            uploadLabel.setStyle(
                "-fx-text-fill:" +
                AppColors.NAVY +
                ";"
            );

            Label[] selectedFileLbl = {
                new Label("No file selected")
            };

            selectedFileLbl[0].setFont(
                Font.font(11)
            );

            selectedFileLbl[0].setStyle(
                "-fx-text-fill:#AAAAAA;"
            );

            selectedCertificateFile =
                draft.getCertificateFile();

            if (
                selectedCertificateFile != null &&
                selectedCertificateFile.exists()
            ) {
                selectedFileLbl[0].setText(
                    "✓ " +
                    selectedCertificateFile.getName()
                );

                selectedFileLbl[0].setStyle(
                    "-fx-text-fill:" +
                    AppColors.GREEN +
                    ";" +
                    "-fx-font-size:11px;"
                );
            }

            VBox uploadBox = new VBox(8);
            uploadBox.setAlignment(Pos.CENTER);
            uploadBox.setPadding(
                new Insets(20)
            );

            uploadBox.setMaxWidth(Double.MAX_VALUE);

            uploadBox.setStyle(
                "-fx-border-color:#D0D8E8;" +
                "-fx-border-style:dashed;" +
                "-fx-border-radius:14;" +
                "-fx-border-width:2;" +
                "-fx-background-color:#FAFCFF;" +
                "-fx-background-radius:14;" +
                "-fx-cursor:hand;"
            );

            Label uploadIcon =
                new Label("📄");

            uploadIcon.setFont(Font.font(28));

            Label uploadText =
                new Label(
                    "Click to choose certificate file"
                );

            uploadText.setFont(
                Font.font(
                    "System",
                    FontWeight.SEMI_BOLD,
                    13
                )
            );

            uploadText.setStyle(
                "-fx-text-fill:" +
                AppColors.NAVY +
                ";"
            );

            Label uploadSub =
                new Label(
                    "PDF, JPG or PNG · Max 5MB"
                );

            uploadSub.setFont(Font.font(11));
            uploadSub.setStyle(
                "-fx-text-fill:#AAAAAA;"
            );

            uploadBox.getChildren().addAll(
                uploadIcon,
                uploadText,
                uploadSub,
                selectedFileLbl[0]
            );

            uploadBox.setOnMouseClicked(e -> {
                javafx.stage.FileChooser chooser =
                    new javafx.stage.FileChooser();

                chooser.setTitle(
                    "Select Certificate"
                );

                chooser
                    .getExtensionFilters()
                    .addAll(
                        new javafx.stage.FileChooser
                            .ExtensionFilter(
                                "Documents",
                                "*.pdf",
                                "*.jpg",
                                "*.jpeg",
                                "*.png"
                            )
                    );

                java.io.File file =
                    chooser.showOpenDialog(
                        MainApp.primaryStage
                    );

                if (file != null) {
                    selectedCertificateFile = file;
                    draft.setCertificateFile(
                        file
                    );
                    selectedFileLbl[0].setText(
                        "✓ " + file.getName()
                    );

                    selectedFileLbl[0].setStyle(
                        "-fx-text-fill:" +
                        AppColors.GREEN +
                        ";" +
                        "-fx-font-size:11px;"
                    );

                    uploadBox.setStyle(
                        uploadBox
                            .getStyle()
                            .replace(
                                "#D0D8E8",
                                AppColors.GREEN
                            )
                            .replace(
                                "#FAFCFF",
                                "#F0FBF5"
                            )
                    );
                }
            });

            Label verifyNote = new Label(
                "Your qualification will be verified " +
                "by our team before your profile goes live."
            );

            verifyNote.setFont(Font.font(11));
            verifyNote.setStyle(
                "-fx-text-fill:#AAAAAA;"
            );
            verifyNote.setWrapText(true);

            Button create =
                UIFactory.primaryBtn(
                    "Create My Account 🎉",
                    AppColors.GOLD,
                    AppColors.NAVY
                );

            create.setMaxWidth(Double.MAX_VALUE);

            if (
                draft.hasPendingVerificationFor(
                    draft.getEmail()
                )
            ) {
                create.setText(
                    "Continue Email Verification"
                );
            }

            create.setStyle(
                create.getStyle() +
                "-fx-effect:dropshadow(" +
                "gaussian," +
                "rgba(245,166,35,0.4)," +
                "20,0,0,6" +
                ");"
            );

            create.setOnAction(e -> {
                if (selectedSubject.isEmpty()) {
                    AlertUtil.showInline(
                        overlay,
                        "Please select your subject.",
                        AlertUtil.Type.ERROR
                    );
                    return;
                }

                if (selectedLevel.isEmpty()) {
                    AlertUtil.showInline(
                        overlay,
                        "Please select your teaching " +
                        "level from the options above.",
                        AlertUtil.Type.ERROR
                    );
                    return;
                }

                String qualification =
                    qualificationBox.getValue();

                if (
                    qualification == null ||
                    qualification.isBlank()
                ) {
                    AlertUtil.showInline(
                        overlay,
                        "Please select your highest qualification.",
                        AlertUtil.Type.ERROR
                    );
                    return;
                }

                if (
                    AcademicOptions.isUniversityLevel(
                        selectedLevel
                    ) &&
                    !AcademicOptions.isUniversityTutorQualified(
                        qualification
                    )
                ) {
                    AlertUtil.showInline(
                        overlay,
                        AcademicOptions
                            .universityQualificationMessage(),
                        AlertUtil.Type.ERROR
                    );
                    return;
                }

                if (selectedCertificateFile == null) {
                    AlertUtil.showInline(
                        overlay,
                        "Please choose your certificate file.",
                        AlertUtil.Type.ERROR
                    );
                    return;
                }

                saveVisibleDraft();

                registerUser(
                    create,
                    null,
                    qualification
                );
            });

            cardContent.getChildren().addAll(
                subjectLabel,
                subjectFlow,
                levelLabel,
                levelFlow,
                qual,
                uploadLabel,
                uploadBox,
                verifyNote,
                create
            );

            FormSubmitUtil.bind(
                cardContent,
                create
            );
        }
    }

    private void registerUser(
        Button createBtn,
        String schoolName,
        String qualification
    ) {
        saveVisibleDraft();

        draft.setSchoolName(
            schoolName
        );
        draft.setQualification(
            qualification
        );

        if (
            draft.hasPendingVerificationFor(
                draft.getEmail()
            )
        ) {
            createBtn.setText(
                "Continue Email Verification"
            );
            createBtn.setDisable(false);

            showRegistrationVerification(
                createBtn,
                draft.getPendingChallengeId(),
                draft.getPendingMaskedEmail()
            );
            return;
        }

        createBtn.setText(
            "Creating account..."
        );
        createBtn.setDisable(true);

        StringBuilder json =
            new StringBuilder("{");

        json.append("\"fullName\":\"")
            .append(
                JsonParser.escape(
                    draft.getFullName()
                        .trim()
                )
            )
            .append("\",");

        json.append("\"email\":\"")
            .append(
                JsonParser.escape(
                    draft.getEmail()
                        .trim()
                )
            )
            .append("\",");

        json.append("\"password\":\"")
            .append(
                JsonParser.escape(
                    passField.getText()
                )
            )
            .append("\",");

        json.append("\"phone\":\"")
            .append(
                JsonParser.escape(
                    draft.getPhone()
                        .trim()
                )
            )
            .append("\",");

        json.append("\"role\":\"")
            .append(
                selectedRole.toUpperCase()
            )
            .append("\"");

        if ("student".equals(selectedRole)) {
            if (
                schoolName != null &&
                !schoolName.isEmpty()
            ) {
                json.append(",\"schoolName\":\"")
                    .append(
                        JsonParser.escape(
                            schoolName
                        )
                    )
                    .append("\"");
            }

            if (!selectedLevel.isEmpty()) {
                json.append(",\"schoolLevel\":\"")
                    .append(
                        JsonParser.escape(
                            selectedLevel
                        )
                    )
                    .append("\"");
            }

        } else {
            if (!selectedSubject.isEmpty()) {
                json.append(",\"subject\":\"")
                    .append(
                        JsonParser.escape(
                            selectedSubject
                        )
                    )
                    .append("\"");
            }

            if (!selectedLevel.isEmpty()) {
                json.append(
                    ",\"teachingLevel\":\""
                )
                    .append(
                        JsonParser.escape(
                            selectedLevel
                        )
                    )
                    .append("\"");
            }

            if (
                qualification != null &&
                !qualification.isEmpty()
            ) {
                json.append(
                    ",\"qualification\":\""
                )
                    .append(
                        JsonParser.escape(
                            qualification
                        )
                    )
                    .append("\"");
            }
        }

        json.append(",\"deviceId\":\"")
            .append(
                JsonParser.escape(
                    DeviceIdentity.getDeviceId()
                )
            )
            .append("\"");

        json.append(",\"deviceName\":\"")
            .append(
                JsonParser.escape(
                    DeviceIdentity.getDeviceName()
                )
            )
            .append("\"");

        json.append("}");

        Thread registrationThread = new Thread(() -> {
            try {
                HttpResponse<String> response =
                    ApiClient.postPublic(
                        "/auth/register",
                        json.toString()
                    );

                Platform.runLater(() -> {
                    createBtn.setText(
                        "Create My Account 🎉"
                    );

                    createBtn.setDisable(false);

                    if (ApiClient.isSuccess(response)) {
                        String body =
                            response.body();

                        if (
                            JsonParser.getBoolean(
                                body,
                                "requiresOtp"
                            )
                        ) {
                            String challengeId =
                                JsonParser.getString(
                                    body,
                                    "challengeId"
                                );

                            String maskedEmail =
                                JsonParser.getString(
                                    body,
                                    "maskedEmail"
                                );

                            draft.setPendingVerification(
                                challengeId,
                                maskedEmail
                            );

                            showRegistrationVerification(
                                createBtn,
                                challengeId,
                                maskedEmail
                            );

                            return;
                        }

                        // Backward compatibility with an older server.
                        finishVerifiedRegistration(
                            body
                        );

                    } else {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(
                                response.body()
                            ),
                            AlertUtil.Type.ERROR
                        );
                    }
                });

            } catch (Exception ex) {
                Platform.runLater(() -> {
                    createBtn.setText(
                        "Create My Account 🎉"
                    );

                    createBtn.setDisable(false);

                    AlertUtil.showInline(
                        overlay,
                        "EduLink is temporarily unavailable. Please try again shortly.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        registrationThread.setDaemon(true);
        registrationThread.start();
    }

    private void showRegistrationVerification(
        Button createBtn,
        String challengeId,
        String maskedEmail
    ) {
        String destination =
            maskedEmail == null || maskedEmail.isBlank()
                ? "the email address you entered"
                : maskedEmail;

        OtpDialog.Result result = OtpDialog.show(
            overlay.getScene() == null
                ? null
                : overlay.getScene().getWindow(),
            "Verify your email",
            "Complete account creation",
            destination,
            "Verify Account"
        );

        if (
            result.action() ==
            OtpDialog.Action.RESEND
        ) {
            resendRegistrationCode(
                createBtn,
                challengeId,
                maskedEmail
            );
        } else if (
            result.action() ==
            OtpDialog.Action.VERIFY
        ) {
            verifyRegistration(
                createBtn,
                challengeId,
                result.code(),
                maskedEmail
            );
        } else {
            draft.setPendingVerification(
                challengeId,
                maskedEmail
            );

            createBtn.setText(
                "Continue Email Verification"
            );
            createBtn.setDisable(false);

            AlertUtil.showInline(
                overlay,
                "Your account details are saved. Click Continue Email Verification when you are ready.",
                AlertUtil.Type.INFO
            );
        }
    }

    private void verifyRegistration(
        Button createBtn,
        String challengeId,
        String code,
        String maskedEmail
    ) {
        createBtn.setText(
            "Verifying email..."
        );
        createBtn.setDisable(true);

        Thread thread = new Thread(() -> {
            try {
                String body =
                    JsonParser.buildJson(
                        "challengeId",
                        challengeId,
                        "otp",
                        code
                    );

                HttpResponse<String> response =
                    ApiClient.postPublic(
                        "/auth/verify-registration",
                        body
                    );

                Platform.runLater(() -> {
                    createBtn.setText(
                        "Create My Account 🎉"
                    );
                    createBtn.setDisable(false);

                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(
                                response.body()
                            ),
                            AlertUtil.Type.ERROR
                        );

                        showRegistrationVerification(
                            createBtn,
                            challengeId,
                            maskedEmail
                        );
                        return;
                    }

                    finishVerifiedRegistration(
                        response.body()
                    );
                });

            } catch (Exception exception) {
                Platform.runLater(() -> {
                    createBtn.setText(
                        "Create My Account 🎉"
                    );
                    createBtn.setDisable(false);

                    AlertUtil.showInline(
                        overlay,
                        "EduLink is temporarily unavailable. Please try again shortly.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    private void resendRegistrationCode(
        Button createBtn,
        String challengeId,
        String maskedEmail
    ) {
        createBtn.setText(
            "Sending new code..."
        );
        createBtn.setDisable(true);

        Thread thread = new Thread(() -> {
            try {
                String body =
                    JsonParser.buildJson(
                        "challengeId",
                        challengeId
                    );

                HttpResponse<String> response =
                    ApiClient.postPublic(
                        "/auth/resend-registration-code",
                        body
                    );

                Platform.runLater(() -> {
                    createBtn.setText(
                        "Create My Account 🎉"
                    );
                    createBtn.setDisable(false);

                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(
                                response.body()
                            ),
                            AlertUtil.Type.ERROR
                        );
                        return;
                    }

                    AlertUtil.showInline(
                        overlay,
                        JsonParser.getString(
                            response.body(),
                            "message"
                        ),
                        AlertUtil.Type.SUCCESS
                    );

                    showRegistrationVerification(
                        createBtn,
                        challengeId,
                        maskedEmail
                    );
                });

            } catch (Exception exception) {
                Platform.runLater(() -> {
                    createBtn.setText(
                        "Create My Account 🎉"
                    );
                    createBtn.setDisable(false);

                    AlertUtil.showInline(
                        overlay,
                        "The new code could not be sent. Check your internet connection and try again.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    private void finishVerifiedRegistration(
        String responseBody
    ) {
        String token =
            JsonParser.getString(
                responseBody,
                "token"
            );

        String role =
            JsonParser.getString(
                responseBody,
                "role"
            );

        long userId =
            JsonParser.getLong(
                responseBody,
                "userId"
            );

        String name =
            JsonParser.getString(
                responseBody,
                "fullName"
            );

        ApiClient.setToken(token);

        ApiClient.setCurrentUser(
            role,
            userId,
            name,
            draft.getEmail()
                .trim()
        );

        registrationCompleted = true;
        draft.clear();

        completeRegistration(
            role.equalsIgnoreCase("TEACHER")
                ? "teacher"
                : "student"
        );
    }

    private void completeRegistration(String role) {
        if (!"teacher".equals(role) || selectedCertificateFile == null) {
            showSuccess(role);
            return;
        }

        Thread uploadThread = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.postFile(
                    "/users/me/certificate",
                    "file",
                    selectedCertificateFile.toPath()
                );

                Platform.runLater(() -> {
                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            "Account created, but the certificate could not be uploaded: " +
                                JsonParser.getError(response.body()),
                            AlertUtil.Type.WARNING
                        );
                    }
                    showSuccess(role);
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    AlertUtil.showInline(
                        overlay,
                        "Account created, but the certificate upload failed.",
                        AlertUtil.Type.WARNING
                    );
                    showSuccess(role);
                });
            }
        });

        uploadThread.setDaemon(true);
        uploadThread.start();
    }

    private void showSuccess(String role) {
        cardContent.getChildren().clear();

        VBox center = new VBox(20);
        center.setAlignment(Pos.CENTER);
        center.setPadding(
            new Insets(40, 20, 0, 20)
        );

        Label icon = new Label("🎉");
        icon.setFont(Font.font(64));

        ScaleTransition st =
            new ScaleTransition(
                Duration.millis(600),
                icon
            );

        st.setFromX(0.3);
        st.setToX(1);
        st.setFromY(0.3);
        st.setToY(1);

        // EASE_OUT keeps the success animation smooth and avoids
        // invalid spline control-point values.
        st.setInterpolator(Interpolator.EASE_OUT);

        st.play();

        Label title =
            new Label("Account Created!");

        title.setFont(
            Font.font(
                "Georgia",
                FontWeight.BOLD,
                26
            )
        );

        title.setStyle(
            "-fx-text-fill:" +
            AppColors.NAVY +
            ";"
        );

        VBox successBox = new VBox(8);
        successBox.setPadding(
            new Insets(16)
        );
        successBox.setMaxWidth(Double.MAX_VALUE);

        successBox.setStyle(
            "-fx-background-color:" +
            AppColors.MINT +
            ";" +
            "-fx-background-radius:16;"
        );

        successBox.setAlignment(
            Pos.CENTER_LEFT
        );

        String roleMsg =
            "teacher".equals(role)
                ? "Your teacher profile has been created. " +
                    "An admin will verify your qualification " +
                    "before your profile goes live."
                : "Welcome to EduLink GH! You can now " +
                    "browse teachers and book sessions.";

        Label msg =
            new Label("✅  " + roleMsg);

        msg.setFont(Font.font(13));

        msg.setStyle(
            "-fx-text-fill:" +
            AppColors.GREEN +
            ";"
        );

        msg.setWrapText(true);
        successBox.getChildren().add(msg);

        if ("teacher".equals(role)) {
            Label note = new Label(
                "📧  Check your email " +
                "for further instructions."
            );

            note.setFont(Font.font(12));
            note.setStyle(
                "-fx-text-fill:#555;"
            );

            successBox
                .getChildren()
                .add(note);
        }

        VBox credBox = new VBox(6);
        credBox.setPadding(
            new Insets(14)
        );
        credBox.setMaxWidth(Double.MAX_VALUE);

        credBox.setStyle(
            "-fx-background-color:" +
            AppColors.LIGHT_GOLD +
            ";" +
            "-fx-background-radius:14;"
        );

        Label credTitle =
            UIFactory.boldLabel(
                "Your Login Details",
                AppColors.NAVY,
                13
            );

        Label credEmail =
            new Label(
                "📧  " +
                ApiClient.getCurrentEmail()
            );

        credEmail.setFont(
            Font.font(13)
        );

        credEmail.setStyle(
            "-fx-text-fill:#555;"
        );

        Label credPass =
            new Label(
                "🔑  Password you just set"
            );

        credPass.setFont(
            Font.font(13)
        );

        credPass.setStyle(
            "-fx-text-fill:#555;"
        );

        credBox.getChildren().addAll(
            credTitle,
            credEmail,
            credPass
        );

        Button goBtn =
            UIFactory.primaryBtn(
                "teacher".equals(role)
                    ? "Go to My Dashboard →"
                    : "Start Learning →",
                AppColors.GREEN,
                "white"
            );

        goBtn.setMaxWidth(Double.MAX_VALUE);

        goBtn.setStyle(
            goBtn.getStyle() +
            "-fx-effect:dropshadow(" +
            "gaussian," +
            "rgba(26,122,74,0.4)," +
            "20,0,0,6" +
            ");"
        );

        goBtn.setOnAction(e ->
            MainApp.setScene(
                new AppShell(role).getView()
            )
        );

        center.getChildren().addAll(
            icon,
            title,
            successBox,
            credBox,
            goBtn
        );

        FadeTransition ft =
            new FadeTransition(
                Duration.millis(500),
                center
            );

        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();

        cardContent
            .getChildren()
            .add(center);
    }

    private void restoreDraftState() {
        selectedRole =
            draft.getRole();
        selectedLevel =
            draft.getLevel();
        selectedSubject =
            draft.getSubject();
        selectedCertificateFile =
            draft.getCertificateFile();
        currentStep =
            draft.getCurrentStep();
    }

    private void saveStepOneDraft() {
        if (fullNameField != null) {
            draft.setFullName(
                fullNameField.getText()
            );
        }

        if (emailField != null) {
            draft.setEmail(
                emailField.getText()
            );
        }

        if (phoneField != null) {
            draft.setPhone(
                phoneField.getText()
            );
        }

        if (passField != null) {
            draft.setPassword(
                passField.getText()
            );
        }

        if (confirmField != null) {
            draft.setConfirmation(
                confirmField.getText()
            );
        }

        draft.setRole(
            selectedRole
        );
    }

    private void saveVisibleDraft() {
        if (registrationCompleted) {
            return;
        }

        saveStepOneDraft();

        draft.setLevel(
            selectedLevel
        );
        draft.setSubject(
            selectedSubject
        );

        if (schoolNameField != null) {
            draft.setSchoolName(
                schoolNameField.getText()
            );
        }

        if (qualificationBox != null) {
            draft.setQualification(
                qualificationBox.getValue()
            );
        }

        draft.setCertificateFile(
            selectedCertificateFile
        );
        draft.setCurrentStep(
            currentStep
        );
    }

    private int getPasswordStrength(
        String password
    ) {
        if (
            password == null ||
            password.isEmpty()
        ) {
            return 0;
        }

        int score = 0;

        if (password.length() >= 8) {
            score++;
        }

        if (password.matches(".*[A-Z].*")) {
            score++;
        }

        if (password.matches(".*[0-9].*")) {
            score++;
        }

        if (
            password.matches(
                ".*[^a-zA-Z0-9].*"
            )
        ) {
            score++;
        }

        return score;
    }

    private void markError(
        TextInputControl field,
        String message
    ) {
        field.setStyle(
            field.getStyle()
                .replace(
                    "#E8EDF5",
                    AppColors.CORAL
                )
                .replace(
                    AppColors.GREEN,
                    AppColors.CORAL
                )
        );

        if (
            field.getParent()
                instanceof VBox parent
        ) {
            parent.getChildren()
                .removeIf(node ->
                    node instanceof Label label &&
                    "field-error".equals(
                        label.getId()
                    )
                );

            Label errorLabel =
                new Label("⚠  " + message);

            errorLabel.setId("field-error");
            errorLabel.setFont(Font.font(11));

            errorLabel.setStyle(
                "-fx-text-fill:" +
                AppColors.CORAL +
                ";"
            );

            int index =
                parent
                    .getChildren()
                    .indexOf(field);

            parent.getChildren().add(
                index + 1,
                errorLabel
            );
        }
    }

    private VBox buildRoleCard(
        String id,
        String label,
        String icon,
        String description
    ) {
        VBox card = new VBox(6);
        card.setAlignment(Pos.CENTER);

        card.setPadding(
            new Insets(16, 12, 16, 12)
        );

        String base =
            "-fx-background-radius:16;" +
            "-fx-border-radius:16;" +
            "-fx-border-width:2;" +
            "-fx-cursor:hand;";

        String unselected =
            base +
            "-fx-background-color:#FAFAFA;" +
            "-fx-border-color:#E8E8E8;";

        String selected =
            base +
            "-fx-background-color:" +
            AppColors.MINT +
            ";" +
            "-fx-border-color:" +
            AppColors.GREEN +
            ";";

        card.setStyle(
            id.equals(selectedRole)
                ? selected
                : unselected
        );

        Label iconLabel =
            new Label(icon);

        iconLabel.setFont(
            Font.font(28)
        );

        Label nameLabel =
            new Label(label);

        nameLabel.setFont(
            Font.font(
                "System",
                FontWeight.BOLD,
                14
            )
        );

        nameLabel.setStyle(
            "-fx-text-fill:" +
            (
                id.equals(selectedRole)
                    ? AppColors.GREEN
                    : AppColors.NAVY
            ) +
            ";"
        );

        Label descriptionLabel =
            new Label(description);

        descriptionLabel.setFont(
            Font.font(11)
        );

        descriptionLabel.setStyle(
            "-fx-text-fill:#888888;"
        );

        card.getChildren().addAll(
            iconLabel,
            nameLabel,
            descriptionLabel
        );

        card.setOnMouseClicked(e -> {
            selectedRole = id;
            draft.setRole(id);

            selectedLevel =
                draft.getLevel();
            selectedSubject =
                draft.getSubject();
            selectedCertificateFile =
                draft.getCertificateFile();

            if (
                card.getParent()
                    instanceof HBox row
            ) {
                row.getChildren()
                    .forEach(child -> {
                        if (
                            child instanceof VBox roleCard
                        ) {
                            boolean isSelected =
                                roleCard == card;

                            roleCard.setStyle(
                                isSelected
                                    ? selected
                                    : unselected
                            );

                            roleCard
                                .getChildren()
                                .stream()
                                .filter(childNode ->
                                    childNode
                                        instanceof Label itemLabel &&
                                    itemLabel
                                        .getFont()
                                        .getSize() == 14
                                )
                                .forEach(childNode ->
                                    ((Label) childNode)
                                        .setStyle(
                                            "-fx-text-fill:" +
                                            (
                                                isSelected
                                                    ? AppColors.GREEN
                                                    : AppColors.NAVY
                                            ) +
                                            ";"
                                        )
                                );
                        }
                    });
            }
        });

        return card;
    }

    private Button buildPillToggle(
        String text,
        String activeColor,
        String activeBackground,
        HBox container
    ) {
        Button btn = new Button(text);

        btn.setPadding(
            new Insets(9, 18, 9, 18)
        );

        String base =
            "-fx-background-radius:20;" +
            "-fx-border-radius:20;" +
            "-fx-border-width:2;" +
            "-fx-font-size:13px;" +
            "-fx-font-weight:bold;" +
            "-fx-cursor:hand;";

        boolean initiallySelected =
            text.equals(selectedLevel);

        btn.setStyle(
            base +
            (
                initiallySelected
                    ? "-fx-background-color:" +
                        activeBackground +
                        ";" +
                        "-fx-border-color:" +
                        activeColor +
                        ";" +
                        "-fx-text-fill:" +
                        activeColor +
                        ";"
                    : "-fx-background-color:white;" +
                        "-fx-border-color:#E8E8E8;" +
                        "-fx-text-fill:#666;"
            )
        );

        btn.setOnAction(e -> {
            selectedLevel = text;
            draft.setLevel(text);

            if (schoolNameField != null) {
                schoolNameField.setDisable(false);
                schoolNameField.setPromptText(
                    "e.g. Accra Academy"
                );
            }

            container
                .getChildren()
                .forEach(child -> {
                    if (
                        child instanceof Button button
                    ) {
                        button.setStyle(
                            base +
                            (
                                button == btn
                                    ? "-fx-background-color:" +
                                        activeBackground +
                                        ";" +
                                        "-fx-border-color:" +
                                        activeColor +
                                        ";" +
                                        "-fx-text-fill:" +
                                        activeColor +
                                        ";"
                                    : "-fx-background-color:white;" +
                                        "-fx-border-color:#E8E8E8;" +
                                        "-fx-text-fill:#666;"
                            )
                        );
                    }
                });
        });

        return btn;
    }

    private Button buildFlowPill(
        String text,
        String activeColor,
        String activeBackground,
        FlowPane container
    ) {
        Button btn = new Button(text);

        btn.setPadding(
            new Insets(8, 14, 8, 14)
        );

        String base =
            "-fx-background-radius:20;" +
            "-fx-border-radius:20;" +
            "-fx-border-width:2;" +
            "-fx-font-size:12px;" +
            "-fx-font-weight:600;" +
            "-fx-cursor:hand;";

        boolean initiallySelected =
            text.equals(selectedSubject);

        btn.setStyle(
            base +
            (
                initiallySelected
                    ? "-fx-background-color:" +
                        activeBackground +
                        ";" +
                        "-fx-border-color:" +
                        activeColor +
                        ";" +
                        "-fx-text-fill:" +
                        activeColor +
                        ";"
                    : "-fx-background-color:white;" +
                        "-fx-border-color:#E8E8E8;" +
                        "-fx-text-fill:#666;"
            )
        );

        btn.setOnAction(e -> {
            selectedSubject = text;
            draft.setSubject(text);

            container
                .getChildren()
                .forEach(child -> {
                    if (
                        child instanceof Button button
                    ) {
                        button.setStyle(
                            base +
                            (
                                button == btn
                                    ? "-fx-background-color:" +
                                        activeBackground +
                                        ";" +
                                        "-fx-border-color:" +
                                        activeColor +
                                        ";" +
                                        "-fx-text-fill:" +
                                        activeColor +
                                        ";"
                                    : "-fx-background-color:white;" +
                                        "-fx-border-color:#E8E8E8;" +
                                        "-fx-text-fill:#666;"
                            )
                        );
                    }
                });
        });

        return btn;
    }
}