package com.edulinkgh.views;

import com.edulinkgh.utils.ProfilePhotoControl;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.AcademicOptions;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.FormSubmitUtil;
import com.edulinkgh.utils.ApiClient;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.JsonParser;
import com.edulinkgh.utils.UIFactory;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;

import java.io.File;
import java.net.http.HttpResponse;

public class TeacherProfilePage {

    private ProfilePhotoControl profilePhoto;

    private static final String PILL_BASE =
        "-fx-background-radius:20;" +
        "-fx-border-radius:20;" +
        "-fx-border-width:2;" +
        "-fx-font-size:12px;" +
        "-fx-cursor:hand;";

    private static final String PILL_INACTIVE =
        PILL_BASE +
        "-fx-background-color:white;" +
        "-fx-border-color:#E8E8E8;" +
        "-fx-text-fill:#666666;";

    private static final String PILL_ACTIVE =
        PILL_BASE +
        "-fx-background-color:" + AppColors.MINT + ";" +
        "-fx-border-color:" + AppColors.GREEN + ";" +
        "-fx-text-fill:" + AppColors.GREEN + ";";

    private File selectedCertificate;

    public Parent getView(Runnable onBack) {
        StackPane overlay = new StackPane();

        VBox root = new VBox(0);
        root.setPrefSize(480, 820);
        root.setMaxWidth(Double.MAX_VALUE);
        root.setMaxHeight(Double.MAX_VALUE);
        root.setStyle("-fx-background-color:" + AppColors.BG + ";");

        String initialName = safe(
            ApiClient.getCurrentUserName(),
            "Teacher"
        );

        String initialEmail = safe(
            ApiClient.getCurrentEmail(),
            ""
        );

        Label headerName = new Label(initialName);
        Label headerStatus = new Label("Teacher profile");
        VBox header = buildHeader(
            initialName,
            headerName,
            headerStatus,
            overlay,
            onBack
        );

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle(
            "-fx-background-color:transparent;" +
            "-fx-background:transparent;" +
            "-fx-border-color:transparent;"
        );
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        VBox card = new VBox(18);
        card.setPadding(new Insets(32, 24, 48, 24));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:28 28 0 0;"
        );
        card.setTranslateY(-28);

        VBox nameBox = UIFactory.labeledField(
            "Full Name",
            "Your full name",
            false
        );
        VBox emailBox = UIFactory.labeledField(
            "Email Address",
            "your@email.com",
            false
        );
        VBox phoneBox = UIFactory.labeledField(
            "Phone Number",
            "0241234567",
            false
        );
        VBox bioBox = UIFactory.labeledField(
            "Short Bio",
            "Tell students about your teaching experience",
            false
        );
        Label qualificationLabel =
            sectionLabel("HIGHEST QUALIFICATION");

        ComboBox<String> qualificationField =
            new ComboBox<>();

        qualificationField.getItems().addAll(
            AcademicOptions.QUALIFICATIONS
        );

        qualificationField.setPromptText(
            "Select highest qualification"
        );

        qualificationField.setMaxWidth(
            Double.MAX_VALUE
        );

        Label universityRule = new Label(
            "University tutors require at least a Degree."
        );
        universityRule.setFont(Font.font(11));
        universityRule.setStyle(
            "-fx-text-fill:#718096;"
        );
        universityRule.setWrapText(true);

        VBox qualificationBox = new VBox(
            6,
            qualificationLabel,
            qualificationField,
            universityRule
        );

        TextField nameField = fieldFrom(nameBox);
        TextField emailField = fieldFrom(emailBox);
        TextField phoneField = fieldFrom(phoneBox);
        TextField bioField = fieldFrom(bioBox);

        emailField.setText(initialEmail);
        emailField.setEditable(false);
        emailField.setFocusTraversable(false);
        emailField.setStyle(
            emailField.getStyle() +
            "-fx-background-color:#F4F6F8;" +
            "-fx-text-fill:#777777;"
        );

        phoneField.textProperty().addListener(
            (observable, oldValue, newValue) -> {
                String digits = newValue.replaceAll("[^0-9]", "");
                if (digits.length() > 10) {
                    digits = digits.substring(0, 10);
                }
                if (!newValue.equals(digits)) {
                    phoneField.setText(digits);
                }
            }
        );

        String[] selectedSubject = {""};
        String[] selectedLevel = {""};

        Label subjectLabel = sectionLabel("SUBJECT");
        FlowPane subjectFlow = new FlowPane(8, 8);
        subjectFlow.setMaxWidth(Double.MAX_VALUE);

        String[] subjects =
            AcademicOptions.TUTOR_SUBJECTS;

        for (String subject : subjects) {
            subjectFlow.getChildren().add(
                selectablePill(
                    subject,
                    subjectFlow,
                    selectedSubject
                )
            );
        }

        Label levelLabel = sectionLabel("TEACHING LEVEL");
        FlowPane levelFlow = new FlowPane(8, 8);
        levelFlow.setMaxWidth(Double.MAX_VALUE);

        String[] levels =
            AcademicOptions.TEACHING_LEVELS;

        for (String level : levels) {
            levelFlow.getChildren().add(
                selectablePill(
                    level,
                    levelFlow,
                    selectedLevel
                )
            );
        }

        Label certificateLabel = sectionLabel("UPDATE CERTIFICATE");
        Label selectedFileLabel = new Label("No new file selected");
        selectedFileLabel.setFont(Font.font(11));
        selectedFileLabel.setStyle("-fx-text-fill:#888888;");

        VBox uploadBox = buildUploadBox(selectedFileLabel);

        Label loadingLabel = new Label("Loading your profile...");
        loadingLabel.setStyle(
            "-fx-text-fill:#888888;" +
            "-fx-font-size:13px;"
        );

        Button saveButton = UIFactory.primaryBtn(
            "Save Changes ✓",
            AppColors.GREEN,
            "white"
        );
        saveButton.setMaxWidth(Double.MAX_VALUE);
        saveButton.setDisable(true);
        saveButton.setStyle(
            saveButton.getStyle() +
            "-fx-effect:dropshadow(" +
            "gaussian,rgba(26,122,74,0.35),20,0,0,6" +
            ");"
        );

        card.getChildren().addAll(
            UIFactory.heading("Personal Information", 16),
            nameBox,
            emailBox,
            phoneBox,
            bioBox,
            UIFactory.heading("Teaching Information", 16),
            subjectLabel,
            subjectFlow,
            levelLabel,
            levelFlow,
            qualificationBox,
            certificateLabel,
            uploadBox,
            loadingLabel,
            saveButton
        );

        saveButton.setOnAction(event -> saveProfile(
            overlay,
            saveButton,
            headerName,
            headerStatus,
            nameField,
            emailField,
            phoneField,
            bioField,
            qualificationField,
            selectedSubject[0],
            selectedLevel[0]
        ));

        FormSubmitUtil.bind(
            card,
            saveButton
        );

        loadProfile(
            overlay,
            card,
            loadingLabel,
            saveButton,
            headerName,
            headerStatus,
            nameField,
            emailField,
            phoneField,
            bioField,
            qualificationField,
            subjectFlow,
            levelFlow,
            selectedSubject,
            selectedLevel
        );

        scrollPane.setContent(card);
        root.getChildren().addAll(header, scrollPane);
        overlay.getChildren().add(root);
        StackPane.setAlignment(root, Pos.TOP_LEFT);

        return overlay;
    }

    private VBox buildHeader(
        String currentName,
        Label nameLabel,
        Label statusLabel,
        StackPane overlay,
        Runnable onBack
    ) {
        VBox header = new VBox(0);
        header.setPadding(new Insets(40, 28, 70, 28));
        header.setMaxWidth(Double.MAX_VALUE);

        Stop[] stops = {
            new Stop(0, Color.web(AppColors.GREEN)),
            new Stop(1, Color.web("#0e5c35"))
        };

        header.setBackground(
            new Background(
                new BackgroundFill(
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
                )
            )
        );

        Button back = new Button("← Back");
        back.setStyle(
            "-fx-background-color:rgba(255,255,255,0.18);" +
            "-fx-text-fill:white;" +
            "-fx-background-radius:10;" +
            "-fx-padding:8 14 8 14;" +
            "-fx-font-size:13px;" +
            "-fx-cursor:hand;"
        );
        back.setOnAction(event -> {
            if (onBack != null) {
                onBack.run();
            }
        });
        VBox.setMargin(back, new Insets(0, 0, 16, 0));

        String initials = initials(currentName);

        VBox avatarSection = new VBox(8);
        avatarSection.setAlignment(Pos.CENTER);

        profilePhoto = new ProfilePhotoControl(
            currentName,
            "#2c9e6e",
            76
        );
        profilePhoto.enableUpload(overlay);
        profilePhoto.loadCurrentPhoto();

        Button removePhoto =
            profilePhoto.createRemoveButton(
                overlay
            );

        nameLabel.setFont(
            Font.font("Georgia", FontWeight.BOLD, 20)
        );
        nameLabel.setStyle("-fx-text-fill:white;");

        statusLabel.setFont(Font.font(12));
        statusLabel.setStyle(
            "-fx-text-fill:rgba(255,255,255,0.80);"
        );

        avatarSection.getChildren().addAll(
            profilePhoto,
            removePhoto,
            nameLabel,
            statusLabel
        );

        header.getChildren().addAll(
            back,
            avatarSection
        );

        return header;
    }

    private VBox buildUploadBox(Label selectedFileLabel) {
        VBox uploadBox = new VBox(8);
        uploadBox.setAlignment(Pos.CENTER);
        uploadBox.setPadding(new Insets(18));
        uploadBox.setMaxWidth(Double.MAX_VALUE);

        String normalStyle =
            "-fx-border-color:#D0D8E8;" +
            "-fx-border-style:dashed;" +
            "-fx-border-radius:14;" +
            "-fx-border-width:2;" +
            "-fx-background-color:#FAFCFF;" +
            "-fx-background-radius:14;" +
            "-fx-cursor:hand;";

        String selectedStyle =
            "-fx-border-color:" + AppColors.GREEN + ";" +
            "-fx-border-style:dashed;" +
            "-fx-border-radius:14;" +
            "-fx-border-width:2;" +
            "-fx-background-color:#F0FBF5;" +
            "-fx-background-radius:14;" +
            "-fx-cursor:hand;";

        uploadBox.setStyle(normalStyle);

        Label icon = new Label("📄");
        icon.setFont(Font.font(27));

        Label text = new Label(
            "Click to choose a new certificate"
        );
        text.setFont(
            Font.font("System", FontWeight.SEMI_BOLD, 13)
        );
        text.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );

        Label format = new Label(
            "PDF, JPG or PNG · Maximum 5MB"
        );
        format.setFont(Font.font(11));
        format.setStyle("-fx-text-fill:#AAAAAA;");

        uploadBox.getChildren().addAll(
            icon,
            text,
            format,
            selectedFileLabel
        );

        uploadBox.setOnMouseClicked(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Select Certificate");
            chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                    "Documents",
                    "*.pdf",
                    "*.jpg",
                    "*.jpeg",
                    "*.png"
                )
            );

            File file = chooser.showOpenDialog(
                MainApp.primaryStage
            );

            if (file != null) {
                selectedCertificate = file;
                selectedFileLabel.setText(
                    "✓ " + file.getName()
                );
                selectedFileLabel.setStyle(
                    "-fx-text-fill:" + AppColors.GREEN + ";" +
                    "-fx-font-size:11px;"
                );
                uploadBox.setStyle(selectedStyle);
            }
        });

        return uploadBox;
    }

    private void loadProfile(
        StackPane overlay,
        VBox card,
        Label loadingLabel,
        Button saveButton,
        Label headerName,
        Label headerStatus,
        TextField nameField,
        TextField emailField,
        TextField phoneField,
        TextField bioField,
        ComboBox<String> qualificationField,
        FlowPane subjectFlow,
        FlowPane levelFlow,
        String[] selectedSubject,
        String[] selectedLevel
    ) {
        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response =
                    ApiClient.get("/users/me");

                Platform.runLater(() -> {
                    card.getChildren().remove(loadingLabel);

                    if (!ApiClient.isSuccess(response)) {
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(response.body()),
                            AlertUtil.Type.ERROR
                        );
                        return;
                    }

                    String body = response.body();
                    String fullName = JsonParser.getString(
                        body,
                        "fullName"
                    );
                    String subject = JsonParser.getString(
                        body,
                        "subject"
                    );
                    String level = JsonParser.getString(
                        body,
                        "teachingLevel"
                    );
                    boolean verified = JsonParser.getBoolean(
                        body,
                        "qualificationVerified"
                    );

                    nameField.setText(fullName);
                    emailField.setText(
                        JsonParser.getString(body, "email")
                    );
                    phoneField.setText(
                        JsonParser.getString(body, "phone")
                    );
                    bioField.setText(
                        JsonParser.getString(body, "bio")
                    );
                    qualificationField.setValue(
                        JsonParser.getString(
                            body,
                            "qualification"
                        )
                    );

                    selectedSubject[0] = subject;
                    selectedLevel[0] = level;
                    selectPill(subjectFlow, subject);
                    selectPill(levelFlow, level);

                    headerName.setText(
                        fullName.isBlank()
                            ? "Teacher"
                            : fullName
                    );
                    headerStatus.setText(
                        verified
                            ? "✓ Verified Teacher"
                            : "Verification pending"
                    );

                    saveButton.setDisable(false);
                });

            } catch (Exception exception) {
                exception.printStackTrace();
                Platform.runLater(() -> {
                    card.getChildren().remove(loadingLabel);
                    AlertUtil.showInline(
                        overlay,
                        "Could not load your profile. " +
                        "Make sure the backend is running.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    private void saveProfile(
        StackPane overlay,
        Button saveButton,
        Label headerName,
        Label headerStatus,
        TextField nameField,
        TextField emailField,
        TextField phoneField,
        TextField bioField,
        ComboBox<String> qualificationField,
        String subject,
        String teachingLevel
    ) {
        String fullName = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String qualification =
            qualificationField.getValue() == null
                ? ""
                : qualificationField
                    .getValue()
                    .trim();

        if (fullName.isBlank()) {
            AlertUtil.showInline(
                overlay,
                "Full name is required.",
                AlertUtil.Type.WARNING
            );
            return;
        }

        if (!phone.matches("\\d{10}")) {
            AlertUtil.showInline(
                overlay,
                "Phone number must contain exactly 10 digits.",
                AlertUtil.Type.WARNING
            );
            return;
        }

        if (subject == null || subject.isBlank()) {
            AlertUtil.showInline(
                overlay,
                "Select the subject you teach.",
                AlertUtil.Type.WARNING
            );
            return;
        }

        if (teachingLevel == null || teachingLevel.isBlank()) {
            AlertUtil.showInline(
                overlay,
                "Select your teaching level.",
                AlertUtil.Type.WARNING
            );
            return;
        }

        if (qualification.isBlank()) {
            AlertUtil.showInline(
                overlay,
                "Select your highest qualification.",
                AlertUtil.Type.WARNING
            );
            return;
        }

        if (
            AcademicOptions.isUniversityLevel(
                teachingLevel
            ) &&
            !AcademicOptions.isUniversityTutorQualified(
                qualification
            )
        ) {
            AlertUtil.showInline(
                overlay,
                AcademicOptions
                    .universityQualificationMessage(),
                AlertUtil.Type.WARNING
            );
            return;
        }

        saveButton.setText("Saving...");
        saveButton.setDisable(true);

        String json = JsonParser.buildJson(
            "fullName", fullName,
            "phone", phone,
            "bio", bioField.getText().trim(),
            "subject", subject,
            "teachingLevel", teachingLevel,
            "qualification", qualification
        );

        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response =
                    ApiClient.put("/users/me", json);

                if (!ApiClient.isSuccess(response)) {
                    Platform.runLater(() -> {
                        resetSaveButton(saveButton);
                        AlertUtil.showInline(
                            overlay,
                            JsonParser.getError(response.body()),
                            AlertUtil.Type.ERROR
                        );
                    });
                    return;
                }

                if (selectedCertificate != null) {
                    HttpResponse<String> uploadResponse =
                        ApiClient.postFile(
                            "/users/me/certificate",
                            "file",
                            selectedCertificate.toPath()
                        );

                    if (!ApiClient.isSuccess(uploadResponse)) {
                        Platform.runLater(() -> {
                            resetSaveButton(saveButton);
                            AlertUtil.showInline(
                                overlay,
                                "Profile details were saved, but the " +
                                "certificate upload failed: " +
                                JsonParser.getError(
                                    uploadResponse.body()
                                ),
                                AlertUtil.Type.WARNING
                            );
                        });
                        return;
                    }
                }

                Platform.runLater(() -> {
                    resetSaveButton(saveButton);
                    headerName.setText(fullName);
                    headerStatus.setText(
                        selectedCertificate != null
                            ? "Verification pending"
                            : headerStatus.getText()
                    );

                    ApiClient.setCurrentUser(
                        ApiClient.getCurrentRole(),
                        ApiClient.getCurrentUserId(),
                        fullName,
                        emailField.getText().trim()
                    );

                    selectedCertificate = null;

                    AlertUtil.showInline(
                        overlay,
                        "Profile updated successfully.",
                        AlertUtil.Type.SUCCESS
                    );
                });

            } catch (Exception exception) {
                exception.printStackTrace();
                Platform.runLater(() -> {
                    resetSaveButton(saveButton);
                    AlertUtil.showInline(
                        overlay,
                        "Could not save your profile. " +
                        "Check the backend connection.",
                        AlertUtil.Type.ERROR
                    );
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    private void resetSaveButton(Button button) {
        button.setText("Save Changes ✓");
        button.setDisable(false);
    }

    private Button selectablePill(
        String text,
        FlowPane container,
        String[] selection
    ) {
        Button button = new Button(text);
        button.setPadding(new Insets(8, 14, 8, 14));
        button.setStyle(PILL_INACTIVE);

        button.setOnAction(event -> {
            selection[0] = text;
            selectPill(container, text);
        });

        return button;
    }

    private void selectPill(
        FlowPane container,
        String selectedValue
    ) {
        container.getChildren().forEach(node -> {
            if (node instanceof Button button) {
                button.setStyle(
                    button.getText().equals(selectedValue)
                        ? PILL_ACTIVE
                        : PILL_INACTIVE
                );
            }
        });
    }

    private Label sectionLabel(String text) {
        Label label = new Label(text);
        label.setFont(
            Font.font("System", FontWeight.BOLD, 12)
        );
        label.setStyle(
            "-fx-text-fill:" + AppColors.NAVY + ";"
        );
        return label;
    }

    private TextField fieldFrom(VBox box) {
        return (TextField) box.getChildren().get(1);
    }

    private String initials(String name) {
        String value = safe(name, "Teacher").trim();
        String[] parts = value.split("\\s+");

        if (parts.length >= 2) {
            return (
                parts[0].substring(0, 1) +
                parts[1].substring(0, 1)
            ).toUpperCase();
        }

        return value.substring(0, 1).toUpperCase();
    }

    private String safe(String value, String fallback) {
        return value == null || value.isBlank()
            ? fallback
            : value;
    }
}
