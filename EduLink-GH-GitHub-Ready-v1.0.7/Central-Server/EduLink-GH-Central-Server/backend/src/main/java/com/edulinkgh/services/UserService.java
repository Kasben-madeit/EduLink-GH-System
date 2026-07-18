package com.edulinkgh.services;

import com.edulinkgh.models.Session;
import com.edulinkgh.models.User;
import com.edulinkgh.repositories.PaymentRepository;
import com.edulinkgh.repositories.RatingRepository;
import com.edulinkgh.repositories.SessionRepository;
import com.edulinkgh.repositories.UserRepository;
import com.edulinkgh.repositories.TrustedDeviceRepository;
import com.edulinkgh.validation.AcademicPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserService {

    private static final long MAX_UPLOAD_BYTES = 5L * 1024L * 1024L;
    private static final Set<String> CERTIFICATE_EXTENSIONS =
        Set.of("pdf", "jpg", "jpeg", "png");
    private static final Set<String> PHOTO_EXTENSIONS =
        Set.of("jpg", "jpeg", "png");

    private final UserRepository userRepository;
    private final RatingRepository ratingRepository;
    private final SessionRepository sessionRepository;
    private final PaymentRepository paymentRepository;
    private final PasswordEncoder passwordEncoder;
    private final TrustedDeviceRepository trustedDeviceRepository;
    private final OtpEmailService otpEmailService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, SecurityChallenge> securityChallenges =
        new ConcurrentHashMap<>();

    @Value("${app.upload.root:uploads}")
    private String uploadRoot;

    public UserService(
        UserRepository userRepository,
        RatingRepository ratingRepository,
        SessionRepository sessionRepository,
        PaymentRepository paymentRepository,
        PasswordEncoder passwordEncoder,
        TrustedDeviceRepository trustedDeviceRepository,
        OtpEmailService otpEmailService
    ) {
        this.userRepository = userRepository;
        this.ratingRepository = ratingRepository;
        this.sessionRepository = sessionRepository;
        this.paymentRepository = paymentRepository;
        this.passwordEncoder = passwordEncoder;
        this.trustedDeviceRepository = trustedDeviceRepository;
        this.otpEmailService = otpEmailService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getProfile(String email) {
        return buildUserMap(findByEmail(email));
    }

    @Transactional
    public Map<String, Object> updateProfile(
        String email,
        Map<String, String> updates
    ) {
        User user = findByEmail(email);

        updateIfPresent(updates, "fullName", value -> user.setFullName(value));
        updateIfPresent(updates, "phone", value -> {
            if (!value.matches("\\d{10}")) {
                throw new RuntimeException("Phone number must contain exactly 10 digits.");
            }
            user.setPhone(value);
        });
        updateIfPresent(updates, "bio", user::setBio);

        if (user.getRole() == User.Role.STUDENT) {
            updateIfPresent(updates, "schoolName", user::setSchoolName);
            updateIfPresent(updates, "schoolLevel", user::setSchoolLevel);
        }

        if (user.getRole() == User.Role.TEACHER) {
            updateIfPresent(updates, "subject", user::setSubject);
            updateIfPresent(updates, "teachingLevel", user::setTeachingLevel);
            updateIfPresent(updates, "qualification", value -> {
                user.setQualification(value);
                user.setQualificationVerified(false);
                user.setStatus(User.AccountStatus.PENDING_VERIFICATION);
            });

            AcademicPolicy.validateUniversityTutor(
                user.getTeachingLevel(),
                user.getQualification()
            );
        }

        userRepository.save(user);
        return buildUserMap(user);
    }

    @Transactional
    public Map<String, String> changePassword(
        String email,
        String currentPassword,
        String newPassword
    ) {
        User user = findByEmail(email);

        if (
            currentPassword == null ||
            !passwordEncoder.matches(currentPassword, user.getPassword())
        ) {
            throw new RuntimeException("Current password is incorrect.");
        }

        validateStrongPassword(newPassword);

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        trustedDeviceRepository.deleteByUserId(user.getId());

        if (user.isEmailAlertsEnabled()) {
            otpEmailService.sendNotification(
                user.getEmail(),
                "EduLink GH password changed",
                "Your EduLink GH password was changed successfully. If this was not you, contact support immediately."
            );
        }

        return Map.of("message", "Password changed successfully.");
    }

    @Transactional
    public Map<String, String> uploadPendingRegistrationCertificate(
        String challengeId,
        MultipartFile file
    ) throws IOException {
        if (
            challengeId == null ||
            challengeId.isBlank()
        ) {
            throw new RuntimeException(
                "The registration verification request is missing."
            );
        }

        User user = userRepository
            .findByEmailVerificationChallengeId(
                challengeId.trim()
            )
            .orElseThrow(() ->
                new RuntimeException(
                    "Sign in again to continue the saved registration."
                )
            );

        if (
            user.getStatus() !=
            User.AccountStatus.EMAIL_UNVERIFIED ||
            user.getRole() != User.Role.TEACHER
        ) {
            throw new RuntimeException(
                "This registration cannot accept a certificate."
            );
        }

        String extension = validateUpload(
            file,
            CERTIFICATE_EXTENSIONS
        );

        String filename =
            "pending_" +
            user.getId() +
            "_" +
            UUID.randomUUID() +
            "." +
            extension;

        Path directory =
            safeUploadDirectory(
                "certificates"
            );

        Path destination =
            directory.resolve(filename)
                .toAbsolutePath()
                .normalize();

        Files.copy(
            file.getInputStream(),
            destination,
            StandardCopyOption.REPLACE_EXISTING
        );

        String previousPath =
            user.getCertificatePath();

        user.setCertificatePath(
            destination.toString()
        );
        user.setQualificationVerified(false);
        userRepository.save(user);

        if (
            previousPath != null &&
            !previousPath.isBlank()
        ) {
            Path previous = Paths.get(
                    previousPath
                )
                .toAbsolutePath()
                .normalize();

            if (
                previous.startsWith(
                    directory.toAbsolutePath()
                        .normalize()
                ) &&
                !previous.equals(destination)
            ) {
                Files.deleteIfExists(previous);
            }
        }

        return Map.of(
            "message",
            "Certificate saved with the pending account application.",
            "path",
            filename
        );
    }

    @Transactional
    public Map<String, String> uploadCertificate(
        String email,
        MultipartFile file
    ) throws IOException {
        User user = findByEmail(email);

        if (user.getRole() != User.Role.TEACHER) {
            throw new RuntimeException("Only teachers can upload certificates.");
        }

        String extension = validateUpload(file, CERTIFICATE_EXTENSIONS);
        String filename = UUID.randomUUID() + "." + extension;
        Path directory = safeUploadDirectory("certificates");

        Files.copy(
            file.getInputStream(),
            directory.resolve(filename),
            StandardCopyOption.REPLACE_EXISTING
        );

        user.setCertificatePath(
            directory.resolve(filename).toString()
        );
        user.setQualificationVerified(false);
        user.setStatus(User.AccountStatus.PENDING_VERIFICATION);
        userRepository.save(user);

        return Map.of(
            "message", "Certificate uploaded.",
            "path", filename
        );
    }

    @Transactional
    public Map<String, String> uploadProfilePhoto(
        String email,
        MultipartFile file
    ) throws IOException {
        User user = findByEmail(email);
        String extension = validateUpload(file, PHOTO_EXTENSIONS);
        String filename = "photo_" + user.getId() + "." + extension;
        Path directory = safeUploadDirectory("photos");

        Files.copy(
            file.getInputStream(),
            directory.resolve(filename),
            StandardCopyOption.REPLACE_EXISTING
        );

        user.setProfilePhotoPath(
            directory.resolve(filename).toString()
        );
        userRepository.save(user);

        return Map.of(
            "message", "Profile photo updated.",
            "path", filename
        );
    }

    @Transactional
    public Map<String, String> deleteProfilePhoto(
        String email
    ) throws IOException {
        User user = findByEmail(email);
        String storedPath = user.getProfilePhotoPath();

        if (storedPath != null && !storedPath.isBlank()) {
            Path photoDirectory = safeUploadDirectory("photos")
                .toAbsolutePath()
                .normalize();
            Path photoPath = Paths.get(storedPath)
                .toAbsolutePath()
                .normalize();

            if (photoPath.startsWith(photoDirectory)) {
                Files.deleteIfExists(photoPath);
            }
        }

        user.setProfilePhotoPath(null);
        userRepository.save(user);

        return Map.of(
            "message",
            "Profile picture removed."
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPreferences(String email) {
        User user = findByEmail(email);
        return Map.of(
            "pushNotifications", user.isPushNotificationsEnabled(),
            "emailAlerts", user.isEmailAlertsEnabled(),
            "sessionReminders", user.isSessionRemindersEnabled()
        );
    }

    @Transactional
    public Map<String, Object> updatePreferences(
        String email,
        Map<String, String> updates
    ) {
        User user = findByEmail(email);
        if (updates.containsKey("pushNotifications")) {
            user.setPushNotificationsEnabled(Boolean.parseBoolean(updates.get("pushNotifications")));
        }
        if (updates.containsKey("emailAlerts")) {
            user.setEmailAlertsEnabled(Boolean.parseBoolean(updates.get("emailAlerts")));
        }
        if (updates.containsKey("sessionReminders")) {
            user.setSessionRemindersEnabled(Boolean.parseBoolean(updates.get("sessionReminders")));
        }
        userRepository.save(user);
        return getPreferences(email);
    }

    public Map<String, Object> requestTwoFactorChange(
        String email,
        boolean enabled
    ) {
        User user = findByEmail(email);
        String challengeId = UUID.randomUUID().toString();
        String code = generateSecurityCode();
        securityChallenges.put(
            challengeId,
            new SecurityChallenge(
                user.getEmail(),
                code,
                Instant.now().plus(10, ChronoUnit.MINUTES),
                SecurityPurpose.TWO_FACTOR,
                enabled
            )
        );
        try {
            otpEmailService.sendTwoFactorChange(user.getEmail(), code, enabled);
        } catch (RuntimeException exception) {
            securityChallenges.remove(challengeId);
            throw exception;
        }
        return Map.of(
            "challengeId", challengeId,
            "maskedEmail", maskEmail(user.getEmail()),
            "message", "A security code was sent to " + maskEmail(user.getEmail()) + "."
        );
    }

    @Transactional
    public Map<String, Object> confirmTwoFactorChange(
        String email,
        String challengeId,
        String otp
    ) {
        User user = findByEmail(email);
        SecurityChallenge challenge = requireChallenge(
            challengeId,
            user.getEmail(),
            SecurityPurpose.TWO_FACTOR,
            otp
        );
        user.setTwoFactorEnabled(challenge.targetEnabled());
        userRepository.save(user);
        securityChallenges.remove(challengeId);

        if (user.isEmailAlertsEnabled()) {
            otpEmailService.sendNotification(
                user.getEmail(),
                "EduLink GH security settings updated",
                user.isTwoFactorEnabled()
                    ? "Two-factor authentication has been enabled for your account."
                    : "Two-factor authentication has been disabled for your account."
            );
        }

        return Map.of(
            "message", "Security settings updated.",
            "twoFactorEnabled", user.isTwoFactorEnabled()
        );
    }

    public Map<String, Object> requestPasswordChangeCode(String email) {
        User user = findByEmail(email);
        String challengeId = UUID.randomUUID().toString();
        String code = generateSecurityCode();
        securityChallenges.put(
            challengeId,
            new SecurityChallenge(
                user.getEmail(),
                code,
                Instant.now().plus(10, ChronoUnit.MINUTES),
                SecurityPurpose.PASSWORD_CHANGE,
                false
            )
        );
        try {
            otpEmailService.sendPasswordReset(user.getEmail(), code);
        } catch (RuntimeException exception) {
            securityChallenges.remove(challengeId);
            throw exception;
        }
        return Map.of(
            "challengeId", challengeId,
            "maskedEmail", maskEmail(user.getEmail()),
            "message", "A password-change code was sent to " + maskEmail(user.getEmail()) + "."
        );
    }

    @Transactional
    public Map<String, String> confirmPasswordChangeCode(
        String email,
        String challengeId,
        String otp,
        String newPassword
    ) {
        User user = findByEmail(email);
        requireChallenge(
            challengeId,
            user.getEmail(),
            SecurityPurpose.PASSWORD_CHANGE,
            otp
        );
        validateStrongPassword(newPassword);
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        trustedDeviceRepository.deleteByUserId(user.getId());
        securityChallenges.remove(challengeId);

        if (user.isEmailAlertsEnabled()) {
            otpEmailService.sendNotification(
                user.getEmail(),
                "EduLink GH password changed",
                "Your EduLink GH password was changed using an email security code."
            );
        }
        return Map.of("message", "Password changed successfully.");
    }

    @Transactional(readOnly = true)
    public ProfilePhoto getProfilePhoto(String email) throws IOException {
        User user = findByEmail(email);
        if (user.getProfilePhotoPath() == null || user.getProfilePhotoPath().isBlank()) {
            throw new RuntimeException("No profile picture has been uploaded.");
        }
        Path path = Paths.get(user.getProfilePhotoPath()).toAbsolutePath().normalize();
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new RuntimeException("Profile picture could not be found.");
        }
        String type = Files.probeContentType(path);
        if (type == null || type.isBlank()) {
            type = "image/jpeg";
        }
        return new ProfilePhoto(Files.readAllBytes(path), type);
    }

    private SecurityChallenge requireChallenge(
        String challengeId,
        String email,
        SecurityPurpose purpose,
        String otp
    ) {
        SecurityChallenge challenge = securityChallenges.get(challengeId);
        if (challenge == null || challenge.purpose() != purpose ||
            !challenge.email().equalsIgnoreCase(email)) {
            throw new RuntimeException("Request a new security code.");
        }
        if (challenge.expiresAt().isBefore(Instant.now())) {
            securityChallenges.remove(challengeId);
            throw new RuntimeException("The security code has expired. Request a new one.");
        }
        if (otp == null || !challenge.code().equals(otp.trim())) {
            throw new RuntimeException("The security code is incorrect.");
        }
        return challenge;
    }

    private String generateSecurityCode() {
        return String.valueOf(100000 + secureRandom.nextInt(900000));
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "registered email";
        }
        int at = email.indexOf('@');
        String local = email.substring(0, at);
        String domain = email.substring(at);
        if (local.length() <= 2) {
            return local.substring(0, 1) + "*" + domain;
        }
        return local.substring(0, 2) + "*".repeat(Math.min(6, local.length() - 2)) + domain;
    }

    public record ProfilePhoto(byte[] bytes, String contentType) {
    }

    private enum SecurityPurpose {
        TWO_FACTOR,
        PASSWORD_CHANGE
    }

    private record SecurityChallenge(
        String email,
        String code,
        Instant expiresAt,
        SecurityPurpose purpose,
        boolean targetEnabled
    ) {
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllTeachers(
        String search,
        String subject,
        String level,
        Double minRating
    ) {
        List<User> teachers;

        if (search != null && !search.isBlank()) {
            teachers = userRepository.searchTeachers(search.trim());
        } else {
            teachers = userRepository.findByRoleAndStatus(
                User.Role.TEACHER,
                User.AccountStatus.ACTIVE
            );
        }

        return teachers.stream()
            .filter(teacher ->
                subject == null ||
                subject.equalsIgnoreCase("All") ||
                (
                    teacher.getSubject() != null &&
                    teacher.getSubject()
                        .toLowerCase(Locale.ROOT)
                        .contains(subject.toLowerCase(Locale.ROOT))
                )
            )
            .filter(teacher ->
                level == null ||
                level.equalsIgnoreCase("All") ||
                (
                    teacher.getTeachingLevel() != null &&
                    (
                        teacher.getTeachingLevel()
                            .toLowerCase(Locale.ROOT)
                            .contains(
                                level.toLowerCase(Locale.ROOT)
                            ) ||
                        teacher.getTeachingLevel()
                            .toLowerCase(Locale.ROOT)
                            .contains("all")
                    )
                )
            )
            .filter(teacher -> {
                if (minRating == null) {
                    return true;
                }

                Double average =
                    ratingRepository.findAverageRatingByTeacher(teacher);

                return average != null && average >= minRating;
            })
            .map(this::buildUserMap)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> recommendTeachers(
        String subject,
        String level,
        Double minRating,
        String goal,
        Double maxFee,
        String preferredTime
    ) {
        String normalizedLevel = level;
        if (
            normalizedLevel == null ||
            normalizedLevel.isBlank() ||
            "All Levels".equalsIgnoreCase(normalizedLevel)
        ) {
            normalizedLevel = "All";
        } else if (
            "BECE Preparation".equalsIgnoreCase(normalizedLevel)
        ) {
            normalizedLevel = "JHS";
        } else if (
            "WASSCE Preparation".equalsIgnoreCase(normalizedLevel)
        ) {
            normalizedLevel = "SHS";
        }

        List<Map<String, Object>> teachers =
            getAllTeachers(null, subject, normalizedLevel, minRating);

        List<Map<String, Object>> ranked = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (Map<String, Object> teacher : teachers) {
            Object idValue = teacher.get("id");
            if (!(idValue instanceof Number)) {
                continue;
            }

            User teacherEntity = userRepository
                .findById(((Number) idValue).longValue())
                .orElse(null);

            if (teacherEntity == null) {
                continue;
            }

            List<Session> availableSessions = sessionRepository
                .findByTeacher(teacherEntity)
                .stream()
                .filter(session ->
                    session.getStatus() == Session.SessionStatus.LIVE ||
                    (
                        session.getStatus() == Session.SessionStatus.UPCOMING &&
                        session.getScheduledAt() != null &&
                        !session.getScheduledAt().isBefore(now)
                    )
                )
                .toList();

            if (availableSessions.isEmpty()) {
                continue;
            }

            double fromFee = availableSessions
                .stream()
                .mapToDouble(Session::getFeeGhc)
                .min()
                .orElse(0.0);

            boolean budgetMatch =
                maxFee == null ||
                maxFee <= 0 ||
                availableSessions.stream().anyMatch(
                    session -> session.getFeeGhc() <= maxFee
                );

            if (!budgetMatch) {
                continue;
            }

            boolean timeMatch =
                preferredTime == null ||
                preferredTime.isBlank() ||
                preferredTime.startsWith("Any") ||
                availableSessions.stream().anyMatch(
                    session -> matchesPreferredTime(
                        session,
                        preferredTime
                    )
                );

            Map<String, Object> item =
                new LinkedHashMap<>(teacher);

            boolean verified = Boolean.TRUE.equals(
                item.get("qualificationVerified")
            );
            double rating = numberValue(
                item.get("averageRating")
            );
            long reviews = longValue(item.get("reviewCount"));
            long sessions = longValue(item.get("sessionCount"));

            int score = 36;
            score += 22; // subject match
            score += 12; // school-level match
            score += verified ? 10 : 0;
            score += (int) Math.round(
                Math.min(10.0, rating * 2.0)
            );
            score += (int) Math.min(3L, reviews / 5L);
            score += (int) Math.min(3L, sessions / 5L);
            score += timeMatch ? 4 : 0;
            score += maxFee != null && maxFee > 0 ? 2 : 0;
            score = Math.min(99, score);

            List<String> reasons = new ArrayList<>();
            if (verified) {
                reasons.add("verified qualification");
            }
            if (rating >= 4.0) {
                reasons.add("strong student rating");
            }
            if (sessions >= 5) {
                reasons.add("teaching experience");
            }
            if (timeMatch && preferredTime != null &&
                !preferredTime.startsWith("Any")) {
                reasons.add(preferredTime.toLowerCase(Locale.ROOT));
            }
            if (maxFee != null && maxFee > 0) {
                reasons.add("within budget");
            }
            if (goal != null && !goal.isBlank()) {
                reasons.add(goal.trim().toLowerCase(Locale.ROOT));
            }
            if (reasons.isEmpty()) {
                reasons.add("subject and level match");
            }

            item.put("matchScore", score);
            item.put("matchReason", String.join(" · ", reasons));
            item.put("fromFee", fromFee);
            item.put("availableSessionCount", availableSessions.size());
            item.put("preferredTimeMatch", timeMatch);
            ranked.add(item);
        }

        ranked.sort(
            Comparator.comparingInt(
                (Map<String, Object> item) ->
                    ((Number) item.get("matchScore")).intValue()
            ).reversed()
        );

        return ranked.stream().limit(5).toList();
    }

    private boolean matchesPreferredTime(
        Session session,
        String preferredTime
    ) {
        if (session.getStatus() == Session.SessionStatus.LIVE) {
            return true;
        }

        if (session.getScheduledAt() == null) {
            return false;
        }

        int hour = session.getScheduledAt().getHour();
        if (preferredTime.startsWith("Morning")) {
            return hour < 12;
        }
        if (preferredTime.startsWith("Afternoon")) {
            return hour >= 12 && hour < 17;
        }
        if (preferredTime.startsWith("Evening")) {
            return hour >= 17;
        }
        return true;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getTeacher(Long id) {
        User teacher = userRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Teacher not found."));

        if (
            teacher.getRole() != User.Role.TEACHER ||
            teacher.getStatus() != User.AccountStatus.ACTIVE
        ) {
            throw new RuntimeException("Teacher not found.");
        }

        return buildUserMap(teacher);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> buildUserMap(User user) {
        boolean teacher = user.getRole() == User.Role.TEACHER;

        Double averageRating = teacher
            ? ratingRepository.findAverageRatingByTeacher(user)
            : null;

        Long reviewCount = teacher
            ? ratingRepository.countByTeacher(user)
            : 0L;

        long sessionCount = teacher
            ? sessionRepository.findByTeacher(user).size()
            : 0L;

        Double totalEarnings = 0.0;

        if (teacher) {
            Double availableBalance =
                paymentRepository.getAvailableBalanceByTeacher(user);

            totalEarnings =
                availableBalance == null
                    ? 0.0
                    : availableBalance;
        }

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("fullName", safe(user.getFullName()));
        map.put("email", safe(user.getEmail()));
        map.put("phone", safe(user.getPhone()));
        map.put("role", user.getRole() == null ? "" : user.getRole().name());
        map.put(
            "status",
            user.getStatus() == null
                ? User.AccountStatus.ACTIVE.name()
                : user.getStatus().name()
        );
        map.put("schoolName", safe(user.getSchoolName()));
        map.put("schoolLevel", safe(user.getSchoolLevel()));
        map.put("subject", safe(user.getSubject()));
        map.put("teachingLevel", safe(user.getTeachingLevel()));
        map.put("qualification", safe(user.getQualification()));
        map.put("bio", safe(user.getBio()));
        map.put("qualificationVerified", user.isQualificationVerified());
        map.put("twoFactorEnabled", user.isTwoFactorEnabled());
        map.put("pushNotifications", user.isPushNotificationsEnabled());
        map.put("emailAlerts", user.isEmailAlertsEnabled());
        map.put("sessionReminders", user.isSessionRemindersEnabled());
        map.put(
            "hasProfilePhoto",
            user.getProfilePhotoPath() != null &&
                !user.getProfilePhotoPath().isBlank() &&
                Files.exists(Paths.get(user.getProfilePhotoPath()))
        );
        map.put(
            "averageRating",
            averageRating == null
                ? 0.0
                : Math.round(averageRating * 10.0) / 10.0
        );
        map.put("reviewCount", reviewCount == null ? 0L : reviewCount);
        map.put("sessionCount", sessionCount);
        map.put("totalEarnings", totalEarnings == null ? 0.0 : totalEarnings);
        map.put(
            "createdAt",
            user.getCreatedAt() == null
                ? ""
                : user.getCreatedAt().toString()
        );
        return map;
    }

    public User findByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new RuntimeException("User email is required.");
        }

        return userRepository.findByEmail(
            email.trim().toLowerCase(Locale.ROOT)
        ).orElseThrow(() -> new RuntimeException("User not found."));
    }

    private String validateUpload(
        MultipartFile file,
        Set<String> allowedExtensions
    ) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Choose a file to upload.");
        }

        if (file.getSize() > MAX_UPLOAD_BYTES) {
            throw new RuntimeException("File size cannot exceed 5MB.");
        }

        String extension = getExtension(file.getOriginalFilename());

        if (!allowedExtensions.contains(extension)) {
            throw new RuntimeException("Unsupported file type.");
        }

        return extension;
    }

    private Path safeUploadDirectory(String child) throws IOException {
        Path root = Paths.get(uploadRoot).toAbsolutePath().normalize();
        Path directory = root.resolve(child).normalize();

        if (!directory.startsWith(root)) {
            throw new IOException("Invalid upload directory.");
        }

        Files.createDirectories(directory);
        return directory;
    }

    private void updateIfPresent(
        Map<String, String> updates,
        String key,
        java.util.function.Consumer<String> setter
    ) {
        if (!updates.containsKey(key)) {
            return;
        }

        String value = updates.get(key);
        if (value == null || value.isBlank()) {
            return;
        }

        setter.accept(value.trim());
    }

    private void validateStrongPassword(String password) {
        if (
            password == null ||
            password.length() < 8 ||
            !password.matches(".*[A-Z].*") ||
            !password.matches(".*[0-9].*") ||
            !password.matches(".*[^a-zA-Z0-9].*")
        ) {
            throw new RuntimeException(
                "Password must be at least 8 characters and include an uppercase letter, a number and a symbol."
            );
        }
    }

    private double numberValue(Object value) {
        return value instanceof Number
            ? ((Number) value).doubleValue()
            : 0.0;
    }

    private long longValue(Object value) {
        return value instanceof Number
            ? ((Number) value).longValue()
            : 0L;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }

        return filename
            .substring(filename.lastIndexOf('.') + 1)
            .toLowerCase(Locale.ROOT);
    }
}
