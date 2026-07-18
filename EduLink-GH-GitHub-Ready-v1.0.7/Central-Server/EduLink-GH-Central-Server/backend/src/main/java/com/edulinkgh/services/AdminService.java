package com.edulinkgh.services;

import com.edulinkgh.models.Rating;
import com.edulinkgh.models.Session;
import com.edulinkgh.models.User;
import com.edulinkgh.repositories.PaymentRepository;
import com.edulinkgh.repositories.RatingRepository;
import com.edulinkgh.repositories.SessionRepository;
import com.edulinkgh.repositories.UserRepository;
import com.edulinkgh.validation.AcademicPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final PaymentRepository paymentRepository;
    private final RatingRepository ratingRepository;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public AdminService(
        UserRepository userRepository,
        SessionRepository sessionRepository,
        PaymentRepository paymentRepository,
        RatingRepository ratingRepository,
        UserService userService,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.paymentRepository = paymentRepository;
        this.ratingRepository = ratingRepository;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPlatformStats() {
        long totalStudents =
            userRepository.findByRole(User.Role.STUDENT).size();

        long totalTeachers =
            userRepository.findByRole(User.Role.TEACHER).size();

        long totalSessions = sessionRepository.count();
        long totalRatings = ratingRepository.count();

        long liveSessions =
            sessionRepository.findByStatus(
                Session.SessionStatus.LIVE
            ).size();

        Double revenue =
            paymentRepository.getTotalPlatformRevenue();

        long pendingVerifications =
            userRepository.findByRoleAndStatus(
                User.Role.TEACHER,
                User.AccountStatus.PENDING_VERIFICATION
            ).size();

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("totalStudents", totalStudents);
        map.put("totalTeachers", totalTeachers);
        map.put("totalSessions", totalSessions);
        map.put("totalRatings", totalRatings);
        map.put("liveSessions", liveSessions);
        map.put(
            "totalRevenue",
            revenue == null ? 0.0 : revenue
        );
        map.put(
            "pendingVerifications",
            pendingVerifications
        );
        return map;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllTeachers() {
        return userRepository.findByRole(User.Role.TEACHER)
            .stream()
            .map(userService::buildUserMap)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllStudents() {
        return userRepository.findByRole(User.Role.STUDENT)
            .stream()
            .map(userService::buildUserMap)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllSessions() {
        return sessionRepository.findAll()
            .stream()
            .map(session -> {
                Map<String, Object> item =
                    new LinkedHashMap<>();

                item.put("id", session.getId());
                item.put("subject", session.getSubject());
                item.put(
                    "status",
                    session.getStatus().name()
                );
                item.put(
                    "scheduledAt",
                    session.getScheduledAt().toString()
                );
                item.put(
                    "enrolledCount",
                    session.getEnrolledStudents().size()
                );
                item.put(
                    "teacher",
                    session.getTeacher().getFullName()
                );
                item.put("feeGhc", session.getFeeGhc());
                return item;
            })
            .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllRatings() {
        List<Map<String, Object>> result =
            new ArrayList<>();

        for (
            Rating rating :
            ratingRepository.findAllByOrderByCreatedAtDesc()
        ) {
            Map<String, Object> item =
                new LinkedHashMap<>();

            item.put("id", rating.getId());
            item.put(
                "studentName",
                rating.getStudent().getFullName()
            );
            item.put(
                "studentEmail",
                rating.getStudent().getEmail()
            );
            item.put(
                "teacherName",
                rating.getTeacher().getFullName()
            );
            item.put(
                "teacherEmail",
                rating.getTeacher().getEmail()
            );
            item.put("stars", rating.getStars());
            item.put(
                "comment",
                rating.getComment() == null
                    ? ""
                    : rating.getComment()
            );
            item.put(
                "createdAt",
                rating.getCreatedAt() == null
                    ? ""
                    : rating.getCreatedAt().toString()
            );
            result.add(item);
        }

        return result;
    }

    @Transactional
    public Map<String, Object> createUser(
        Map<String, Object> body
    ) {
        String fullName = required(body, "fullName");
        String email = required(body, "email")
            .toLowerCase(Locale.ROOT);
        String phone = required(body, "phone");
        String password = required(body, "password");
        String roleText = required(body, "role")
            .toUpperCase(Locale.ROOT);

        User.Role role;
        try {
            role = User.Role.valueOf(roleText);
        } catch (IllegalArgumentException exception) {
            throw new RuntimeException(
                "Choose Student or Teacher."
            );
        }

        if (
            role != User.Role.STUDENT &&
            role != User.Role.TEACHER
        ) {
            throw new RuntimeException(
                "Administrators can only create student or teacher accounts."
            );
        }

        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException(
                "An account already uses this email."
            );
        }

        if (!phone.matches("\\d{10}")) {
            throw new RuntimeException(
                "Phone number must contain exactly 10 digits."
            );
        }

        validatePassword(password);

        String schoolName = optional(body, "schoolName");
        String schoolLevel = optional(body, "schoolLevel");
        String subject = optional(body, "subject");
        String teachingLevel =
            optional(body, "teachingLevel");
        String qualification =
            optional(body, "qualification");

        boolean approveTeacher =
            booleanValue(body.get("qualificationVerified"));

        if (
            role == User.Role.STUDENT &&
            schoolLevel.isBlank()
        ) {
            throw new RuntimeException(
                "School level is required for a student."
            );
        }

        if (role == User.Role.TEACHER) {
            if (subject.isBlank()) {
                throw new RuntimeException(
                    "Teaching subject is required."
                );
            }

            if (teachingLevel.isBlank()) {
                throw new RuntimeException(
                    "Teaching level is required."
                );
            }

            if (qualification.isBlank()) {
                throw new RuntimeException(
                    "Teacher qualification is required."
                );
            }

            AcademicPolicy.validateUniversityTutor(
                teachingLevel,
                qualification
            );
        }

        User.AccountStatus status =
            role == User.Role.TEACHER &&
            !approveTeacher
                ? User.AccountStatus.PENDING_VERIFICATION
                : User.AccountStatus.ACTIVE;

        User user = User.builder()
            .fullName(fullName)
            .email(email)
            .phone(phone)
            .password(passwordEncoder.encode(password))
            .role(role)
            .schoolName(emptyToNull(schoolName))
            .schoolLevel(emptyToNull(schoolLevel))
            .subject(emptyToNull(subject))
            .teachingLevel(emptyToNull(teachingLevel))
            .qualification(emptyToNull(qualification))
            .status(status)
            .qualificationVerified(
                role == User.Role.TEACHER &&
                approveTeacher
            )
            .build();

        User saved = userRepository.save(user);

        Map<String, Object> response =
            new LinkedHashMap<>(
                userService.buildUserMap(saved)
            );

        response.put(
            "message",
            saved.getFullName() +
            " was added successfully."
        );

        return response;
    }

    @Transactional
    public Map<String, String> verifyTeacher(
        Long teacherId
    ) {
        User teacher = requireUser(teacherId);

        if (teacher.getRole() != User.Role.TEACHER) {
            throw new RuntimeException(
                "The selected account is not a teacher."
            );
        }

        AcademicPolicy.validateUniversityTutor(
            teacher.getTeachingLevel(),
            teacher.getQualification()
        );

        teacher.setQualificationVerified(true);
        teacher.setStatus(User.AccountStatus.ACTIVE);
        userRepository.save(teacher);

        return Map.of(
            "message",
            teacher.getFullName() +
            " qualification verified."
        );
    }

    @Transactional
    public Map<String, String> suspendUser(Long userId) {
        User user = requireUser(userId);

        if (user.getRole() == User.Role.ADMIN) {
            throw new RuntimeException(
                "Administrator accounts cannot be suspended here."
            );
        }

        user.setStatus(User.AccountStatus.SUSPENDED);
        userRepository.save(user);

        return Map.of(
            "message",
            user.getFullName() +
            " has been suspended."
        );
    }

    @Transactional
    public Map<String, String> reactivateUser(Long userId) {
        User user = requireUser(userId);

        if (user.getRole() == User.Role.ADMIN) {
            throw new RuntimeException(
                "Administrator accounts cannot be changed here."
            );
        }

        if (
            user.getRole() == User.Role.TEACHER &&
            !user.isQualificationVerified()
        ) {
            user.setStatus(
                User.AccountStatus.PENDING_VERIFICATION
            );
        } else {
            user.setStatus(User.AccountStatus.ACTIVE);
        }

        userRepository.save(user);

        return Map.of(
            "message",
            user.getFullName() +
            " account reactivated."
        );
    }

    @Transactional
    public Map<String, String> deleteUser(Long userId) {
        User user = requireUser(userId);

        if (user.getRole() == User.Role.ADMIN) {
            throw new RuntimeException(
                "Administrator accounts cannot be deleted."
            );
        }

        if (user.getRole() == User.Role.STUDENT) {
            List<Session> enrolledSessions =
                sessionRepository.findByEnrolledStudent(user);

            for (Session session : enrolledSessions) {
                session.getEnrolledStudents().removeIf(
                    student ->
                        student.getId().equals(user.getId())
                );
            }

            sessionRepository.saveAll(enrolledSessions);
            ratingRepository.deleteByStudent(user);
        }

        if (user.getRole() == User.Role.TEACHER) {
            ratingRepository.deleteByTeacher(user);

            List<Session> teacherSessions =
                sessionRepository.findByTeacher(user);

            for (Session session : teacherSessions) {
                paymentRepository.deleteBySession(session);
            }

            sessionRepository.deleteAll(teacherSessions);
        }

        paymentRepository.deleteByUser(user);
        userRepository.delete(user);

        return Map.of(
            "message",
            user.getFullName() +
            " account was deleted."
        );
    }

    @Transactional
    public Map<String, String> deleteRating(Long ratingId) {
        Rating rating = ratingRepository.findById(ratingId)
            .orElseThrow(() ->
                new RuntimeException("Review not found.")
            );

        ratingRepository.delete(rating);

        return Map.of(
            "message",
            "The review was removed."
        );
    }

    @Transactional
    public Map<String, String> cancelSession(
        Long sessionId
    ) {
        Session session = sessionRepository.findById(sessionId)
            .orElseThrow(() ->
                new RuntimeException("Session not found.")
            );

        session.setStatus(
            Session.SessionStatus.CANCELLED
        );
        sessionRepository.save(session);

        return Map.of(
            "message",
            "Session cancelled."
        );
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() ->
                new RuntimeException("User not found.")
            );
    }

    private String required(
        Map<String, Object> body,
        String key
    ) {
        String value = optional(body, key);

        if (value.isBlank()) {
            throw new RuntimeException(
                labelFor(key) + " is required."
            );
        }

        return value;
    }

    private String optional(
        Map<String, Object> body,
        String key
    ) {
        Object value = body.get(key);
        return value == null
            ? ""
            : String.valueOf(value).trim();
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank()
            ? null
            : value.trim();
    }

    private boolean booleanValue(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }

        return value != null &&
            Boolean.parseBoolean(
                String.valueOf(value)
            );
    }

    private String labelFor(String key) {
        return switch (key) {
            case "fullName" -> "Full name";
            case "email" -> "Email";
            case "phone" -> "Phone number";
            case "password" -> "Password";
            case "role" -> "Account type";
            default -> "Field";
        };
    }

    private void validatePassword(String password) {
        if (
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
}
