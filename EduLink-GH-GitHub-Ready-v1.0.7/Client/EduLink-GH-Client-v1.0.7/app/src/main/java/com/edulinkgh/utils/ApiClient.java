package com.edulinkgh.utils;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

/**
 * Central HTTP client for the JavaFX application.
 */
public final class ApiClient {

    public static final String BASE_URL =
        resolveBaseUrl();

    private static String resolveBaseUrl() {
        String propertyValue = System.getProperty(
            "edulink.api.baseUrl"
        );

        if (
            propertyValue != null &&
            !propertyValue.isBlank()
        ) {
            return propertyValue.trim();
        }

        String environmentValue = System.getenv(
            "EDULINK_API_BASE_URL"
        );

        if (
            environmentValue != null &&
            !environmentValue.isBlank()
        ) {
            return environmentValue.trim();
        }

        return "http://127.0.0.1:8080/api";
    }

    private static final Duration REQUEST_TIMEOUT =
        Duration.ofSeconds(15);

    private static final HttpClient CLIENT =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static final HttpClient HEALTH_CLIENT =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    private static String jwtToken;
    private static String currentRole;
    private static Long currentUserId;
    private static String currentUserName;
    private static String currentEmail;

    private ApiClient() {
        // Utility class
    }

    public static void setToken(String token) {
        jwtToken = token == null ? null : token.trim();
    }

    public static String getToken() {
        return jwtToken;
    }

    public static boolean isLoggedIn() {
        return jwtToken != null && !jwtToken.isBlank();
    }

    public static void setCurrentUser(
        String role,
        Long userId,
        String name,
        String email
    ) {
        NotificationCenter.bindToUser(
            role,
            userId,
            email
        );

        currentRole = role;
        currentUserId = userId;
        currentUserName = name;
        currentEmail = email;
        UserPreferences.refreshAsync(null);
    }

    public static void clearSession() {
        jwtToken = null;
        currentRole = null;
        currentUserId = null;
        currentUserName = null;
        currentEmail = null;
        NotificationCenter.clear();
    }

    public static String getCurrentRole() {
        return currentRole;
    }

    public static Long getCurrentUserId() {
        return currentUserId;
    }

    public static String getCurrentUserName() {
        return currentUserName;
    }

    public static String getCurrentEmail() {
        return currentEmail;
    }

    public static HttpResponse<String> postPublic(
        String path,
        String json
    ) throws Exception {
        HttpRequest request = baseRequest(path)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(safeJson(json)))
            .build();

        return send(request);
    }

    public static HttpResponse<String> post(
        String path,
        String json
    ) throws Exception {
        HttpRequest request = authenticatedRequest(path)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(safeJson(json)))
            .build();

        return send(request);
    }

    public static HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = authenticatedRequest(path)
            .GET()
            .build();

        return send(request);
    }

    public static HttpResponse<String> getPublic(String path) throws Exception {
        HttpRequest request = baseRequest(path)
            .GET()
            .build();

        return send(request);
    }

    /**
     * Performs a short connection check without blocking the JavaFX thread.
     * Call this method only from a background thread.
     */
    public static boolean isServerAvailable() {
        try {
            HttpRequest request = HttpRequest
                .newBuilder()
                .uri(
                    URI.create(
                        BASE_URL + "/health"
                    )
                )
                .header(
                    "Accept",
                    "application/json"
                )
                .timeout(
                    Duration.ofSeconds(5)
                )
                .GET()
                .build();

            HttpResponse<Void> response =
                HEALTH_CLIENT.send(
                    request,
                    HttpResponse.BodyHandlers
                        .discarding()
                );

            return response.statusCode() >= 200 &&
                response.statusCode() < 300;
        } catch (Exception exception) {
            return false;
        }
    }

    public static HttpResponse<String> put(
        String path,
        String json
    ) throws Exception {
        HttpRequest request = authenticatedRequest(path)
            .header("Content-Type", "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(safeJson(json)))
            .build();

        return send(request);
    }


    public static HttpResponse<byte[]> getBytes(
        String path
    ) throws Exception {
        HttpRequest request = authenticatedRequest(path)
            .GET()
            .build();

        return CLIENT.send(
            request,
            HttpResponse.BodyHandlers.ofByteArray()
        );
    }

    public static HttpResponse<String> delete(String path) throws Exception {
        HttpRequest request = authenticatedRequest(path)
            .DELETE()
            .build();

        return send(request);
    }

    public static HttpResponse<String> postFile(
        String path,
        String fieldName,
        Path file
    ) throws Exception {
        requireLogin();

        if (file == null || !Files.isRegularFile(file)) {
            throw new IllegalArgumentException("The selected file cannot be read.");
        }

        String boundary = "----EduLinkBoundary" +
            UUID.randomUUID().toString().replace("-", "");

        byte[] body = buildMultipartBody(
            boundary,
            fieldName,
            file
        );

        HttpRequest request = authenticatedRequest(path)
            .header(
                "Content-Type",
                "multipart/form-data; boundary=" + boundary
            )
            .POST(HttpRequest.BodyPublishers.ofByteArray(body))
            .build();

        return send(request);
    }

    public static boolean isSuccess(
        HttpResponse<String> response
    ) {
        return response != null &&
            response.statusCode() >= 200 &&
            response.statusCode() < 300;
    }

    private static HttpRequest.Builder baseRequest(String path) {
        return HttpRequest.newBuilder()
            .uri(URI.create(BASE_URL + normalizePath(path)))
            .header("Accept", "application/json")
            .timeout(REQUEST_TIMEOUT);
    }

    private static HttpRequest.Builder authenticatedRequest(String path) {
        requireLogin();

        return baseRequest(path)
            .header("Authorization", "Bearer " + jwtToken);
    }

    private static HttpResponse<String> send(
        HttpRequest request
    ) throws Exception {
        return CLIENT.send(
            request,
            HttpResponse.BodyHandlers.ofString(
                StandardCharsets.UTF_8
            )
        );
    }

    private static void requireLogin() {
        if (!isLoggedIn()) {
            throw new IllegalStateException(
                "You must sign in before using this feature."
            );
        }
    }

    private static String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return "";
        }

        return path.startsWith("/") ? path : "/" + path;
    }

    private static String safeJson(String json) {
        return json == null || json.isBlank() ? "{}" : json;
    }

    private static byte[] buildMultipartBody(
        String boundary,
        String fieldName,
        Path file
    ) throws Exception {
        String contentType = Files.probeContentType(file);
        if (contentType == null || contentType.isBlank()) {
            contentType = "application/octet-stream";
        }

        ByteArrayOutputStream output =
            new ByteArrayOutputStream();

        String header =
            "--" + boundary + "\r\n" +
            "Content-Disposition: form-data; name=\"" +
            fieldName + "\"; filename=\"" +
            file.getFileName() + "\"\r\n" +
            "Content-Type: " + contentType + "\r\n\r\n";

        output.write(header.getBytes(StandardCharsets.UTF_8));
        output.write(Files.readAllBytes(file));
        output.write("\r\n".getBytes(StandardCharsets.UTF_8));
        output.write(
            ("--" + boundary + "--\r\n")
                .getBytes(StandardCharsets.UTF_8)
        );

        return output.toByteArray();
    }
}
