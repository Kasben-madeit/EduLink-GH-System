package com.edulinkgh.services;

import com.edulinkgh.models.Session;
import com.edulinkgh.models.User;
import com.edulinkgh.repositories.SessionRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class SessionReminderScheduler {

    private final SessionRepository sessionRepository;
    private final OtpEmailService emailService;

    public SessionReminderScheduler(
        SessionRepository sessionRepository,
        OtpEmailService emailService
    ) {
        this.sessionRepository = sessionRepository;
        this.emailService = emailService;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void sendUpcomingReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = now.plusMinutes(25);
        LocalDateTime to = now.plusMinutes(35);

        for (Session session : sessionRepository.findUpcomingAndLive()) {
            if (session.isReminderSent() ||
                session.getStatus() != Session.SessionStatus.UPCOMING ||
                session.getScheduledAt() == null ||
                session.getScheduledAt().isBefore(from) ||
                session.getScheduledAt().isAfter(to)) {
                continue;
            }

            String time = session.getScheduledAt().format(
                DateTimeFormatter.ofPattern("MMM d, h:mm a")
            );

            for (User student : session.getEnrolledStudents()) {
                if (student.isSessionRemindersEnabled()) {
                    emailService.sendNotification(
                        student.getEmail(),
                        "EduLink GH session reminder",
                        "Your " + session.getSubject() + " lesson starts around " + time + "."
                    );
                }
            }

            session.setReminderSent(true);
            sessionRepository.save(session);
        }
    }
}
