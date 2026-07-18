package com.edulinkgh.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * Small JSON helper for the simple API payloads used by the desktop app.
 * It is not a full JSON library, but it correctly handles escaped strings,
 * nested objects and arrays returned by the EduLink backend.
 */
public final class JsonParser {

    private JsonParser() {
        // Utility class
    }

    public static String getString(String json, String key) {
        int valueStart = findValueStart(json, key);
        if (valueStart < 0 || valueStart >= json.length()) {
            return "";
        }

        char first = json.charAt(valueStart);

        if (first == '{') {
            int end = findMatching(json, valueStart, '{', '}');
            return end > valueStart
                ? json.substring(valueStart, end + 1)
                : "";
        }

        if (first == '[') {
            int end = findMatching(json, valueStart, '[', ']');
            return end > valueStart
                ? json.substring(valueStart, end + 1)
                : "";
        }

        if (first != '"') {
            int end = valueStart;
            while (
                end < json.length() &&
                json.charAt(end) != ',' &&
                json.charAt(end) != '}' &&
                json.charAt(end) != ']'
            ) {
                end++;
            }

            String value = json.substring(valueStart, end).trim();
            return "null".equals(value) ? "" : value;
        }

        StringBuilder result = new StringBuilder();
        boolean escaped = false;

        for (int i = valueStart + 1; i < json.length(); i++) {
            char current = json.charAt(i);

            if (escaped) {
                switch (current) {
                    case 'n' -> result.append('\n');
                    case 'r' -> result.append('\r');
                    case 't' -> result.append('\t');
                    case 'b' -> result.append('\b');
                    case 'f' -> result.append('\f');
                    case '"' -> result.append('"');
                    case '\\' -> result.append('\\');
                    case '/' -> result.append('/');
                    default -> result.append(current);
                }
                escaped = false;
                continue;
            }

            if (current == '\\') {
                escaped = true;
                continue;
            }

            if (current == '"') {
                return result.toString();
            }

            result.append(current);
        }

        return "";
    }

    public static long getLong(String json, String key) {
        String raw = getRawValue(json, key);
        if (raw.isEmpty()) {
            return 0L;
        }

        try {
            return Long.parseLong(stripQuotes(raw));
        } catch (NumberFormatException exception) {
            return 0L;
        }
    }

    public static double getDouble(String json, String key) {
        String raw = getRawValue(json, key);
        if (raw.isEmpty()) {
            return 0.0;
        }

        try {
            return Double.parseDouble(stripQuotes(raw));
        } catch (NumberFormatException exception) {
            return 0.0;
        }
    }

    public static boolean getBoolean(String json, String key) {
        return "true".equalsIgnoreCase(
            stripQuotes(getRawValue(json, key))
        );
    }

    public static String getError(String json) {
        if (json == null || json.isBlank()) {
            return "Something went wrong. Please try again.";
        }

        String error = getString(json, "error");
        if (!error.isBlank()) {
            return error;
        }

        String message = getString(json, "message");
        if (!message.isBlank()) {
            return message;
        }

        int errorsIndex = json.indexOf("\"errors\"");
        if (errorsIndex >= 0) {
            int objectStart = json.indexOf('{', errorsIndex);
            int objectEnd = findMatching(json, objectStart, '{', '}');

            if (objectStart >= 0 && objectEnd > objectStart) {
                String errorsObject = json.substring(objectStart, objectEnd + 1);
                int colon = errorsObject.indexOf(':');
                if (colon >= 0) {
                    int quote = errorsObject.indexOf('"', colon + 1);
                    if (quote >= 0) {
                        return getFirstString(errorsObject, quote);
                    }
                }
            }
        }

        return "Something went wrong. Please try again.";
    }

    public static List<String> parseArray(String json) {
        List<String> items = new ArrayList<>();

        if (json == null) {
            return items;
        }

        String trimmed = json.trim();
        if (trimmed.length() < 2 || !trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            return items;
        }

        int depth = 0;
        int itemStart = -1;
        boolean inString = false;
        boolean escaped = false;

        for (int i = 1; i < trimmed.length() - 1; i++) {
            char current = trimmed.charAt(i);

            if (escaped) {
                escaped = false;
                continue;
            }

            if (current == '\\' && inString) {
                escaped = true;
                continue;
            }

            if (current == '"') {
                inString = !inString;
                continue;
            }

            if (inString) {
                continue;
            }

            if (current == '{' || current == '[') {
                if (depth == 0) {
                    itemStart = i;
                }
                depth++;
                continue;
            }

            if (current == '}' || current == ']') {
                depth--;
                if (depth == 0 && itemStart >= 0) {
                    items.add(
                        trimmed.substring(itemStart, i + 1).trim()
                    );
                    itemStart = -1;
                }
            }
        }

        return items;
    }

    public static String buildJson(String... keyValues) {
        if (keyValues == null || keyValues.length % 2 != 0) {
            throw new IllegalArgumentException(
                "JSON fields must be supplied as key-value pairs."
            );
        }

        StringBuilder json = new StringBuilder("{");

        for (int i = 0; i < keyValues.length; i += 2) {
            if (i > 0) {
                json.append(',');
            }

            json.append('"')
                .append(escape(keyValues[i]))
                .append("\":\"")
                .append(escape(keyValues[i + 1]))
                .append('"');
        }

        return json.append('}').toString();
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }

        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\b", "\\b")
            .replace("\f", "\\f")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t");
    }

    private static int findValueStart(String json, String key) {
        if (json == null || key == null) {
            return -1;
        }

        String pattern = "\"" + key + "\"";
        int keyIndex = json.indexOf(pattern);
        if (keyIndex < 0) {
            return -1;
        }

        int colon = json.indexOf(':', keyIndex + pattern.length());
        if (colon < 0) {
            return -1;
        }

        int start = colon + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) {
            start++;
        }

        return start;
    }

    private static String getRawValue(String json, String key) {
        int start = findValueStart(json, key);
        if (start < 0 || start >= json.length()) {
            return "";
        }

        boolean inString = json.charAt(start) == '"';
        boolean escaped = false;
        int end = start;

        while (end < json.length()) {
            char current = json.charAt(end);

            if (end > start) {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\' && inString) {
                    escaped = true;
                } else if (current == '"' && inString) {
                    end++;
                    break;
                } else if (!inString && (current == ',' || current == '}' || current == ']')) {
                    break;
                }
            }

            end++;
        }

        return json.substring(start, Math.min(end, json.length())).trim();
    }

    private static String stripQuotes(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (
            trimmed.length() >= 2 &&
            trimmed.startsWith("\"") &&
            trimmed.endsWith("\"")
        ) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static int findMatching(
        String value,
        int start,
        char open,
        char close
    ) {
        if (start < 0) {
            return -1;
        }

        int depth = 0;
        boolean inString = false;
        boolean escaped = false;

        for (int i = start; i < value.length(); i++) {
            char current = value.charAt(i);

            if (escaped) {
                escaped = false;
                continue;
            }

            if (current == '\\' && inString) {
                escaped = true;
                continue;
            }

            if (current == '"') {
                inString = !inString;
                continue;
            }

            if (inString) {
                continue;
            }

            if (current == open) depth++;
            if (current == close) depth--;

            if (depth == 0) {
                return i;
            }
        }

        return -1;
    }

    private static String getFirstString(String value, int startQuote) {
        StringBuilder result = new StringBuilder();
        boolean escaped = false;

        for (int i = startQuote + 1; i < value.length(); i++) {
            char current = value.charAt(i);

            if (escaped) {
                result.append(current);
                escaped = false;
                continue;
            }

            if (current == '\\') {
                escaped = true;
                continue;
            }

            if (current == '"') {
                return result.toString();
            }

            result.append(current);
        }

        return "Something went wrong. Please try again.";
    }
}
