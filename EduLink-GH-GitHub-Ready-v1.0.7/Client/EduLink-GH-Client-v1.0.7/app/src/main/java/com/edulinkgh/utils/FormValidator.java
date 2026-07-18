package com.edulinkgh.utils;

import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.VBox;

public class FormValidator {

    /** Marks a field red and shows an error label. Returns false if invalid. */
    public static boolean required(TextInputControl field, VBox container, String errorMsg) {
        if (field.getText() == null || field.getText().trim().isEmpty()) {
            markError(field, container, errorMsg);
            return false;
        }
        clearError(field, container);
        return true;
    }

    public static boolean email(TextInputControl field, VBox container) {
        String v = field.getText() == null ? "" : field.getText().trim();
        if (!v.matches("^[\\w._%+\\-]+@[\\w.\\-]+\\.[a-zA-Z]{2,}$")) {
            markError(field, container, "Please enter a valid email address.");
            return false;
        }
        clearError(field, container);
        return true;
    }

    public static boolean minLength(TextInputControl field, VBox container, int min) {
        String v = field.getText() == null ? "" : field.getText();
        if (v.length() < min) {
            markError(field, container, "Must be at least " + min + " characters.");
            return false;
        }
        clearError(field, container);
        return true;
    }

    public static boolean passwordsMatch(TextInputControl a, TextInputControl b, VBox containerB) {
        if (!a.getText().equals(b.getText())) {
            markError(b, containerB, "Passwords do not match.");
            return false;
        }
        clearError(b, containerB);
        return true;
    }

    public static boolean phone(TextInputControl field, VBox container) {
        String v = field.getText() == null ? "" : field.getText().replaceAll("\\s+","");
        if (!v.matches("^0[0-9]{9}$")) {
            markError(field, container, "Enter a valid Ghanaian phone number (e.g. 0241234567).");
            return false;
        }
        clearError(field, container);
        return true;
    }

    // ── Helpers ────────────────────────────────────────────────────────────
    private static void markError(TextInputControl field, VBox container, String msg) {
        field.setStyle(field.getStyle()
            .replace("#E8EDF5", AppColors.CORAL)
            .replace(AppColors.GREEN, AppColors.CORAL));

        // Remove old error label if any
        container.getChildren().removeIf(n -> n instanceof Label lbl && "err".equals(lbl.getId()));

        Label err = new Label("⚠  " + msg);
        err.setId("err");
        err.setStyle("-fx-text-fill: " + AppColors.CORAL + "; -fx-font-size: 11px;");
        int fieldIdx = container.getChildren().indexOf(field);
        container.getChildren().add(fieldIdx + 1, err);
    }

    private static void clearError(TextInputControl field, VBox container) {
        field.setStyle(field.getStyle()
            .replace(AppColors.CORAL, "#E8EDF5"));
        container.getChildren().removeIf(n -> n instanceof Label lbl && "err".equals(lbl.getId()));
    }
}
