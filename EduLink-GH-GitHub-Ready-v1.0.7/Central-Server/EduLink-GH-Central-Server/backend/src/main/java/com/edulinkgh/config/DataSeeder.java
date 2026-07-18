package com.edulinkgh.config;

import com.edulinkgh.models.Rating;
import com.edulinkgh.models.Session;
import com.edulinkgh.models.User;
import com.edulinkgh.repositories.RatingRepository;
import com.edulinkgh.repositories.SessionRepository;
import com.edulinkgh.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final RatingRepository ratingRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.admin-password:CHANGE_ME_ADMIN_PASSWORD}")
    private String adminPassword;

    @Value("${app.seed.demo-password:CHANGE_ME_DEMO_PASSWORD}")
    private String demoPassword;

    public DataSeeder(
        UserRepository userRepository,
        SessionRepository sessionRepository,
        RatingRepository ratingRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.ratingRepository = ratingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }

        User admin = findOrCreateAdmin();
        User abena = findOrCreateTeacher(
            "Abena Mensah",
            "abena.mensah@email.com",
            "0241234567",
            "Mathematics",
            "JHS/SHS",
            "BSc Mathematics, UCC",
            "Passionate mathematics educator with 8 years experience."
        );

        User kwame = findOrCreateTeacher(
            "Kwame Asante",
            "kwame.asante@email.com",
            "0551234567",
            "Integrated Science",
            "Primary/JHS",
            "BSc Education (Science), UG",
            "Science teacher focused on practical and clear explanations."
        );

        User ama = findOrCreateTeacher(
            "Ama Osei",
            "ama.osei@email.com",
            "0271234567",
            "English Language",
            "Primary/JHS",
            "BA English, KNUST",
            "English educator supporting reading, writing and comprehension."
        );

        User kofi = findOrCreateTeacher(
            "Kofi Boateng",
            "kofi.boateng@email.com",
            "0231234567",
            "Social Studies",
            "JHS",
            "BA Social Studies, UDS",
            "Social Studies tutor with a strong interest in Ghanaian history."
        );

        User yaa = findOrCreateTeacher(
            "Dr. Yaa Owusu",
            "yaa.owusu@email.com",
            "0261234567",
            "Computer Science",
            "University",
            "Doctorate (PhD)",
            "University lecturer supporting programming, algorithms and software projects."
        );

        User daniel = findOrCreateTeacher(
            "Daniel Adjei",
            "daniel.adjei@email.com",
            "0541234567",
            "Accounting",
            "University",
            "Master's Degree",
            "Accounting tutor supporting financial accounting and university exam preparation."
        );

        User esi = findOrCreateStudent(
            "Esi Mensah",
            "esi.mensah@email.com",
            "0244567890",
            "Achimota School",
            "JHS"
        );

        User kojo = findOrCreateStudent(
            "Kojo Boateng",
            "kojo.boateng@email.com",
            "0209876543",
            "Accra Academy",
            "SHS"
        );

        if (sessionRepository.count() == 0) {
            seedUpcomingSessions(abena, kwame, ama, kofi);
        }

        seedUniversitySessionsIfMissing(
            yaa,
            daniel
        );

        if (
            sessionRepository.findByStatus(
                Session.SessionStatus.COMPLETED
            ).isEmpty()
        ) {
            seedCompletedSessions(
                abena,
                kwame,
                ama,
                kofi,
                esi,
                kojo
            );
        }

        if (ratingRepository.count() == 0) {
            seedRatings(abena, kwame, ama, kofi, esi, kojo);
        }

        System.out.println("EduLink GH demo data is ready.");
        System.out.println("------------------------------------------");
        System.out.println("Admin:   admin@edulinkgh.com / " + adminPassword);
        System.out.println("Teacher: abena.mensah@email.com / " + demoPassword);
        System.out.println("Student: esi.mensah@email.com / " + demoPassword);
        System.out.println("------------------------------------------");
    }

    private User findOrCreateAdmin() {
        return userRepository.findByEmail("admin@edulinkgh.com")
            .orElseGet(() -> userRepository.save(
                User.builder()
                    .fullName("EduLink Admin")
                    .email("admin@edulinkgh.com")
                    .password(passwordEncoder.encode(adminPassword))
                    .phone("0200000000")
                    .role(User.Role.ADMIN)
                    .status(User.AccountStatus.ACTIVE)
                    .build()
            ));
    }

    private User findOrCreateTeacher(
        String fullName,
        String email,
        String phone,
        String subject,
        String teachingLevel,
        String qualification,
        String bio
    ) {
        return userRepository.findByEmail(email)
            .orElseGet(() -> userRepository.save(
                User.builder()
                    .fullName(fullName)
                    .email(email)
                    .password(passwordEncoder.encode(demoPassword))
                    .phone(phone)
                    .role(User.Role.TEACHER)
                    .subject(subject)
                    .teachingLevel(teachingLevel)
                    .qualification(qualification)
                    .bio(bio)
                    .qualificationVerified(true)
                    .status(User.AccountStatus.ACTIVE)
                    .build()
            ));
    }

    private User findOrCreateStudent(
        String fullName,
        String email,
        String phone,
        String schoolName,
        String schoolLevel
    ) {
        return userRepository.findByEmail(email)
            .orElseGet(() -> userRepository.save(
                User.builder()
                    .fullName(fullName)
                    .email(email)
                    .password(passwordEncoder.encode(demoPassword))
                    .phone(phone)
                    .role(User.Role.STUDENT)
                    .schoolName(schoolName)
                    .schoolLevel(schoolLevel)
                    .status(User.AccountStatus.ACTIVE)
                    .build()
            ));
    }

    private void seedUpcomingSessions(
        User abena,
        User kwame,
        User ama,
        User kofi
    ) {
        sessionRepository.save(
            Session.builder()
                .subject("Mathematics")
                .description("Quadratic equations and factorization.")
                .scheduledAt(LocalDateTime.now().plusHours(1))
                .durationMinutes(60)
                .feeGhc(45.00)
                .teacher(abena)
                .status(Session.SessionStatus.UPCOMING)
                .build()
        );

        sessionRepository.save(
            Session.builder()
                .subject("English Language")
                .description("Essay writing and comprehension.")
                .scheduledAt(LocalDateTime.now().plusHours(3))
                .durationMinutes(60)
                .feeGhc(40.00)
                .teacher(ama)
                .status(Session.SessionStatus.UPCOMING)
                .build()
        );

        sessionRepository.save(
            Session.builder()
                .subject("Integrated Science")
                .description("Photosynthesis and the human body systems.")
                .scheduledAt(LocalDateTime.now().plusDays(1).withHour(10).withMinute(0))
                .durationMinutes(90)
                .feeGhc(40.00)
                .teacher(kwame)
                .status(Session.SessionStatus.UPCOMING)
                .build()
        );

        sessionRepository.save(
            Session.builder()
                .subject("Social Studies")
                .description("Ghana's independence and governance.")
                .scheduledAt(LocalDateTime.now().plusDays(1).withHour(14).withMinute(0))
                .durationMinutes(60)
                .feeGhc(35.00)
                .teacher(kofi)
                .status(Session.SessionStatus.UPCOMING)
                .build()
        );
    }

    private void seedUniversitySessionsIfMissing(
        User computerScienceTutor,
        User accountingTutor
    ) {
        boolean computerScienceExists =
            sessionRepository
                .findByTeacher(computerScienceTutor)
                .stream()
                .anyMatch(session ->
                    "Computer Science".equalsIgnoreCase(
                        session.getSubject()
                    )
                );

        if (!computerScienceExists) {
            sessionRepository.save(
                Session.builder()
                    .subject("Computer Science")
                    .description(
                        "Programming fundamentals, algorithms and problem solving."
                    )
                    .scheduledAt(
                        LocalDateTime.now()
                            .plusDays(2)
                            .withHour(16)
                            .withMinute(0)
                    )
                    .durationMinutes(90)
                    .feeGhc(70.00)
                    .teacher(computerScienceTutor)
                    .status(
                        Session.SessionStatus.UPCOMING
                    )
                    .build()
            );
        }

        boolean accountingExists =
            sessionRepository
                .findByTeacher(accountingTutor)
                .stream()
                .anyMatch(session ->
                    "Accounting".equalsIgnoreCase(
                        session.getSubject()
                    )
                );

        if (!accountingExists) {
            sessionRepository.save(
                Session.builder()
                    .subject("Accounting")
                    .description(
                        "Financial statements, ledgers and university exam practice."
                    )
                    .scheduledAt(
                        LocalDateTime.now()
                            .plusDays(3)
                            .withHour(18)
                            .withMinute(0)
                    )
                    .durationMinutes(90)
                    .feeGhc(65.00)
                    .teacher(accountingTutor)
                    .status(
                        Session.SessionStatus.UPCOMING
                    )
                    .build()
            );
        }
    }

    private void seedCompletedSessions(
        User abena,
        User kwame,
        User ama,
        User kofi,
        User esi,
        User kojo
    ) {
        saveCompletedSession(
            abena,
            esi,
            "Mathematics",
            "Algebra revision and exam practice.",
            60,
            45.00,
            5
        );

        saveCompletedSession(
            kwame,
            esi,
            "Integrated Science",
            "Cells, photosynthesis and practical examples.",
            75,
            40.00,
            9
        );

        saveCompletedSession(
            ama,
            kojo,
            "English Language",
            "Comprehension and structured essay writing.",
            60,
            40.00,
            7
        );

        saveCompletedSession(
            kofi,
            kojo,
            "Social Studies",
            "Governance, citizenship and Ghanaian history.",
            60,
            35.00,
            12
        );
    }

    private void saveCompletedSession(
        User teacher,
        User student,
        String subject,
        String description,
        int durationMinutes,
        double fee,
        int daysAgo
    ) {
        Session session = Session.builder()
            .subject(subject)
            .description(description)
            .scheduledAt(LocalDateTime.now().minusDays(daysAgo))
            .durationMinutes(durationMinutes)
            .feeGhc(fee)
            .teacher(teacher)
            .status(Session.SessionStatus.COMPLETED)
            .meetingLink("https://meet.edulinkgh.com/demo")
            .build();

        session.getEnrolledStudents().add(student);
        sessionRepository.save(session);
    }

    private void seedRatings(
        User abena,
        User kwame,
        User ama,
        User kofi,
        User esi,
        User kojo
    ) {
        saveRating(
            esi,
            abena,
            5,
            "Clear explanations and very helpful revision exercises."
        );
        saveRating(
            esi,
            kwame,
            4,
            "The practical examples made science easier to understand."
        );
        saveRating(
            kojo,
            ama,
            5,
            "Excellent support with essays and comprehension."
        );
        saveRating(
            kojo,
            kofi,
            4,
            "The lesson was organised and connected well to the syllabus."
        );
    }

    private void saveRating(
        User student,
        User teacher,
        int stars,
        String comment
    ) {
        if (
            ratingRepository.existsByStudentAndTeacher(
                student,
                teacher
            )
        ) {
            return;
        }

        ratingRepository.save(
            Rating.builder()
                .student(student)
                .teacher(teacher)
                .stars(stars)
                .comment(comment)
                .build()
        );
    }

}
