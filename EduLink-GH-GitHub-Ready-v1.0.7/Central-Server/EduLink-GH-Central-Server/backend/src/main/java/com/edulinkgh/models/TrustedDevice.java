package com.edulinkgh.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "trusted_devices",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_trusted_device_user_device",
            columnNames = {"user_id", "device_id"}
        )
    }
)
public class TrustedDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(
        name = "device_id",
        nullable = false,
        length = 100
    )
    private String deviceId;

    @Column(name = "device_name", length = 180)
    private String deviceName;

    @Column(name = "trusted_at", nullable = false)
    private LocalDateTime trustedAt;

    @Column(name = "last_used_at", nullable = false)
    private LocalDateTime lastUsedAt;

    public TrustedDevice() {
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public LocalDateTime getTrustedAt() {
        return trustedAt;
    }

    public LocalDateTime getLastUsedAt() {
        return lastUsedAt;
    }

    public void setId(Long value) {
        id = value;
    }

    public void setUserId(Long value) {
        userId = value;
    }

    public void setDeviceId(String value) {
        deviceId = value;
    }

    public void setDeviceName(String value) {
        deviceName = value;
    }

    public void setTrustedAt(LocalDateTime value) {
        trustedAt = value;
    }

    public void setLastUsedAt(LocalDateTime value) {
        lastUsedAt = value;
    }
}
