package com.edulinkgh.services;

import com.edulinkgh.models.Rating;
import com.edulinkgh.models.Session;
import com.edulinkgh.models.User;
import com.edulinkgh.repositories.RatingRepository;
import com.edulinkgh.repositories.SessionRepository;
import com.edulinkgh.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RatingService {

    private final RatingRepository ratingRepository;
    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final UserService userService;

    public RatingService(
        RatingRepository ratingRepository,
        UserRepository userRepository,
        SessionRepository sessionRepository,
        UserService userService
    ) {
        this.ratingRepository = ratingRepository;
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.userService = userService;
    }

    @Transactional
    public Map<String, Object> rateTeacher(
        String studentEmail,
        Long teacherId,
        int stars,
        String comment
    ) {
        User student = userService.findByEmail(studentEmail);

        if (student.getRole() != User.Role.STUDENT) {
            throw new RuntimeException("Only students can rate teachers.");
        }

        if (stars < 1 || stars > 5) {
            throw new RuntimeException("Rating must be between 1 and 5 stars.");
        }

        User teacher = userRepository.findById(teacherId)
            .orElseThrow(() -> new RuntimeException("Teacher not found."));

        if (teacher.getRole() != User.Role.TEACHER) {
            throw new RuntimeException("The selected user is not a teacher.");
        }

        boolean completedLesson = sessionRepository
            .findByEnrolledStudent(student)
            .stream()
            .anyMatch(session ->
                session.getTeacher().getId().equals(teacher.getId()) &&
                session.getStatus() == Session.SessionStatus.COMPLETED
            );

        if (!completedLesson) {
            throw new RuntimeException(
                "You can review a tutor after completing a session with them."
            );
        }

        Rating rating = ratingRepository
            .findByStudentAndTeacher(student, teacher)
            .orElse(
                Rating.builder()
                    .student(student)
                    .teacher(teacher)
                    .build()
            );

        rating.setStars(stars);
        rating.setComment(
            comment == null ? "" : comment.trim()
        );
        ratingRepository.save(rating);

        Double average =
            ratingRepository.findAverageRatingByTeacher(teacher);
        Long count =
            ratingRepository.countByTeacher(teacher);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "Rating submitted successfully.");
        result.put(
            "averageRating",
            average == null
                ? 0.0
                : Math.round(average * 10.0) / 10.0
        );
        result.put("reviewCount", count == null ? 0L : count);
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTeacherRatings(Long teacherId) {
        User teacher = userRepository.findById(teacherId)
            .orElseThrow(() -> new RuntimeException("Teacher not found."));

        if (teacher.getRole() != User.Role.TEACHER) {
            throw new RuntimeException("The selected user is not a teacher.");
        }

        List<Map<String, Object>> list = new ArrayList<>();

        for (Rating rating : ratingRepository.findByTeacher(teacher)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", rating.getId());
            item.put("studentName", rating.getStudent().getFullName());
            item.put("stars", rating.getStars());
            item.put(
                "comment",
                rating.getComment() == null ? "" : rating.getComment()
            );
            item.put(
                "createdAt",
                rating.getCreatedAt() == null
                    ? ""
                    : rating.getCreatedAt().toString()
            );
            list.add(item);
        }

        return list;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getRatingStatus(
        String studentEmail,
        Long teacherId
    ) {
        User student = userService.findByEmail(studentEmail);

        if (student.getRole() != User.Role.STUDENT) {
            throw new RuntimeException("Only students can check rating status.");
        }

        User teacher = userRepository.findById(teacherId)
            .orElseThrow(() -> new RuntimeException("Teacher not found."));

        boolean hasRated =
            ratingRepository.existsByStudentAndTeacher(student, teacher);

        return Map.of("hasRated", hasRated);
    }
}
