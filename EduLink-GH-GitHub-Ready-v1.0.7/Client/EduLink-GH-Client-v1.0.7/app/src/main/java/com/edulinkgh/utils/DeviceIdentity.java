package com.edulinkgh.utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

public final class DeviceIdentity {

    private static String cachedDeviceId;

    private DeviceIdentity() {
    }

    public static synchronized String getDeviceId() {
        if (
            cachedDeviceId != null &&
            !cachedDeviceId.isBlank()
        ) {
            return cachedDeviceId;
        }

        Path path = deviceIdPath();

        try {
            if (Files.exists(path)) {
                String existing = Files
                    .readString(
                        path,
                        StandardCharsets.UTF_8
                    )
                    .trim();

                if (!existing.isBlank()) {
                    cachedDeviceId = existing;
                    return existing;
                }
            }

            Files.createDirectories(
                path.getParent()
            );

            cachedDeviceId =
                UUID.randomUUID().toString();

            Files.writeString(
                path,
                cachedDeviceId,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
            );

            return cachedDeviceId;
        } catch (IOException exception) {
            if (cachedDeviceId == null) {
                cachedDeviceId =
                    UUID.randomUUID().toString();
            }

            return cachedDeviceId;
        }
    }

    public static String getDeviceName() {
        String computerName =
            System.getenv("COMPUTERNAME");

        if (
            computerName == null ||
            computerName.isBlank()
        ) {
            computerName = "Windows computer";
        }

        return computerName.trim();
    }

    private static Path deviceIdPath() {
        String localAppData =
            System.getenv("LOCALAPPDATA");

        Path root;

        if (
            localAppData != null &&
            !localAppData.isBlank()
        ) {
            root = Path.of(localAppData);
        } else {
            root = Path.of(
                System.getProperty("user.home"),
                "AppData",
                "Local"
            );
        }

        return root
            .resolve("EduLinkGH")
            .resolve("device-id.txt");
    }
}
