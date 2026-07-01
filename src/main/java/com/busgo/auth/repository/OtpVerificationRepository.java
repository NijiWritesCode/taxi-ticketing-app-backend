package com.busgo.auth.repository;

import com.busgo.auth.domain.OtpVerification;
import com.busgo.auth.domain.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OtpVerificationRepository extends JpaRepository<OtpVerification, UUID> {
    
    @Query("""
        SELECT o FROM OtpVerification o 
        WHERE o.phone = :phone 
          AND o.purpose = :purpose 
          AND o.used = false 
        ORDER BY o.expiresAt DESC LIMIT 1
    """)
    Optional<OtpVerification> findLatestUnusedByPhoneAndPurpose(String phone, OtpPurpose purpose);
}
