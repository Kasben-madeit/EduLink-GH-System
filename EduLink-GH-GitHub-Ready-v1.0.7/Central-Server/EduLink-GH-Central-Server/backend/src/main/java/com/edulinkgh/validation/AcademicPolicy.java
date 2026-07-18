package com.edulinkgh.validation;

/**
 * Server-side academic rules. These checks cannot be bypassed by changing
 * the JavaFX client or sending a manual HTTP request.
 */
public final class AcademicPolicy {

    private AcademicPolicy() {
    }

    public static boolean isUniversityLevel(
        String teachingLevel
    ) {
        return teachingLevel != null &&
            teachingLevel.toLowerCase().contains("university");
    }

    public static boolean meetsUniversityTutorMinimum(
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

    public static void validateUniversityTutor(
        String teachingLevel,
        String qualification
    ) {
        if (
            isUniversityLevel(teachingLevel) &&
            !meetsUniversityTutorMinimum(qualification)
        ) {
            throw new RuntimeException(
                "University tutors must have at least a Degree. " +
                "Accepted levels are Degree, Postgraduate Diploma, " +
                "Master's Degree or Doctorate."
            );
        }
    }
}
