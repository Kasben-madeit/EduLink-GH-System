package com.edulinkgh.repositories;

import com.edulinkgh.models.TrustedDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TrustedDeviceRepository
    extends JpaRepository<TrustedDevice, Long> {

    Optional<TrustedDevice> findByUserIdAndDeviceId(
        Long userId,
        String deviceId
    );

    void deleteByUserId(Long userId);
}
