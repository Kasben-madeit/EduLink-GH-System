package com.edulinkgh.dto;

import com.edulinkgh.models.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AuthDTOs {

    public static class RegisterRequest {
        @NotBlank
        private String fullName;

        @Email
        @NotBlank
        private String email;

        @NotBlank
        @Size(min = 8)
        private String password;

        @NotBlank
        @Pattern(
            regexp = "\\d{10}",
            message = "Phone number must contain exactly 10 digits"
        )
        private String phone;

        @NotNull
        private User.Role role;

        private String schoolName;
        private String schoolLevel;
        private String subject;
        private String teachingLevel;
        private String qualification;

        @Size(max = 100)
        private String deviceId;

        @Size(max = 180)
        private String deviceName;

        public RegisterRequest() {
        }

        public String getFullName() {
            return fullName;
        }

        public String getEmail() {
            return email;
        }

        public String getPassword() {
            return password;
        }

        public String getPhone() {
            return phone;
        }

        public User.Role getRole() {
            return role;
        }

        public String getSchoolName() {
            return schoolName;
        }

        public String getSchoolLevel() {
            return schoolLevel;
        }

        public String getSubject() {
            return subject;
        }

        public String getTeachingLevel() {
            return teachingLevel;
        }

        public String getQualification() {
            return qualification;
        }

        public String getDeviceId() {
            return deviceId;
        }

        public String getDeviceName() {
            return deviceName;
        }

        public void setFullName(String value) {
            fullName = value;
        }

        public void setEmail(String value) {
            email = value;
        }

        public void setPassword(String value) {
            password = value;
        }

        public void setPhone(String value) {
            phone = value;
        }

        public void setRole(User.Role value) {
            role = value;
        }

        public void setSchoolName(String value) {
            schoolName = value;
        }

        public void setSchoolLevel(String value) {
            schoolLevel = value;
        }

        public void setSubject(String value) {
            subject = value;
        }

        public void setTeachingLevel(String value) {
            teachingLevel = value;
        }

        public void setQualification(String value) {
            qualification = value;
        }

        public void setDeviceId(String value) {
            deviceId = value;
        }

        public void setDeviceName(String value) {
            deviceName = value;
        }
    }

    public static class LoginRequest {
        @Email
        @NotBlank
        private String email;

        @NotBlank
        private String password;

        @NotBlank
        @Size(max = 100)
        private String deviceId;

        @Size(max = 180)
        private String deviceName;

        public LoginRequest() {
        }

        public String getEmail() {
            return email;
        }

        public String getPassword() {
            return password;
        }

        public String getDeviceId() {
            return deviceId;
        }

        public String getDeviceName() {
            return deviceName;
        }

        public void setEmail(String value) {
            email = value;
        }

        public void setPassword(String value) {
            password = value;
        }

        public void setDeviceId(String value) {
            deviceId = value;
        }

        public void setDeviceName(String value) {
            deviceName = value;
        }
    }

    public static class VerifyDeviceRequest {
        @NotBlank
        private String challengeId;

        @NotBlank
        @Pattern(
            regexp = "\\d{6}",
            message = "Enter the complete 6-digit security code"
        )
        private String otp;

        public VerifyDeviceRequest() {
        }

        public String getChallengeId() {
            return challengeId;
        }

        public String getOtp() {
            return otp;
        }

        public void setChallengeId(String value) {
            challengeId = value;
        }

        public void setOtp(String value) {
            otp = value;
        }
    }

    public static class VerifyRegistrationRequest {
        @NotBlank
        private String challengeId;

        @NotBlank
        @Pattern(
            regexp = "\\d{6}",
            message = "Enter the complete 6-digit verification code"
        )
        private String otp;

        public VerifyRegistrationRequest() {
        }

        public String getChallengeId() {
            return challengeId;
        }

        public String getOtp() {
            return otp;
        }

        public void setChallengeId(String value) {
            challengeId = value;
        }

        public void setOtp(String value) {
            otp = value;
        }
    }

    public static class ResendCodeRequest {
        @NotBlank
        private String challengeId;

        public ResendCodeRequest() {
        }

        public String getChallengeId() {
            return challengeId;
        }

        public void setChallengeId(String value) {
            challengeId = value;
        }
    }

    public static class AuthResponse {
        private String token;
        private String role;
        private Long userId;
        private String fullName;
        private String email;
        private boolean qualificationVerified;

        public AuthResponse() {
        }

        public String getToken() {
            return token;
        }

        public String getRole() {
            return role;
        }

        public Long getUserId() {
            return userId;
        }

        public String getFullName() {
            return fullName;
        }

        public String getEmail() {
            return email;
        }

        public boolean isQualificationVerified() {
            return qualificationVerified;
        }

        public void setToken(String value) {
            token = value;
        }

        public void setRole(String value) {
            role = value;
        }

        public void setUserId(Long value) {
            userId = value;
        }

        public void setFullName(String value) {
            fullName = value;
        }

        public void setEmail(String value) {
            email = value;
        }

        public void setQualificationVerified(boolean value) {
            qualificationVerified = value;
        }

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private final AuthResponse response =
                new AuthResponse();

            public Builder token(String value) {
                response.token = value;
                return this;
            }

            public Builder role(String value) {
                response.role = value;
                return this;
            }

            public Builder userId(Long value) {
                response.userId = value;
                return this;
            }

            public Builder fullName(String value) {
                response.fullName = value;
                return this;
            }

            public Builder email(String value) {
                response.email = value;
                return this;
            }

            public Builder qualificationVerified(
                boolean value
            ) {
                response.qualificationVerified = value;
                return this;
            }

            public AuthResponse build() {
                return response;
            }
        }
    }
}
