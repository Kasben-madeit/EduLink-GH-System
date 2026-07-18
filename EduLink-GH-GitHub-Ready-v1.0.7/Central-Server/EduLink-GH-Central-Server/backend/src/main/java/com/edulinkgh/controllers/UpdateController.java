package com.edulinkgh.controllers;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Publishes optional EduLink GH client update information and the matching ZIP.
 */
@RestController
@RequestMapping("/api/updates")
public class UpdateController {

    private static final String METADATA_FILE =
        "client-update.json";

    private final ObjectMapper objectMapper;
    private final Path updateRoot;

    public UpdateController(
        ObjectMapper objectMapper,
        @Value("${app.update.root:updates}")
        String updateRoot
    ) {
        this.objectMapper =
            objectMapper;

        this.updateRoot =
            Path.of(updateRoot)
                .toAbsolutePath()
                .normalize();
    }

    @GetMapping("/client")
    public ResponseEntity<?> clientUpdate() {
        try {
            UpdateMetadata metadata =
                readMetadata();

            if (metadata == null) {
                return ResponseEntity
                    .noContent()
                    .build();
            }

            Path packagePath =
                resolvePackage(
                    metadata.fileName()
                );

            if (
                !Files.isRegularFile(
                    packagePath
                )
            ) {
                return ResponseEntity
                    .noContent()
                    .build();
            }

            Map<String, Object> response =
                new LinkedHashMap<>();

            response.put(
                "version",
                metadata.version()
            );
            response.put(
                "title",
                metadata.title()
            );
            response.put(
                "notes",
                metadata.notes()
            );
            response.put(
                "fileName",
                packagePath.getFileName()
                    .toString()
            );
            response.put(
                "sha256",
                metadata.sha256()
            );
            response.put(
                "publishedAt",
                metadata.publishedAt()
            );
            response.put(
                "downloadUrl",
                "/updates/client/download"
            );

            return ResponseEntity.ok(
                response
            );
        } catch (Exception exception) {
            return ResponseEntity
                .noContent()
                .build();
        }
    }

    @GetMapping("/client/download")
    public ResponseEntity<Resource>
    downloadClientUpdate() {
        try {
            UpdateMetadata metadata =
                readMetadata();

            if (metadata == null) {
                return ResponseEntity
                    .notFound()
                    .build();
            }

            Path packagePath =
                resolvePackage(
                    metadata.fileName()
                );

            if (
                !Files.isRegularFile(
                    packagePath
                )
            ) {
                return ResponseEntity
                    .notFound()
                    .build();
            }

            Resource resource =
                new FileSystemResource(
                    packagePath
                );

            ContentDisposition disposition =
                ContentDisposition
                    .attachment()
                    .filename(
                        packagePath
                            .getFileName()
                            .toString()
                    )
                    .build();

            return ResponseEntity.ok()
                .contentType(
                    MediaType.parseMediaType(
                        "application/zip"
                    )
                )
                .contentLength(
                    Files.size(
                        packagePath
                    )
                )
                .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    disposition.toString()
                )
                .body(resource);
        } catch (Exception exception) {
            return ResponseEntity
                .notFound()
                .build();
        }
    }

    private UpdateMetadata readMetadata()
        throws Exception {
        Path metadataPath =
            updateRoot.resolve(
                    METADATA_FILE
                )
                .normalize();

        if (
            !metadataPath.startsWith(
                updateRoot
            ) ||
            !Files.isRegularFile(
                metadataPath
            )
        ) {
            return null;
        }

        Map<String, Object> values =
            objectMapper.readValue(
                metadataPath.toFile(),
                new TypeReference<
                    Map<String, Object>
                >() {
                }
            );

        String version =
            text(
                values.get(
                    "version"
                )
            );

        String fileName =
            text(
                values.get(
                    "fileName"
                )
            );

        if (
            version.isBlank() ||
            fileName.isBlank()
        ) {
            return null;
        }

        return new UpdateMetadata(
            version,
            defaultText(
                text(
                    values.get(
                        "title"
                    )
                ),
                "EduLink GH Update"
            ),
            text(
                values.get(
                    "notes"
                )
            ),
            fileName,
            text(
                values.get(
                    "sha256"
                )
            ),
            defaultText(
                text(
                    values.get(
                        "publishedAt"
                    )
                ),
                Instant.now()
                    .toString()
            )
        );
    }

    private Path resolvePackage(
        String fileName
    ) {
        String safeName =
            Path.of(fileName)
                .getFileName()
                .toString();

        Path packagePath =
            updateRoot.resolve(
                    safeName
                )
                .normalize();

        if (
            !packagePath.startsWith(
                updateRoot
            )
        ) {
            throw new IllegalArgumentException(
                "Invalid update package path."
            );
        }

        return packagePath;
    }

    private String text(
        Object value
    ) {
        return value == null
            ? ""
            : value.toString().trim();
    }

    private String defaultText(
        String value,
        String fallback
    ) {
        return value == null ||
            value.isBlank()
                ? fallback
                : value;
    }

    private record UpdateMetadata(
        String version,
        String title,
        String notes,
        String fileName,
        String sha256,
        String publishedAt
    ) {
    }
}
