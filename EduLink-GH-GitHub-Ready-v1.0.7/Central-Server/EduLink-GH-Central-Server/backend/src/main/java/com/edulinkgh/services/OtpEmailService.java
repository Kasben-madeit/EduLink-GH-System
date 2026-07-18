package com.edulinkgh.services;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
public class OtpEmailService {

    private static final Logger LOGGER =
        LoggerFactory.getLogger(
            OtpEmailService.class
        );

    private final JavaMailSender mailSender;

    @Value("${app.auth.mail.enabled:false}")
    private boolean enabled;

    @Value("${app.auth.mail.from:}")
    private String fromAddress;

    @Value("${app.auth.mail.demo-recipient:}")
    private String demoRecipient;

    public OtpEmailService(
        JavaMailSender mailSender
    ) {
        this.mailSender = mailSender;
    }

    @PostConstruct
    public void logConfigurationStatus() {
        LOGGER.info(
            "Security email configuration: enabled={}, senderConfigured={}",
            enabled,
            fromAddress != null &&
                !fromAddress.isBlank()
        );
    }

    public void sendRegistrationVerification(
        String accountEmail,
        String code
    ) {
        send(
            accountEmail,
            "Verify your EduLink GH account",
            "Welcome to EduLink GH." +
                System.lineSeparator() +
                System.lineSeparator() +
                "Your account verification code is: " +
                code +
                System.lineSeparator() +
                System.lineSeparator() +
                "The code expires in 10 minutes. " +
                "Do not share it with anyone."
        );
    }

    public void sendPasswordReset(
        String accountEmail,
        String code
    ) {
        send(
            accountEmail,
            "EduLink GH password reset code",
            "Use this code to reset your EduLink GH password: " +
                code +
                System.lineSeparator() +
                System.lineSeparator() +
                "The code expires in 10 minutes. " +
                "Do not share it with anyone."
        );
    }

    public void sendDeviceLogin(
        String accountEmail,
        String code,
        String deviceName
    ) {
        String safeDevice =
            deviceName == null ||
            deviceName.isBlank()
                ? "a new computer"
                : deviceName.trim();

        send(
            accountEmail,
            "EduLink GH new computer verification",
            "A sign-in attempt was made from " +
                safeDevice +
                "." +
                System.lineSeparator() +
                System.lineSeparator() +
                "Your verification code is: " +
                code +
                System.lineSeparator() +
                System.lineSeparator() +
                "The code expires in 10 minutes. " +
                "If this was not you, do not share the code."
        );
    }


    public void sendTwoFactorChange(
        String accountEmail,
        String code,
        boolean enabling
    ) {
        send(
            accountEmail,
            enabling
                ? "Enable EduLink GH two-factor authentication"
                : "Disable EduLink GH two-factor authentication",
            "Use this code to confirm the security change: " +
                code +
                System.lineSeparator() +
                System.lineSeparator() +
                "The code expires in 10 minutes. Do not share it with anyone."
        );
    }

    public void sendTwoFactorLogin(
        String accountEmail,
        String code
    ) {
        send(
            accountEmail,
            "EduLink GH sign-in security code",
            "Your two-factor authentication code is: " +
                code +
                System.lineSeparator() +
                System.lineSeparator() +
                "The code expires in 10 minutes. If you did not try to sign in, do not share the code."
        );
    }

    public void sendNotification(
        String accountEmail,
        String subject,
        String body
    ) {
        try {
            send(accountEmail, subject, body);
        } catch (RuntimeException exception) {
            LOGGER.warn(
                "Account notification email was not delivered to {}: {}",
                maskRecipient(accountEmail),
                exception.getMessage()
            );
        }
    }

    private void send(
        String accountEmail,
        String subject,
        String body
    ) {
        if (
            !enabled ||
            fromAddress == null ||
            fromAddress.isBlank()
        ) {
            throw new RuntimeException(
                "Email verification is not configured. Contact support."
            );
        }

        String recipient =
            resolveRecipient(accountEmail);

        SimpleMailMessage message =
            new SimpleMailMessage();

        message.setFrom(fromAddress.trim());
        message.setReplyTo(fromAddress.trim());
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);
        message.setSentDate(new Date());

        MailException finalFailure = null;

        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                mailSender.send(message);

                LOGGER.info(
                    "Security email accepted by SMTP for recipient {} on attempt {}",
                    maskRecipient(recipient),
                    attempt
                );
                return;

            } catch (MailException exception) {
                finalFailure = exception;

                LOGGER.warn(
                    "Security email attempt {} failed for recipient {}: {}",
                    attempt,
                    maskRecipient(recipient),
                    exception.getMessage()
                );

                if (attempt < 2) {
                    try {
                        Thread.sleep(1500);
                    } catch (
                        InterruptedException interrupted
                    ) {
                        Thread.currentThread()
                            .interrupt();
                        break;
                    }
                }
            }
        }

        LOGGER.error(
            "Security email failed for recipient {} after retry: {}",
            maskRecipient(recipient),
            finalFailure == null
                ? "Unknown mail error"
                : finalFailure.getMessage(),
            finalFailure
        );

        throw new RuntimeException(
            "The security email could not be sent. Check the email address and try again."
        );
    }

    private String maskRecipient(
        String email
    ) {
        if (
            email == null ||
            !email.contains("@")
        ) {
            return "unknown";
        }

        int at = email.indexOf('@');
        String local = email.substring(0, at);

        return (
            local.isEmpty()
                ? "*"
                : local.substring(0, 1) + "***"
        ) + email.substring(at);
    }

    /**
     * Seeded demonstration accounts use placeholder addresses.
     * Their codes may be redirected to the configured administrator
     * test mailbox, while real accounts receive codes directly.
     */
    private String resolveRecipient(
        String accountEmail
    ) {
        String normalized =
            accountEmail == null
                ? ""
                : accountEmail.trim().toLowerCase();

        boolean placeholder =
            normalized.endsWith("@email.com") ||
            normalized.endsWith("@edulinkgh.com");

        if (
            placeholder &&
            demoRecipient != null &&
            !demoRecipient.isBlank()
        ) {
            return demoRecipient.trim();
        }

        return accountEmail.trim();
    }
}
