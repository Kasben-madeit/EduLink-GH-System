package com.edulinkgh.services;

import com.edulinkgh.models.Payment;
import com.edulinkgh.models.Session;
import com.edulinkgh.models.User;
import com.edulinkgh.repositories.PaymentRepository;
import com.edulinkgh.repositories.SessionRepository;
import com.edulinkgh.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    public PaymentService(
        PaymentRepository paymentRepository,
        SessionRepository sessionRepository,
        UserRepository userRepository,
        UserService userService
    ) {
        this.paymentRepository = paymentRepository;
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    @Transactional
    public Map<String, Object> payForSession(
        String studentEmail,
        Long sessionId,
        String provider,
        String momoNumber
    ) {
        User student = userService.findByEmail(studentEmail);
        requireRole(student, User.Role.STUDENT, "Only students can pay for sessions.");

        Session session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> new RuntimeException("Session not found."));

        if (
            session.getStatus() != Session.SessionStatus.UPCOMING &&
            session.getStatus() != Session.SessionStatus.LIVE
        ) {
            throw new RuntimeException("This session is not available for payment.");
        }

        if (session.getFeeGhc() <= 0) {
            throw new RuntimeException(
                "This session is free. Use the normal enrollment option."
            );
        }

        if (session.getEnrolledStudents().contains(student)) {
            throw new RuntimeException("You are already enrolled in this session.");
        }

        if (paymentRepository.existsByUserAndSessionAndTypeAndStatus(
            student,
            session,
            Payment.PaymentType.SESSION_FEE,
            Payment.PaymentStatus.COMPLETED
        )) {
            throw new RuntimeException("This session has already been paid for.");
        }

        String paymentProvider =
            provider == null ? "" : provider.trim();

        Set<String> supportedProviders = Set.of(
            "MTN MoMo",
            "Telecel Cash",
            "AirtelTigo Money"
        );

        if (!supportedProviders.contains(paymentProvider)) {
            throw new RuntimeException(
                "Select a supported Mobile Money provider."
            );
        }

        String paymentNumber =
            momoNumber == null ? "" : momoNumber.trim();

        if (!paymentNumber.matches("\\d{10}")) {
            throw new RuntimeException(
                "Enter a valid 10-digit Mobile Money number."
            );
        }

        ensureStudentHasNoConflict(student, session);

        String reference = createReference("PAY");

        Payment studentPayment = Payment.builder()
            .user(student)
            .session(session)
            .amountGhc(session.getFeeGhc())
            .type(Payment.PaymentType.SESSION_FEE)
            .status(Payment.PaymentStatus.COMPLETED)
            .reference(reference)
            .description(
                "Session: " + session.getSubject() +
                " with " + session.getTeacher().getFullName() +
                " via " + paymentProvider +
                maskNumber(paymentNumber)
            )
            .build();
        paymentRepository.save(studentPayment);

        double commission = session.getFeeGhc() * 0.10;

        Payment platformFee = Payment.builder()
            .user(session.getTeacher())
            .session(session)
            .amountGhc(-commission)
            .type(Payment.PaymentType.PLATFORM_FEE)
            .status(Payment.PaymentStatus.COMPLETED)
            .reference(reference)
            .description("Platform commission for: " + session.getSubject())
            .build();
        paymentRepository.save(platformFee);

        Payment teacherCredit = Payment.builder()
            .user(session.getTeacher())
            .session(session)
            .amountGhc(session.getFeeGhc() - commission)
            .type(Payment.PaymentType.SESSION_FEE)
            .status(Payment.PaymentStatus.COMPLETED)
            .reference(reference)
            .description("Earnings from: " + session.getSubject())
            .build();
        paymentRepository.save(teacherCredit);

        // Payment and enrollment are completed in the same transaction so a
        // paid student cannot be left without access to the session.
        session.getEnrolledStudents().add(student);
        sessionRepository.save(session);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "Payment recorded and enrollment completed.");
        result.put("reference", reference);
        result.put("amount", session.getFeeGhc());
        result.put("provider", paymentProvider);
        result.put("momoNumber", maskNumber(paymentNumber));
        return result;
    }

    @Transactional
    public Map<String, String> requestWithdrawal(
        String teacherEmail,
        double amount,
        String momoNumber
    ) {
        User teacher = userService.findByEmail(teacherEmail);
        requireRole(teacher, User.Role.TEACHER, "Only teachers can request withdrawals.");

        if (amount <= 0) {
            throw new RuntimeException("Withdrawal amount must be greater than zero.");
        }

        if (momoNumber == null || !momoNumber.trim().matches("\\d{10}")) {
            throw new RuntimeException("Enter a valid 10-digit MoMo number.");
        }

        Double availableBalance =
            paymentRepository.getAvailableBalanceByTeacher(teacher);

        if (availableBalance == null || availableBalance < amount) {
            throw new RuntimeException("Insufficient available balance.");
        }

        String reference = createReference("PAYOUT");

        Payment payout = Payment.builder()
            .user(teacher)
            .amountGhc(-amount)
            .type(Payment.PaymentType.PAYOUT)
            .status(Payment.PaymentStatus.PENDING)
            .reference(reference)
            .description("MoMo withdrawal to " + momoNumber.trim())
            .build();

        paymentRepository.save(payout);

        return Map.of(
            "message",
            "Withdrawal of GHC " + String.format("%.2f", amount) +
            " initiated. Ref: " + reference,
            "reference",
            reference
        );
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getPaymentHistory(String email) {
        User user = userService.findByEmail(email);
        List<Map<String, Object>> list = new ArrayList<>();

        for (Payment payment : paymentRepository.findByUserOrderByCreatedAtDesc(user)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", payment.getId());
            item.put("type", payment.getType().name());
            item.put("description", safe(payment.getDescription()));
            item.put("amountGhc", payment.getAmountGhc());
            item.put("status", payment.getStatus().name());
            item.put("reference", safe(payment.getReference()));
            item.put(
                "createdAt",
                payment.getCreatedAt() != null
                    ? payment.getCreatedAt().toString()
                    : ""
            );
            list.add(item);
        }

        return list;
    }

    @Transactional
    public Map<String, String> adminPayTeacher(
        Long teacherId,
        double amount,
        String notes
    ) {
        User teacher = userRepository.findById(teacherId)
            .orElseThrow(() -> new RuntimeException("Teacher not found."));

        requireRole(teacher, User.Role.TEACHER, "The selected user is not a teacher.");

        if (amount <= 0) {
            throw new RuntimeException("Payout amount must be greater than zero.");
        }

        String reference = createReference("ADMIN");

        Payment payout = Payment.builder()
            .user(teacher)
            .amountGhc(-amount)
            .type(Payment.PaymentType.PAYOUT)
            .status(Payment.PaymentStatus.COMPLETED)
            .reference(reference)
            .description(
                notes == null || notes.isBlank()
                    ? "Manual payout by admin"
                    : notes.trim()
            )
            .build();

        paymentRepository.save(payout);

        return Map.of(
            "message",
            "GHC " + String.format("%.2f", amount) +
            " paid to " + teacher.getFullName(),
            "reference",
            reference
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPlatformRevenue() {
        Double total = paymentRepository.getTotalPlatformRevenue();
        return Map.of("totalRevenue", total == null ? 0.0 : total);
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

    private String maskNumber(String number) {
        if (number == null || number.isBlank()) {
            return "";
        }
        if (number.length() <= 4) {
            return " (" + number + ")";
        }
        return " (******" + number.substring(number.length() - 4) + ")";
    }

    private String createReference(String prefix) {
        return prefix + "-" +
            UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();
    }

    private void requireRole(
        User user,
        User.Role role,
        String message
    ) {
        if (user.getRole() != role) {
            throw new RuntimeException(message);
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
