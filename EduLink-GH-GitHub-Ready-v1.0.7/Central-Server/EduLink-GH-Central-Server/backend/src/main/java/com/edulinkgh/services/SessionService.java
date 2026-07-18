package com.edulinkgh.services;

import com.edulinkgh.models.Session;
import com.edulinkgh.models.User;
import com.edulinkgh.repositories.SessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SessionService {

    private final SessionRepository sessionRepository;
    private final UserService userService;
    private final OtpEmailService emailService;

    public SessionService(
        SessionRepository sessionRepository,
        UserService userService,
        OtpEmailService emailService
    ) {
        this.sessionRepository = sessionRepository;
        this.userService = userService;
        this.emailService = emailService;
    }

    @Transactional
    public Map<String, Object> createSession(
        String teacherEmail,
        Map<String, Object> body
    ) {
        User teacher = userService.findByEmail(teacherEmail);
        requireRole(teacher, User.Role.TEACHER, "Only teachers can create sessions.");

        if (
            teacher.getStatus() != User.AccountStatus.ACTIVE ||
            !teacher.isQualificationVerified()
        ) {
            throw new RuntimeException(
                "Your teacher account must be verified before creating sessions."
            );
        }

        String subject = requiredText(body, "subject");
        String scheduledAtText = requiredText(body, "scheduledAt");
        String description = optionalText(body, "description");
        int durationMinutes = integerValue(body, "durationMinutes", 60);
        double feeGhc = doubleValue(body, "feeGhc", 0.0);

        LocalDateTime scheduledAt;
        try {
            scheduledAt = LocalDateTime.parse(scheduledAtText);
        } catch (DateTimeParseException exception) {
            throw new RuntimeException("Scheduled date and time are invalid.");
        }

        if (!scheduledAt.isAfter(LocalDateTime.now())) {
            throw new RuntimeException("Session time must be in the future.");
        }

        if (durationMinutes < 15 || durationMinutes > 240) {
            throw new RuntimeException("Session duration must be between 15 and 240 minutes.");
        }

        if (feeGhc < 0 || feeGhc > 10000) {
            throw new RuntimeException("Session fee is invalid.");
        }

        boolean teacherConflict = sessionRepository
            .findByTeacher(teacher)
            .stream()
            .filter(existing ->
                existing.getStatus() == Session.SessionStatus.UPCOMING ||
                existing.getStatus() == Session.SessionStatus.LIVE
            )
            .anyMatch(existing ->
                overlaps(
                    scheduledAt,
                    durationMinutes,
                    existing.getScheduledAt(),
                    existing.getDurationMinutes()
                )
            );

        if (teacherConflict) {
            throw new RuntimeException(
                "This time overlaps with another session on your schedule."
            );
        }

        Session session = Session.builder()
            .subject(subject)
            .description(description)
            .scheduledAt(scheduledAt)
            .durationMinutes(durationMinutes)
            .feeGhc(feeGhc)
            .teacher(teacher)
            .status(Session.SessionStatus.UPCOMING)
            .build();

        sessionRepository.save(session);
        return buildSessionMap(session);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getUpcomingSessions() {
        return sessionRepository.findUpcomingAndLive()
            .stream()
            .map(this::buildSessionMap)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTeacherSessions(String teacherEmail) {
        User teacher = userService.findByEmail(teacherEmail);
        requireRole(teacher, User.Role.TEACHER, "Only teachers can view teacher sessions.");

        return sessionRepository.findByTeacher(teacher)
            .stream()
            .map(this::buildSessionMap)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getStudentSessions(String studentEmail) {
        User student = userService.findByEmail(studentEmail);
        requireRole(student, User.Role.STUDENT, "Only students can view enrolled sessions.");

        return sessionRepository.findByEnrolledStudent(student)
            .stream()
            .map(this::buildSessionMap)
            .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSession(Long id) {
        return buildSessionMap(findById(id));
    }

    @Transactional
    public Map<String, String> enrollStudent(
        Long sessionId,
        String studentEmail
    ) {
        Session session = findById(sessionId);
        User student = userService.findByEmail(studentEmail);

        requireRole(student, User.Role.STUDENT, "Only students can enroll in sessions.");

        if (
            session.getStatus() != Session.SessionStatus.UPCOMING &&
            session.getStatus() != Session.SessionStatus.LIVE
        ) {
            throw new RuntimeException("This session is no longer open for enrollment.");
        }

        if (session.getFeeGhc() > 0) {
            throw new RuntimeException(
                "This is a paid session. Complete the Mobile Money payment to enroll."
            );
        }

        if (session.getScheduledAt().isBefore(LocalDateTime.now()) &&
            session.getStatus() != Session.SessionStatus.LIVE) {
            throw new RuntimeException("This session has already started.");
        }

        if (session.getEnrolledStudents().contains(student)) {
            throw new RuntimeException("You are already enrolled in this session.");
        }

        ensureStudentHasNoConflict(student, session);

        session.getEnrolledStudents().add(student);
        sessionRepository.save(session);

        if (student.isEmailAlertsEnabled()) {
            emailService.sendNotification(
                student.getEmail(),
                "EduLink GH session enrollment",
                "You are enrolled in " + session.getSubject() +
                    " with " + session.getTeacher().getFullName() + "."
            );
        }
        if (session.getTeacher().isEmailAlertsEnabled()) {
            emailService.sendNotification(
                session.getTeacher().getEmail(),
                "New EduLink GH learner",
                student.getFullName() + " enrolled in " + session.getSubject() + "."
            );
        }

        return Map.of(
            "message",
            "Enrolled successfully in " + session.getSubject()
        );
    }

    @Transactional
    public Map<String, Object> startSession(
        Long sessionId,
        String teacherEmail
    ) {
        Session session = findById(sessionId);
        User teacher = userService.findByEmail(teacherEmail);

        requireRole(teacher, User.Role.TEACHER, "Only teachers can start sessions.");
        requireSessionOwner(session, teacher);

        if (session.getStatus() != Session.SessionStatus.UPCOMING) {
            throw new RuntimeException("Only upcoming sessions can be started.");
        }

        session.setStatus(Session.SessionStatus.LIVE);

        if (session.getMeetingLink() == null || session.getMeetingLink().isBlank()) {
            session.setMeetingLink(
                "https://meet.edulinkgh.com/session/" + sessionId
            );
        }

        sessionRepository.save(session);
        return buildSessionMap(session);
    }

    @Transactional
    public Map<String, Object> endSession(
        Long sessionId,
        String teacherEmail
    ) {
        Session session = findById(sessionId);
        User teacher = userService.findByEmail(teacherEmail);

        requireRole(teacher, User.Role.TEACHER, "Only teachers can end sessions.");
        requireSessionOwner(session, teacher);

        if (session.getStatus() != Session.SessionStatus.LIVE) {
            throw new RuntimeException("Only live sessions can be ended.");
        }

        session.setStatus(Session.SessionStatus.COMPLETED);
        sessionRepository.save(session);
        return buildSessionMap(session);
    }

    @Transactional
    public Map<String, String> cancelSession(
        Long sessionId,
        String userEmail
    ) {
        Session session = findById(sessionId);
        User user = userService.findByEmail(userEmail);

        boolean admin = user.getRole() == User.Role.ADMIN;
        boolean owner =
            user.getRole() == User.Role.TEACHER &&
            session.getTeacher().getId().equals(user.getId());

        if (!admin && !owner) {
            throw new RuntimeException(
                "You can only cancel sessions that you created."
            );
        }

        if (
            session.getStatus() == Session.SessionStatus.COMPLETED ||
            session.getStatus() == Session.SessionStatus.CANCELLED
        ) {
            throw new RuntimeException("This session cannot be cancelled.");
        }

        session.setStatus(Session.SessionStatus.CANCELLED);
        sessionRepository.save(session);

        for (User student : session.getEnrolledStudents()) {
            if (student.isEmailAlertsEnabled()) {
                emailService.sendNotification(
                    student.getEmail(),
                    "EduLink GH session cancelled",
                    "The " + session.getSubject() + " session has been cancelled."
                );
            }
        }

        return Map.of("message", "Session cancelled.");
    }

    private Map<String, Object> buildSessionMap(Session session) {
        User teacher = session.getTeacher();

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", session.getId());
        map.put("subject", safe(session.getSubject()));
        map.put("description", safe(session.getDescription()));
        map.put(
            "scheduledAt",
            session.getScheduledAt() != null
                ? session.getScheduledAt().toString()
                : ""
        );
        map.put("durationMinutes", session.getDurationMinutes());
        map.put(
            "status",
            session.getStatus() != null
                ? session.getStatus().name()
                : Session.SessionStatus.UPCOMING.name()
        );
        map.put("enrolledCount", session.getEnrolledStudents().size());
        map.put("feeGhc", session.getFeeGhc());
        map.put("meetingLink", safe(session.getMeetingLink()));

        Map<String, Object> teacherMap = new LinkedHashMap<>();
        teacherMap.put("id", teacher.getId());
        teacherMap.put("fullName", safe(teacher.getFullName()));
        teacherMap.put("subject", safe(teacher.getSubject()));
        teacherMap.put("qualification", safe(teacher.getQualification()));
        map.put("teacher", teacherMap);

        map.put(
            "createdAt",
            session.getCreatedAt() != null
                ? session.getCreatedAt().toString()
                : ""
        );

        return map;
    }

    private Session findById(Long id) {
        if (id == null) {
            throw new RuntimeException("Session ID is required.");
        }

        return sessionRepository.findById(id)
            .orElseThrow(() ->
                new RuntimeException("Session not found: " + id)
            );
    }

    private void requireRole(
        User user,
        User.Role requiredRole,
        String message
    ) {
        if (user.getRole() != requiredRole) {
            throw new RuntimeException(message);
        }
    }

    private void requireSessionOwner(Session session, User teacher) {
        if (!session.getTeacher().getId().equals(teacher.getId())) {
            throw new RuntimeException("You can only manage your own sessions.");
        }
    }

    private void ensureStudentHasNoConflict(
        User student,
        Session requestedSession
    ) {
        boolean conflict = sessionRepository
            .findByEnrolledStudent(student)
            .stream()
            .filter(existing ->
                existing.getStatus() == Session.SessionStatus.UPCOMING ||
                existing.getStatus() == Session.SessionStatus.LIVE
            )
            .anyMatch(existing ->
                overlaps(
                    requestedSession.getScheduledAt(),
                    requestedSession.getDurationMinutes(),
                    existing.getScheduledAt(),
                    existing.getDurationMinutes()
                )
            );

        if (conflict) {
            throw new RuntimeException(
                "This session overlaps with another lesson on your schedule."
            );
        }
    }

    private boolean overlaps(
        LocalDateTime firstStart,
        int firstDuration,
        LocalDateTime secondStart,
        int secondDuration
    ) {
        if (firstStart == null || secondStart == null) {
            return false;
        }

        LocalDateTime firstEnd =
            firstStart.plusMinutes(firstDuration);
        LocalDateTime secondEnd =
            secondStart.plusMinutes(secondDuration);

        return firstStart.isBefore(secondEnd) &&
            secondStart.isBefore(firstEnd);
    }

    private String requiredText(Map<String, Object> body, String key) {
        Object value = body.get(key);
        if (value == null || value.toString().isBlank()) {
            throw new RuntimeException(key + " is required.");
        }
        return value.toString().trim();
    }

    private String optionalText(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value == null ? "" : value.toString().trim();
    }

    private int integerValue(
        Map<String, Object> body,
        String key,
        int defaultValue
    ) {
        Object value = body.get(key);
        if (value == null) {
            return defaultValue;
        }

        if (value instanceof Number number) {
            return number.intValue();
        }

        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException exception) {
            throw new RuntimeException(key + " must be a number.");
        }
    }

    private double doubleValue(
        Map<String, Object> body,
        String key,
        double defaultValue
    ) {
        Object value = body.get(key);
        if (value == null) {
            return defaultValue;
        }

        if (value instanceof Number number) {
            return number.doubleValue();
        }

        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException exception) {
            throw new RuntimeException(key + " must be a number.");
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
