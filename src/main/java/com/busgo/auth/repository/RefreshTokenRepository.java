package com.busgo.auth.repository;

import com.busgo.auth.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHash(String hash);
    
    @Modifying
    @Query("DELETE FROM RefreshToken r WHERE r.user.id = :userId")
    void revokeAllByUser(UUID userId);
    
    @Modifying
    @Query("DELETE FROM RefreshToken r WHERE r.user.id = :userId AND r.deviceInfo = :deviceInfo")
    void revokeByUserAndDevice(UUID userId, String deviceInfo);
}
