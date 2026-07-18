package com.edulinkgh.utils;

import javafx.application.Platform;

import java.net.http.HttpResponse;
import java.util.prefs.Preferences;

/** Notification preferences mirrored locally and on the central server. */
public final class UserPreferences {

    private static final Preferences PREFS =
        Preferences.userNodeForPackage(UserPreferences.class);

    private static volatile boolean pushNotifications =
        PREFS.getBoolean("pushNotifications", true);
    private static volatile boolean emailAlerts =
        PREFS.getBoolean("emailAlerts", true);
    private static volatile boolean sessionReminders =
        PREFS.getBoolean("sessionReminders", true);

    private UserPreferences() {
    }

    public static boolean pushNotificationsEnabled() {
        return pushNotifications;
    }

    public static boolean emailAlertsEnabled() {
        return emailAlerts;
    }

    public static boolean sessionRemindersEnabled() {
        return sessionReminders;
    }

    public static void setPushNotifications(boolean enabled) {
        pushNotifications = enabled;
        PREFS.putBoolean("pushNotifications", enabled);
    }

    public static void setEmailAlerts(boolean enabled) {
        emailAlerts = enabled;
        PREFS.putBoolean("emailAlerts", enabled);
    }

    public static void setSessionReminders(boolean enabled) {
        sessionReminders = enabled;
        PREFS.putBoolean("sessionReminders", enabled);
    }

    public static void refreshAsync(Runnable afterRefresh) {
        if (!ApiClient.isLoggedIn()) {
            if (afterRefresh != null) {
                Platform.runLater(afterRefresh);
            }
            return;
        }

        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.get("/users/me/preferences");
                if (ApiClient.isSuccess(response)) {
                    String body = response.body();
                    setPushNotifications(JsonParser.getBoolean(body, "pushNotifications"));
                    setEmailAlerts(JsonParser.getBoolean(body, "emailAlerts"));
                    setSessionReminders(JsonParser.getBoolean(body, "sessionReminders"));
                }
            } catch (Exception ignored) {
                // Local preferences remain available while offline.
            } finally {
                if (afterRefresh != null) {
                    Platform.runLater(afterRefresh);
                }
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    public static void saveAsync(Runnable onSuccess, java.util.function.Consumer<String> onError) {
        if (!ApiClient.isLoggedIn()) {
            return;
        }

        String json = JsonParser.buildJson(
            "pushNotifications", String.valueOf(pushNotifications),
            "emailAlerts", String.valueOf(emailAlerts),
            "sessionReminders", String.valueOf(sessionReminders)
        );

        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> response = ApiClient.put(
                    "/users/me/preferences",
                    json
                );
                Platform.runLater(() -> {
                    if (ApiClient.isSuccess(response)) {
                        if (onSuccess != null) {
                            onSuccess.run();
                        }
                    } else if (onError != null) {
                        onError.accept(JsonParser.getError(response.body()));
                    }
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    if (onError != null) {
                        onError.accept("Preferences will sync when the connection is available.");
                    }
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }
}
