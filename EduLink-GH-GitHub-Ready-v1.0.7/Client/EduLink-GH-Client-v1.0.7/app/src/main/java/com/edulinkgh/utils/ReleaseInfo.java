package com.edulinkgh.utils;

/** Public product information for EduLink GH. */
public final class ReleaseInfo {

    public static final String APP_NAME = "EduLink GH";
    public static final String VERSION = "1.0.7";
    public static final String CLIENT_BUILD = VERSION;
    public static final int COPYRIGHT_YEAR = 2026;
    public static final String MOTTO =
        "Find the right tutor. Learn with confidence.";

    private ReleaseInfo() {
    }

    public static String footerText() {
        return "© " +
            COPYRIGHT_YEAR +
            " " +
            APP_NAME +
            " · v" +
            VERSION +
            " · " +
            MOTTO;
    }
}
