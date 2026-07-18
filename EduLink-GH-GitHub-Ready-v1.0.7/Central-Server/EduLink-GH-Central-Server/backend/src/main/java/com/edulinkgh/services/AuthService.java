package com.edulinkgh.services;

import com.edulinkgh.dto.AuthDTOs;
import com.edulinkgh.models.TrustedDevice;
import com.edulinkgh.models.User;
import com.edulinkgh.repositories.TrustedDeviceRepository;
import com.edulinkgh.repositories.UserRepository;
import com.edulinkgh.security.JwtUtil;
import com.edulinkgh.validation.AcademicPolicy;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private static final int CODE_MIN = 100000;
    private static final int CODE_RANGE = 900000;
    private static final long CODE_MINUTES = 10;

    /**
     * Built-in demonstration accounts use fixed credentials for classroom
     * demonstrations and therefore bypass new-device and two-factor OTP.
     */
    private static final Set<String> OTP_EXEMPT_ACCOUNTS =
        Set.of(
            "admin@edulinkgh.com",
            "abena.mensah@email.com",
            "kwame.asante@email.com",
            "ama.osei@email.com",
            "kofi.boateng@email.com",
            "yaa.owusu@email.com",
            "daniel.adjei@email.com",
            "esi.mensah@email.com",
            "kojo.boateng@email.com"
        );

    private final UserRepository userRepository;
    private final TrustedDeviceRepository
        trustedDeviceRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager
        authenticationManager;
    private final UserDetailsService userDetailsService;
    private final OtpEmailService otpEmailService;

    private final SecureRandom secureRandom =
        new SecureRandom();

    private final Map<String, ResetCode> resetCodes =
        new ConcurrentHashMap<>();

    private final Map<String, DeviceChallenge>
        deviceChallenges =
            new ConcurrentHashMap<>();

    public AuthService(
        UserRepository userRepository,
        TrustedDeviceRepository
            trustedDeviceRepository,
        PasswordEncoder passwordEncoder,
        JwtUtil jwtUtil,
        AuthenticationManager authenticationManager,
        UserDetailsService userDetailsService,
        OtpEmailService otpEmailService
    ) {
        this.userRepository = userRepository;
        this.trustedDeviceRepository =
            trustedDeviceRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.authenticationManager =
            authenticationManager;
        this.userDetailsService = userDetailsService;
        this.otpEmailService = otpEmailService;
    }

    public Map<String, Object> register(
        AuthDTOs.RegisterRequest request
    ) {
        String email =
            normalizeEmail(request.getEmail());

        User.Role role = request.getRole();

        if (
            role != User.Role.STUDENT &&
            role != User.Role.TEACHER
        ) {
            throw new RuntimeException(
                "Only student and teacher accounts can be registered."
            );
        }

        validatePassword(request.getPassword());
        validateRoleDetails(request);

        String deviceId =
            isBlank(request.getDeviceId())
                ? null
                : normalizeDeviceId(
                    request.getDeviceId()
                );

        String deviceName =
            normalizeDeviceName(
                request.getDeviceName()
            );

        User user = userRepository
            .findByEmail(email)
            .orElse(null);

        if (user != null) {
            if (
                user.getStatus() !=
                User.AccountStatus.EMAIL_UNVERIFIED
            ) {
                throw new RuntimeException(
                    "Email already registered."
                );
            }

            if (
                !passwordEncoder.matches(
                    request.getPassword(),
                    user.getPassword()
                )
            ) {
                throw new RuntimeException(
                    "An unfinished account already exists for this email. Sign in with the original password to continue verification."
                );
            }
        } else {
            user = new User();
            user.setEmail(email);
        }

        user.setFullName(
            request.getFullName().trim()
        );
        user.setPassword(
            passwordEncoder.encode(
                request.getPassword()
            )
        );
        user.setPhone(
            request.getPhone().trim()
        );
        user.setRole(role);
        user.setSchoolName(
            trimToNull(
                request.getSchoolName()
            )
        );
        user.setSchoolLevel(
            trimToNull(
                request.getSchoolLevel()
            )
        );
        user.setSubject(
            trimToNull(
                request.getSubject()
            )
        );
        user.setTeachingLevel(
            trimToNull(
                request.getTeachingLevel()
            )
        );
        user.setQualification(
            trimToNull(
                request.getQualification()
            )
        );
        user.setStatus(
            User.AccountStatus.EMAIL_UNVERIFIED
        );
        user.setPendingDeviceId(deviceId);
        user.setPendingDeviceName(deviceName);

        userRepository.save(user);

        return issueRegistrationCode(
            user,
            true
        );
    }

    @Transactional
    public AuthDTOs.AuthResponse
    verifyRegistration(
        AuthDTOs.VerifyRegistrationRequest request
    ) {
        User user = userRepository
            .findByEmailVerificationChallengeId(
                request.getChallengeId()
            )
            .orElseThrow(() ->
                new RuntimeException(
                    "This verification request is no longer available. Sign in again to receive a new code."
                )
            );

        if (
            user.getStatus() !=
            User.AccountStatus.EMAIL_UNVERIFIED
        ) {
            throw new RuntimeException(
                "This account has already been verified."
            );
        }

        if (
            user.getRole() == User.Role.TEACHER &&
            (
                user.getCertificatePath() == null ||
                user.getCertificatePath().isBlank()
            )
        ) {
            throw new RuntimeException(
                "Upload your qualification certificate before completing registration."
            );
        }

        LocalDateTime expiry =
            user.getEmailVerificationExpiresAt();

        if (
            expiry == null ||
            expiry.isBefore(
                LocalDateTime.now()
            )
        ) {
            throw new RuntimeException(
                "The verification code has expired. Sign in again or request a new code."
            );
        }

        String codeHash =
            user.getEmailVerificationCodeHash();

        if (
            codeHash == null ||
            request.getOtp() == null ||
            !passwordEncoder.matches(
                request.getOtp().trim(),
                codeHash
            )
        ) {
            throw new RuntimeException(
                "The verification code is incorrect."
            );
        }

        user.setStatus(
            user.getRole() == User.Role.TEACHER
                ? User.AccountStatus
                    .PENDING_VERIFICATION
                : User.AccountStatus.ACTIVE
        );

        String deviceId =
            user.getPendingDeviceId();

        String deviceName =
            user.getPendingDeviceName();

        clearRegistrationVerification(user);
        userRepository.save(user);

        if (
            deviceId != null &&
            !deviceId.isBlank()
        ) {
            trustDevice(
                user.getId(),
                deviceId,
                deviceName
            );
        }

        return buildAuthResponse(user);
    }

    @Transactional
    public Map<String, Object>
    resendRegistrationCode(
        AuthDTOs.ResendCodeRequest request
    ) {
        User user = userRepository
            .findByEmailVerificationChallengeId(
                request.getChallengeId()
            )
            .orElseThrow(() ->
                new RuntimeException(
                    "Sign in with your email and password to continue account verification."
                )
            );

        if (
            user.getStatus() !=
            User.AccountStatus.EMAIL_UNVERIFIED
        ) {
            throw new RuntimeException(
                "This account has already been verified."
            );
        }

        String code = generateCode();

        user.setEmailVerificationCodeHash(
            passwordEncoder.encode(code)
        );
        user.setEmailVerificationExpiresAt(
            LocalDateTime.now().plusMinutes(
                CODE_MINUTES
            )
        );
        userRepository.save(user);

        otpEmailService
            .sendRegistrationVerification(
                user.getEmail(),
                code
            );

        return Map.of(
            "message",
            "A new verification code was sent to " +
                maskEmail(user.getEmail()) +
                ". Check Spam or Junk if it is not in the inbox.",
            "expiresInMinutes",
            CODE_MINUTES
        );
    }

    @Transactional
    public Object login(
        AuthDTOs.LoginRequest request
    ) {
        String email =
            normalizeEmail(request.getEmail());

        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                email,
                request.getPassword()
            )
        );

        User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                new RuntimeException(
                    "User not found."
                )
            );

        if (
            user.getStatus() ==
            User.AccountStatus.SUSPENDED
        ) {
            throw new RuntimeException(
                "Your account has been suspended. Contact support."
            );
        }

        if (
            user.getStatus() ==
            User.AccountStatus.EMAIL_UNVERIFIED
        ) {
            user.setPendingDeviceId(
                normalizeDeviceId(
                    request.getDeviceId()
                )
            );
            user.setPendingDeviceName(
                normalizeDeviceName(
                    request.getDeviceName()
                )
            );

            return issueRegistrationCode(
                user,
                false
            );
        }

        if (isOtpExemptAccount(email)) {
            deviceChallenges.entrySet()
                .removeIf(
                    entry ->
                        entry.getValue()
                            .email()
                            .equalsIgnoreCase(email)
                );

            return buildAuthResponse(user);
        }

        String deviceId =
            normalizeDeviceId(request.getDeviceId());

        String deviceName =
            normalizeDeviceName(
                request.getDeviceName()
            );

        var trustedDevice =
            trustedDeviceRepository
                .findByUserIdAndDeviceId(
                    user.getId(),
                    deviceId
                );

        if (
            trustedDevice.isPresent() &&
            !user.isTwoFactorEnabled()
        ) {
            TrustedDevice device =
                trustedDevice.get();

            device.setLastUsedAt(
                LocalDateTime.now()
            );

            if (!isBlank(deviceName)) {
                device.setDeviceName(deviceName);
            }

            trustedDeviceRepository.save(device);
            return buildAuthResponse(user);
        }

        String code = generateCode();
        String challengeId =
            UUID.randomUUID().toString();

        deviceChallenges.put(
            challengeId,
            new DeviceChallenge(
                user.getId(),
                email,
                deviceId,
                deviceName,
                code,
                Instant.now().plus(
                    CODE_MINUTES,
                    ChronoUnit.MINUTES
                )
            )
        );

        try {
            if (user.isTwoFactorEnabled()) {
                otpEmailService.sendTwoFactorLogin(
                    email,
                    code
                );
            } else {
                otpEmailService.sendDeviceLogin(
                    email,
                    code,
                    deviceName
                );
            }
        } catch (RuntimeException exception) {
            deviceChallenges.remove(
                challengeId
            );
            throw exception;
        }

        Map<String, Object> response =
            new LinkedHashMap<>();

        response.put("requiresOtp", true);
        response.put(
            "challengeId",
            challengeId
        );
        response.put(
            "message",
            user.isTwoFactorEnabled()
                ? "Enter the two-factor authentication code sent to your email."
                : "Enter the 6-digit code sent to your registered email address."
        );
        response.put("maskedEmail", maskEmail(email));
        response.put(
            "verificationType",
            user.isTwoFactorEnabled() ? "TWO_FACTOR" : "NEW_DEVICE"
        );
        response.put(
            "expiresInMinutes",
            CODE_MINUTES
        );

        return response;
    }

    public Map<String, Object>
    resendDeviceCode(
        AuthDTOs.ResendCodeRequest request
    ) {
        DeviceChallenge current =
            deviceChallenges.get(
                request.getChallengeId()
            );

        if (current == null) {
            throw new RuntimeException(
                "Sign in again to request a new security code."
            );
        }

        if (
            current.expiresAt()
                .isBefore(Instant.now())
        ) {
            deviceChallenges.remove(
                request.getChallengeId()
            );

            throw new RuntimeException(
                "The sign-in request has expired. Sign in again."
            );
        }

        String code = generateCode();

        User challengeUser = userRepository.findById(current.userId())
            .orElseThrow(() -> new RuntimeException("User not found."));

        if (challengeUser.isTwoFactorEnabled()) {
            otpEmailService.sendTwoFactorLogin(
                current.email(),
                code
            );
        } else {
            otpEmailService.sendDeviceLogin(
                current.email(),
                code,
                current.deviceName()
            );
        }

        deviceChallenges.put(
            request.getChallengeId(),
            new DeviceChallenge(
                current.userId(),
                current.email(),
                current.deviceId(),
                current.deviceName(),
                code,
                Instant.now().plus(
                    CODE_MINUTES,
                    ChronoUnit.MINUTES
                )
            )
        );

        return Map.of(
            "message",
            "A new security code was sent to " +
                maskEmail(current.email()) +
                ". Check Spam or Junk if it is not in the inbox.",
            "expiresInMinutes",
            CODE_MINUTES
        );
    }

    @Transactional
    public AuthDTOs.AuthResponse verifyDevice(
        AuthDTOs.VerifyDeviceRequest request
    ) {
        DeviceChallenge challenge =
            deviceChallenges.get(
                request.getChallengeId()
            );

        if (challenge == null) {
            throw new RuntimeException(
                "Request a new security code by signing in again."
            );
        }

        if (
            challenge.expiresAt()
                .isBefore(Instant.now())
        ) {
            deviceChallenges.remove(
                request.getChallengeId()
            );

            throw new RuntimeException(
                "The security code has expired. Sign in again."
            );
        }

        if (
            !challenge.code().equals(
                request.getOtp().trim()
            )
        ) {
            throw new RuntimeException(
                "The security code is incorrect."
            );
        }

        User user = userRepository
            .findById(challenge.userId())
            .orElseThrow(() ->
                new RuntimeException(
                    "User not found."
                )
            );

        trustDevice(
            user.getId(),
            challenge.deviceId(),
            challenge.deviceName()
        );

        deviceChallenges.remove(
            request.getChallengeId()
        );

        return buildAuthResponse(user);
    }

    public Map<String, Object> forgotPassword(
        String rawEmail
    ) {
        String email = normalizeEmail(rawEmail);

        userRepository.findByEmail(email)
            .orElseThrow(() ->
                new RuntimeException(
                    "No account found with that email."
                )
            );

        String code = generateCode();

        resetCodes.put(
            email,
            new ResetCode(
                code,
                Instant.now().plus(
                    CODE_MINUTES,
                    ChronoUnit.MINUTES
                )
            )
        );

        try {
            otpEmailService.sendPasswordReset(
                email,
                code
            );
        } catch (RuntimeException exception) {
            resetCodes.remove(email);
            throw exception;
        }

        Map<String, Object> response =
            new LinkedHashMap<>();

        response.put(
            "message",
            "A 6-digit reset code has been sent to your registered email address."
        );
        response.put(
            "expiresInMinutes",
            CODE_MINUTES
        );

        return response;
    }

    @Transactional
    public Map<String, String> resetPassword(
        String rawEmail,
        String otp,
        String newPassword
    ) {
        String email = normalizeEmail(rawEmail);
        ResetCode resetCode =
            resetCodes.get(email);

        if (resetCode == null) {
            throw new RuntimeException(
                "Request a new reset code before changing your password."
            );
        }

        if (
            resetCode.expiresAt()
                .isBefore(Instant.now())
        ) {
            resetCodes.remove(email);

            throw new RuntimeException(
                "The reset code has expired. Request a new one."
            );
        }

        if (
            otp == null ||
            !resetCode.code().equals(
                otp.trim()
            )
        ) {
            throw new RuntimeException(
                "The reset code is incorrect."
            );
        }

        validatePassword(newPassword);

        User user = userRepository
            .findByEmail(email)
            .orElseThrow(() ->
                new RuntimeException(
                    "User not found."
                )
            );

        user.setPassword(
            passwordEncoder.encode(newPassword)
        );

        userRepository.save(user);

        trustedDeviceRepository
            .deleteByUserId(user.getId());

        resetCodes.remove(email);

        return Map.of(
            "message",
            "Password reset successfully."
        );
    }

    private Map<String, Object> issueRegistrationCode(
        User user,
        boolean newApplication
    ) {
        String code = generateCode();
        String challengeId =
            UUID.randomUUID().toString();

        user.setEmailVerificationChallengeId(
            challengeId
        );
        user.setEmailVerificationCodeHash(
            passwordEncoder.encode(code)
        );
        user.setEmailVerificationExpiresAt(
            LocalDateTime.now().plusMinutes(
                CODE_MINUTES
            )
        );

        userRepository.save(user);

        otpEmailService
            .sendRegistrationVerification(
                user.getEmail(),
                code
            );

        Map<String, Object> response =
            new LinkedHashMap<>();

        response.put("requiresOtp", true);
        response.put(
            "verificationType",
            "REGISTRATION"
        );
        response.put(
            "challengeId",
            challengeId
        );
        response.put(
            "maskedEmail",
            maskEmail(user.getEmail())
        );
        response.put(
            "pendingRegistration",
            true
        );
        response.put(
            "certificateRequired",
            user.getRole() == User.Role.TEACHER &&
                (
                    user.getCertificatePath() == null ||
                    user.getCertificatePath().isBlank()
                )
        );
        response.put(
            "message",
            newApplication
                ? "Your account application has been saved. Enter the 6-digit code sent to " +
                    maskEmail(user.getEmail()) +
                    " to complete registration."
                : "This account is waiting for email verification. A new 6-digit code was sent to " +
                    maskEmail(user.getEmail()) +
                    "."
        );
        response.put(
            "expiresInMinutes",
            CODE_MINUTES
        );

        return response;
    }

    private void clearRegistrationVerification(
        User user
    ) {
        user.setEmailVerificationChallengeId(null);
        user.setEmailVerificationCodeHash(null);
        user.setEmailVerificationExpiresAt(null);
        user.setPendingDeviceId(null);
        user.setPendingDeviceName(null);
    }

    private void trustDevice(
        Long userId,
        String deviceId,
        String deviceName
    ) {
        LocalDateTime now =
            LocalDateTime.now();

        TrustedDevice device =
            trustedDeviceRepository
                .findByUserIdAndDeviceId(
                    userId,
                    deviceId
                )
                .orElseGet(TrustedDevice::new);

        if (device.getId() == null) {
            device.setUserId(userId);
            device.setDeviceId(deviceId);
            device.setTrustedAt(now);
        }

        device.setDeviceName(deviceName);
        device.setLastUsedAt(now);

        trustedDeviceRepository.save(device);
    }

    private AuthDTOs.AuthResponse buildAuthResponse(
        User user
    ) {
        String token = generateToken(user);

        return AuthDTOs.AuthResponse.builder()
            .token(token)
            .role(user.getRole().name())
            .userId(user.getId())
            .fullName(user.getFullName())
            .email(user.getEmail())
            .qualificationVerified(
                user.isQualificationVerified()
            )
            .build();
    }

    private void validateRoleDetails(
        AuthDTOs.RegisterRequest request
    ) {
        if (
            request.getRole() ==
            User.Role.STUDENT
        ) {
            if (
                isBlank(
                    request.getSchoolLevel()
                )
            ) {
                throw new RuntimeException(
                    "School level is required for students."
                );
            }

            return;
        }

        if (isBlank(request.getSubject())) {
            throw new RuntimeException(
                "Teaching subject is required for teachers."
            );
        }

        if (
            isBlank(
                request.getTeachingLevel()
            )
        ) {
            throw new RuntimeException(
                "Teaching level is required for teachers."
            );
        }

        if (
            isBlank(
                request.getQualification()
            )
        ) {
            throw new RuntimeException(
                "Academic qualification is required for teachers."
            );
        }

        AcademicPolicy.validateUniversityTutor(
            request.getTeachingLevel(),
            request.getQualification()
        );
    }

    private void validatePassword(
        String password
    ) {
        if (
            password == null ||
            password.length() < 8 ||
            !password.matches(
                ".*[A-Z].*"
            ) ||
            !password.matches(
                ".*[0-9].*"
            ) ||
            !password.matches(
                ".*[^a-zA-Z0-9].*"
            )
        ) {
            throw new RuntimeException(
                "Password must be at least 8 characters and include an uppercase letter, a number and a symbol."
            );
        }
    }

    private String generateToken(User user) {
        UserDetails userDetails =
            userDetailsService
                .loadUserByUsername(
                    user.getEmail()
                );

        Map<String, Object> claims =
            new HashMap<>();

        claims.put(
            "role",
            user.getRole().name()
        );
        claims.put(
            "userId",
            user.getId()
        );
        claims.put(
            "fullName",
            user.getFullName()
        );

        return jwtUtil.generateToken(
            userDetails,
            claims
        );
    }

    private String generateCode() {
        return String.valueOf(
            CODE_MIN +
            secureRandom.nextInt(CODE_RANGE)
        );
    }

    private String maskEmail(
        String email
    ) {
        if (
            email == null ||
            !email.contains("@")
        ) {
            return "the registered email address";
        }

        int at = email.indexOf('@');
        String local = email.substring(0, at);
        String domain = email.substring(at);

        if (local.length() <= 1) {
            return "*" + domain;
        }

        if (local.length() == 2) {
            return local.charAt(0) +
                "*" +
                domain;
        }

        return local.substring(0, 2) +
            "*".repeat(
                Math.min(
                    5,
                    local.length() - 2
                )
            ) +
            domain;
    }

    private boolean isOtpExemptAccount(
        String email
    ) {
        return OTP_EXEMPT_ACCOUNTS.contains(
            normalizeEmail(email)
        );
    }

    private String normalizeEmail(
        String email
    ) {
        if (
            email == null ||
            email.isBlank()
        ) {
            throw new RuntimeException(
                "Email is required."
            );
        }

        return email.trim()
            .toLowerCase(Locale.ROOT);
    }

    private String normalizeDeviceId(
        String deviceId
    ) {
        if (
            deviceId == null ||
            deviceId.isBlank()
        ) {
            throw new RuntimeException(
                "This computer requires the latest EduLink GH application."
            );
        }

        String value = deviceId.trim();

        if (value.length() > 100) {
            throw new RuntimeException(
                "The computer identity is invalid."
            );
        }

        return value;
    }

    private String normalizeDeviceName(
        String deviceName
    ) {
        if (
            deviceName == null ||
            deviceName.isBlank()
        ) {
            return "Windows computer";
        }

        String value = deviceName.trim();

        return value.length() > 180
            ? value.substring(0, 180)
            : value;
    }

    private boolean isBlank(String value) {
        return value == null ||
            value.isBlank();
    }

    private String trimToNull(String value) {
        return isBlank(value)
            ? null
            : value.trim();
    }

    private record ResetCode(
        String code,
        Instant expiresAt
    ) {
    }

    private record DeviceChallenge(
        Long userId,
        String email,
        String deviceId,
        String deviceName,
        String code,
        Instant expiresAt
    ) {
    }
}
