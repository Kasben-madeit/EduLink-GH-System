package com.edulinkgh.utils;

import java.util.Arrays;

/**
 * Shared academic levels, subjects, university courses and qualifications
 * used throughout the JavaFX application.
 */
public final class AcademicOptions {

    public static final String[] STUDENT_LEVELS = {
        "Primary",
        "JHS",
        "SHS",
        "University"
    };

    public static final String[] SCHOOL_SUBJECTS = {
        "Mathematics",
        "English Language",
        "Integrated Science",
        "Social Studies",
        "ICT",
        "French",
        "Physics",
        "Chemistry",
        "Biology",
        "Economics"
    };

    public static final String[] UNIVERSITY_COURSES = {
        "Computer Science",
        "Information Technology",
        "Software Engineering",
        "Programming",
        "Data Structures & Algorithms",
        "Database Systems",
        "Calculus",
        "Statistics",
        "Accounting",
        "Finance",
        "Business Administration",
        "Microeconomics",
        "Macroeconomics",
        "Engineering Mathematics",
        "Electrical Engineering",
        "Mechanical Engineering",
        "Civil Engineering",
        "Nursing",
        "Public Health",
        "Law",
        "Psychology",
        "Sociology",
        "Communication Studies",
        "Agriculture"
    };

    public static final String[] TUTOR_SUBJECTS =
        combine(SCHOOL_SUBJECTS, UNIVERSITY_COURSES);

    public static final String[] TEACHING_LEVELS = {
        "Primary (1–6)",
        "JHS (1–3)",
        "SHS (1–3)",
        "University",
        "Primary & JHS",
        "JHS & SHS",
        "Primary to SHS",
        "All Levels including University"
    };

    public static final String[] QUALIFICATIONS = {
        "Secondary School Certificate (WASSCE/SSSCE)",
        "Technical or Vocational Certificate",
        "Professional Certificate",
        "Diploma",
        "Higher National Diploma (HND)",
        "Degree",
        "Postgraduate Diploma",
        "Master's Degree",
        "Doctorate (PhD)",
        "Other Qualification"
    };

    private AcademicOptions() {
    }

    public static boolean isUniversityLevel(String level) {
        return level != null &&
            level.toLowerCase().contains("university");
    }

    public static boolean isUniversityTutorQualified(
        String qualification
    ) {
        if (qualification == null) {
            return false;
        }

        String normalized =
            qualification.trim().toLowerCase();

        return normalized.equals("degree") ||
            normalized.equals("postgraduate diploma") ||
            normalized.equals("master's degree") ||
            normalized.equals("masters degree") ||
            normalized.equals("doctorate (phd)") ||
            normalized.equals("doctorate") ||
            normalized.contains("bachelor") ||
            normalized.contains("bsc") ||
            normalized.contains("b.a") ||
            normalized.contains("bed") ||
            normalized.contains("master") ||
            normalized.contains("doctorate") ||
            normalized.contains("phd");
    }

    public static String universityQualificationMessage() {
        return "University tutors must have at least a Degree. " +
            "Accepted levels are Degree, Postgraduate Diploma, " +
            "Master's Degree or Doctorate.";
    }

    private static String[] combine(
        String[] first,
        String[] second
    ) {
        String[] combined = Arrays.copyOf(
            first,
            first.length + second.length
        );

        System.arraycopy(
            second,
            0,
            combined,
            first.length,
            second.length
        );

        return combined;
    }
}
