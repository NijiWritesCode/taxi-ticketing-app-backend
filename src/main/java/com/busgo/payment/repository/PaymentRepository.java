package com.busgo.payment.repository;

import com.busgo.payment.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByReference(String reference);
    Optional<Payment> findByIdempotencyKey(String key);
    List<Payment> findByPaidAtBetween(Instant start, Instant end);

    @Query("""
        SELECT p FROM Payment p
        WHERE p.status = 'PENDING'
          AND p.createdAt < :cutoff
        """)
    List<Payment> findStalePendingPayments(@Param("cutoff") Instant cutoff);
}
