package com.edulinkgh.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Account-isolated in-app notification store.
 *
 * Every notification belongs to the currently signed-in account. Switching
 * from a student to a teacher or administrator cannot expose notifications
 * created under another account.
 */
public final class NotificationCenter {

    private static final Map<String, Entry> ENTRIES =
        new LinkedHashMap<>();

    private static final DateTimeFormatter TIME_FORMAT =
        DateTimeFormatter.ofPattern("MMM d, HH:mm");

    private static String currentOwnerKey = "SIGNED_OUT";

    private NotificationCenter() {
    }

    /**
     * Selects the account whose notifications may be read or changed.
     * The user ID is the primary identity so profile edits do not create
     * another notification scope.
     */
    public static synchronized void bindToUser(
        String role,
        Long userId,
        String email
    ) {
        currentOwnerKey = buildOwnerKey(
            role,
            userId,
            email
        );
    }

    public static synchronized void addEvent(
        String key,
        String title,
        String body,
        String color
    ) {
        if (!UserPreferences.pushNotificationsEnabled()) {
            return;
        }

        String safeKey = safeKey(key);

        ENTRIES.put(
            storageKey(currentOwnerKey, safeKey),
            new Entry(
                currentOwnerKey,
                safeKey,
                title,
                body,
                "Just now",
                true,
                color,
                System.currentTimeMillis()
            )
        );
    }

    public static synchronized void upsertContext(
        String key,
        String title,
        String body,
        String time,
        String color
    ) {
        String safeKey = safeKey(key);
        String storageKey =
            storageKey(currentOwnerKey, safeKey);

        Entry existing = ENTRIES.get(storageKey);

        if (existing == null) {
            ENTRIES.put(
                storageKey,
                new Entry(
                    currentOwnerKey,
                    safeKey,
                    title,
                    body,
                    safeTime(time),
                    false,
                    color,
                    System.currentTimeMillis() - 1
                )
            );
            return;
        }

        existing.title = title;
        existing.body = body;
        existing.time = safeTime(time);
        existing.color = color;
    }

    public static synchronized List<Entry> snapshot() {
        List<Entry> copy = new ArrayList<>();

        for (Entry entry : ENTRIES.values()) {
            if (currentOwnerKey.equals(entry.ownerKey)) {
                copy.add(entry.copy());
            }
        }

        copy.sort(
            Comparator.comparingLong(Entry::createdAt)
                .reversed()
        );

        return copy;
    }

    public static synchronized void markRead(String key) {
        Entry entry = ENTRIES.get(
            storageKey(
                currentOwnerKey,
                safeKey(key)
            )
        );

        if (entry != null) {
            entry.unread = false;
        }
    }

    public static synchronized void markAllRead() {
        for (Entry entry : ENTRIES.values()) {
            if (currentOwnerKey.equals(entry.ownerKey)) {
                entry.unread = false;
            }
        }
    }

    public static synchronized long unreadCount() {
        return ENTRIES.values()
            .stream()
            .filter(
                entry ->
                    currentOwnerKey.equals(entry.ownerKey) &&
                    entry.unread
            )
            .count();
    }

    /**
     * Removes notifications with a prefix only for the current account.
     */
    public static synchronized void removeByPrefix(
        String prefix
    ) {
        String safePrefix =
            prefix == null ? "" : prefix;

        Iterator<Map.Entry<String, Entry>> iterator =
            ENTRIES.entrySet().iterator();

        while (iterator.hasNext()) {
            Entry entry = iterator.next().getValue();

            if (
                currentOwnerKey.equals(entry.ownerKey) &&
                entry.key.startsWith(safePrefix)
            ) {
                iterator.remove();
            }
        }
    }

    /**
     * Clears every stored account when a user explicitly logs out.
     */
    public static synchronized void clear() {
        ENTRIES.clear();
        currentOwnerKey = "SIGNED_OUT";
    }

    private static String buildOwnerKey(
        String role,
        Long userId,
        String email
    ) {
        String normalizedRole =
            role == null
                ? "UNKNOWN"
                : role.trim().toUpperCase(Locale.ROOT);

        if (userId != null && userId > 0) {
            return normalizedRole + ":ID:" + userId;
        }

        String normalizedEmail =
            email == null
                ? "UNKNOWN"
                : email.trim().toLowerCase(Locale.ROOT);

        return normalizedRole + ":EMAIL:" + normalizedEmail;
    }

    private static String storageKey(
        String ownerKey,
        String notificationKey
    ) {
        return ownerKey + "::" + notificationKey;
    }

    private static String safeKey(String key) {
        if (key == null || key.isBlank()) {
            return "notification-" +
                System.nanoTime();
        }

        return key.trim();
    }

    private static String safeTime(String value) {
        if (value == null || value.isBlank()) {
            return LocalDateTime.now()
                .format(TIME_FORMAT);
        }

        return value;
    }

    public static final class Entry {
        private final String ownerKey;
        private final String key;
        private String title;
        private String body;
        private String time;
        private boolean unread;
        private String color;
        private final long createdAt;

        private Entry(
            String ownerKey,
            String key,
            String title,
            String body,
            String time,
            boolean unread,
            String color,
            long createdAt
        ) {
            this.ownerKey = ownerKey;
            this.key = key;
            this.title = title;
            this.body = body;
            this.time = time;
            this.unread = unread;
            this.color = color;
            this.createdAt = createdAt;
        }

        private Entry copy() {
            return new Entry(
                ownerKey,
                key,
                title,
                body,
                time,
                unread,
                color,
                createdAt
            );
        }

        public String key() {
            return key;
        }

        public String title() {
            return title;
        }

        public String body() {
            return body;
        }

        public String time() {
            return time;
        }

        public boolean unread() {
            return unread;
        }

        public String color() {
            return color;
        }

        public long createdAt() {
            return createdAt;
        }
    }
}
