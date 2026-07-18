package com.edulinkgh.utils;

import javafx.application.Platform;

import java.awt.Desktop;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Checks the EduLink GH central server for a newer client package and downloads
 * it to the user's Downloads folder. It never installs or overwrites a running
 * application automatically.
 */
public final class ClientUpdateService {

    public record UpdateInfo(
        String version,
        String title,
        String notes,
        String downloadUrl,
        String fileName,
        String sha256
    ) {
    }

    private static final HttpClient HTTP =
        HttpClient.newBuilder()
            .connectTimeout(
                Duration.ofSeconds(8)
            )
            .followRedirects(
                HttpClient.Redirect.NORMAL
            )
            .build();

    private static final AtomicBoolean CHECK_STARTED =
        new AtomicBoolean(false);

    private ClientUpdateService() {
    }

    public static void checkOnceAsync(
        Consumer<UpdateInfo> onAvailable
    ) {
        if (
            !CHECK_STARTED.compareAndSet(
                false,
                true
            )
        ) {
            return;
        }

        checkAsync(
            onAvailable,
            null,
            null
        );
    }

    /**
     * Performs a fresh update check. This method is used by the Settings page
     * and is not blocked by the one-time welcome-page check.
     */
    public static void checkAsync(
        Consumer<UpdateInfo> onAvailable,
        Runnable onCurrent,
        Consumer<String> onFailure
    ) {
        Thread worker = new Thread(() -> {
            try {
                HttpResponse<String> response =
                    ApiClient.getPublic(
                        "/updates/client"
                    );

                if (
                    response.statusCode() == 204
                ) {
                    runOnFxThread(
                        onCurrent
                    );
                    return;
                }

                if (
                    !ApiClient.isSuccess(
                        response
                    )
                ) {
                    runOnFxThread(
                        onFailure,
                        "The update service returned HTTP " +
                            response.statusCode() +
                            "."
                    );
                    return;
                }

                String body =
                    response.body();

                UpdateInfo info =
                    new UpdateInfo(
                        JsonParser.getString(
                            body,
                            "version"
                        ),
                        JsonParser.getString(
                            body,
                            "title"
                        ),
                        JsonParser.getString(
                            body,
                            "notes"
                        ),
                        JsonParser.getString(
                            body,
                            "downloadUrl"
                        ),
                        JsonParser.getString(
                            body,
                            "fileName"
                        ),
                        JsonParser.getString(
                            body,
                            "sha256"
                        )
                    );

                if (
                    isNewerVersion(
                        info.version(),
                        ReleaseInfo.CLIENT_BUILD
                    )
                ) {
                    runOnFxThread(
                        onAvailable,
                        info
                    );
                } else {
                    runOnFxThread(
                        onCurrent
                    );
                }
            } catch (Exception exception) {
                String message =
                    exception.getMessage();

                runOnFxThread(
                    onFailure,
                    message == null ||
                    message.isBlank()
                        ? "The update service could not be reached."
                        : message
                );
            }
        });

        worker.setName(
            "edulink-update-check"
        );
        worker.setDaemon(true);
        worker.start();
    }

    public static void downloadAsync(
        UpdateInfo info,
        Consumer<Path> onSuccess,
        Consumer<String> onFailure
    ) {
        Thread worker = new Thread(() -> {
            Path temporary = null;

            try {
                URI uri =
                    resolveDownloadUri(
                        info.downloadUrl()
                    );

                String fileName =
                    safeFileName(
                        info.fileName(),
                        info.version()
                    );

                Path downloads =
                    Path.of(
                        System.getProperty(
                            "user.home"
                        ),
                        "Downloads"
                    );

                Files.createDirectories(
                    downloads
                );

                Path destination =
                    downloads.resolve(
                        fileName
                    );

                temporary =
                    Files.createTempFile(
                        downloads,
                        "edulink-update-",
                        ".download"
                    );

                HttpRequest request =
                    HttpRequest.newBuilder()
                        .uri(uri)
                        .timeout(
                            Duration.ofMinutes(5)
                        )
                        .GET()
                        .build();

                HttpResponse<Path> response =
                    HTTP.send(
                        request,
                        HttpResponse.BodyHandlers
                            .ofFile(temporary)
                    );

                if (
                    response.statusCode() < 200 ||
                    response.statusCode() >= 300
                ) {
                    throw new IllegalStateException(
                        "The server returned HTTP " +
                        response.statusCode() +
                        "."
                    );
                }

                verifyChecksum(
                    temporary,
                    info.sha256()
                );

                Files.move(
                    temporary,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
                );

                temporary = null;

                openFolder(
                    downloads
                );

                Path completed =
                    destination;

                if (onSuccess != null) {
                    Platform.runLater(
                        () ->
                            onSuccess.accept(
                                completed
                            )
                    );
                }
            } catch (Exception exception) {
                if (temporary != null) {
                    try {
                        Files.deleteIfExists(
                            temporary
                        );
                    } catch (Exception ignored) {
                    }
                }

                if (onFailure != null) {
                    String message =
                        exception.getMessage();

                    Platform.runLater(
                        () ->
                            onFailure.accept(
                                message == null ||
                                message.isBlank()
                                    ? "The update could not be downloaded."
                                    : message
                            )
                    );
                }
            }
        });

        worker.setName(
            "edulink-update-download"
        );
        worker.setDaemon(true);
        worker.start();
    }

    private static void runOnFxThread(
        Runnable action
    ) {
        if (action != null) {
            Platform.runLater(action);
        }
    }

    private static <T> void runOnFxThread(
        Consumer<T> action,
        T value
    ) {
        if (action != null) {
            Platform.runLater(
                () ->
                    action.accept(value)
            );
        }
    }

    private static URI resolveDownloadUri(
        String downloadUrl
    ) {
        if (
            downloadUrl == null ||
            downloadUrl.isBlank()
        ) {
            throw new IllegalArgumentException(
                "The update download address is missing."
            );
        }

        URI candidate =
            URI.create(
                downloadUrl.trim()
            );

        if (candidate.isAbsolute()) {
            return candidate;
        }

        String base =
            ApiClient.BASE_URL.endsWith("/")
                ? ApiClient.BASE_URL.substring(
                    0,
                    ApiClient.BASE_URL.length() - 1
                )
                : ApiClient.BASE_URL;

        String relative =
            downloadUrl.startsWith("/")
                ? downloadUrl
                : "/" + downloadUrl;

        return URI.create(
            base + relative
        );
    }

    private static String safeFileName(
        String requested,
        String version
    ) {
        String fallback =
            "EduLink-GH-Client-v" +
            (
                version == null ||
                version.isBlank()
                    ? "latest"
                    : version
            ) +
            ".zip";

        String value =
            requested == null ||
            requested.isBlank()
                ? fallback
                : requested.trim();

        value =
            Path.of(value)
                .getFileName()
                .toString();

        if (
            !value.toLowerCase()
                .endsWith(".zip")
        ) {
            value += ".zip";
        }

        return value.replaceAll(
            "[\\/:*?\"<>|]",
            "_"
        );
    }

    private static void verifyChecksum(
        Path file,
        String expected
    ) throws Exception {
        if (
            expected == null ||
            expected.isBlank()
        ) {
            return;
        }

        MessageDigest digest =
            MessageDigest.getInstance(
                "SHA-256"
            );

        try (
            InputStream input =
                Files.newInputStream(file)
        ) {
            byte[] buffer =
                new byte[8192];

            int read;

            while (
                (read = input.read(buffer)) >= 0
            ) {
                if (read > 0) {
                    digest.update(
                        buffer,
                        0,
                        read
                    );
                }
            }
        }

        String actual =
            HexFormat.of()
                .formatHex(
                    digest.digest()
                );

        if (
            !actual.equalsIgnoreCase(
                expected.trim()
            )
        ) {
            throw new IllegalStateException(
                "The downloaded file did not pass the security check."
            );
        }
    }

    private static boolean isNewerVersion(
        String available,
        String installed
    ) {
        int[] left =
            numericParts(
                available
            );

        int[] right =
            numericParts(
                installed
            );

        int length =
            Math.max(
                left.length,
                right.length
            );

        for (int index = 0; index < length; index++) {
            int leftValue =
                index < left.length
                    ? left[index]
                    : 0;

            int rightValue =
                index < right.length
                    ? right[index]
                    : 0;

            if (leftValue != rightValue) {
                return leftValue >
                    rightValue;
            }
        }

        return false;
    }

    private static int[] numericParts(
        String version
    ) {
        if (
            version == null ||
            version.isBlank()
        ) {
            return new int[]{0};
        }

        String[] pieces =
            version.trim()
                .split("[^0-9]+");

        return java.util.Arrays.stream(
                pieces
            )
            .filter(
                piece ->
                    !piece.isBlank()
            )
            .mapToInt(piece -> {
                try {
                    return Integer.parseInt(
                        piece
                    );
                } catch (
                    NumberFormatException exception
                ) {
                    return 0;
                }
            })
            .toArray();
    }

    private static void openFolder(
        Path folder
    ) {
        try {
            if (
                Desktop.isDesktopSupported() &&
                Desktop.getDesktop()
                    .isSupported(
                        Desktop.Action.OPEN
                    )
            ) {
                Desktop.getDesktop()
                    .open(
                        folder.toFile()
                    );
            }
        } catch (Exception ignored) {
        }
    }
}
