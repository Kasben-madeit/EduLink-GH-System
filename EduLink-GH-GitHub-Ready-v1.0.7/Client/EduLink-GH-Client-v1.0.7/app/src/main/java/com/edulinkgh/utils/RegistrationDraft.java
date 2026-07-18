package com.edulinkgh.utils;

import java.io.File;

/**
 * Keeps an unfinished registration available while the application is open.
 *
 * Nothing in this draft is written to disk. Passwords remain in memory only
 * and the complete draft is cleared immediately after successful registration.
 */
public final class RegistrationDraft {

    private static final RegistrationDraft INSTANCE =
        new RegistrationDraft();

    private String fullName = "";
    private String email = "";
    private String phone = "";
    private String password = "";
    private String confirmation = "";

    private String role = "student";
    private String level = "";
    private String subject = "";
    private String schoolName = "";
    private String qualification = "";
    private File certificateFile;

    private int currentStep = 1;

    private String pendingChallengeId = "";
    private String pendingMaskedEmail = "";
    private String pendingEmail = "";

    private RegistrationDraft() {
    }

    public static RegistrationDraft get() {
        return INSTANCE;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String value) {
        fullName = safe(value);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String value) {
        String normalized = safe(value).trim();

        if (
            !pendingEmail.isBlank() &&
            !pendingEmail.equalsIgnoreCase(normalized)
        ) {
            clearPendingVerification();
        }

        email = normalized;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String value) {
        phone = safe(value);
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String value) {
        password = safe(value);
    }

    public String getConfirmation() {
        return confirmation;
    }

    public void setConfirmation(String value) {
        confirmation = safe(value);
    }

    public String getRole() {
        return role.isBlank()
            ? "student"
            : role;
    }

    public void setRole(String value) {
        String normalized =
            safe(value).isBlank()
                ? "student"
                : value.trim().toLowerCase();

        if (!normalized.equals(role)) {
            level = "";
            subject = "";
            schoolName = "";
            qualification = "";
            certificateFile = null;
            clearPendingVerification();
        }

        role = normalized;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String value) {
        level = safe(value);
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String value) {
        subject = safe(value);
    }

    public String getSchoolName() {
        return schoolName;
    }

    public void setSchoolName(String value) {
        schoolName = safe(value);
    }

    public String getQualification() {
        return qualification;
    }

    public void setQualification(String value) {
        qualification = safe(value);
    }

    public File getCertificateFile() {
        return certificateFile;
    }

    public void setCertificateFile(File value) {
        certificateFile = value;
    }

    public int getCurrentStep() {
        return currentStep;
    }

    public void setCurrentStep(int value) {
        currentStep = value == 2 ? 2 : 1;
    }

    public boolean hasAnyDetails() {
        return !fullName.isBlank() ||
            !email.isBlank() ||
            !phone.isBlank() ||
            !password.isBlank() ||
            !confirmation.isBlank() ||
            !level.isBlank() ||
            !subject.isBlank() ||
            !schoolName.isBlank() ||
            !qualification.isBlank() ||
            certificateFile != null ||
            !pendingChallengeId.isBlank();
    }

    public boolean hasStepOneDetails() {
        return !fullName.isBlank() &&
            !email.isBlank() &&
            !phone.isBlank() &&
            !password.isBlank();
    }

    public void setPendingVerification(
        String challengeId,
        String maskedEmail
    ) {
        pendingChallengeId = safe(challengeId);
        pendingMaskedEmail = safe(maskedEmail);
        pendingEmail = email;
        currentStep = 2;
    }

    public boolean hasPendingVerificationFor(
        String address
    ) {
        return !pendingChallengeId.isBlank() &&
            !pendingEmail.isBlank() &&
            pendingEmail.equalsIgnoreCase(
                safe(address).trim()
            );
    }

    public String getPendingChallengeId() {
        return pendingChallengeId;
    }

    public String getPendingMaskedEmail() {
        return pendingMaskedEmail;
    }

    public void clearPendingVerification() {
        pendingChallengeId = "";
        pendingMaskedEmail = "";
        pendingEmail = "";
    }

    public void clear() {
        fullName = "";
        email = "";
        phone = "";
        password = "";
        confirmation = "";
        role = "student";
        level = "";
        subject = "";
        schoolName = "";
        qualification = "";
        certificateFile = null;
        currentStep = 1;
        clearPendingVerification();
    }

    private String safe(String value) {
        return value == null
            ? ""
            : value;
    }
}
