package com.edulinkgh.services;

import com.edulinkgh.models.Feedback;
import com.edulinkgh.models.User;
import com.edulinkgh.repositories.FeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final UserService userService;
    private final OtpEmailService emailService;

    public FeedbackService(
        FeedbackRepository feedbackRepository,
        UserService userService,
        OtpEmailService emailService
    ) {
        this.feedbackRepository = feedbackRepository;
        this.userService = userService;
        this.emailService = emailService;
    }

    @Transactional
    public Map<String, Object> submit(
        String userEmail,
        String category,
        String message
    ) {
        User user = userService.findByEmail(userEmail);
        String cleanCategory = category == null || category.isBlank()
            ? "Other"
            : category.trim();
        String cleanMessage = message == null ? "" : message.trim();

        if (cleanMessage.length() < 10) {
            throw new RuntimeException("Feedback must contain at least 10 characters.");
        }
        if (cleanMessage.length() > 1500) {
            throw new RuntimeException("Feedback cannot exceed 1500 characters.");
        }

        Feedback feedback = new Feedback();
        feedback.setUser(user);
        feedback.setCategory(cleanCategory);
        feedback.setMessage(cleanMessage);
        feedbackRepository.save(feedback);

        if (user.isEmailAlertsEnabled()) {
            emailService.sendNotification(
                user.getEmail(),
                "EduLink GH feedback received",
                "Thank you for helping improve EduLink GH. Your feedback has been recorded under: " + cleanCategory + "."
            );
        }

        return Map.of(
            "message", "Feedback submitted successfully.",
            "feedbackId", feedback.getId()
        );
    }
}
