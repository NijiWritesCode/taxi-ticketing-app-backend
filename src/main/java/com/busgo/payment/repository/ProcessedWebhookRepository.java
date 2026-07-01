package com.busgo.payment.repository;

import com.busgo.payment.domain.ProcessedWebhook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcessedWebhookRepository extends JpaRepository<ProcessedWebhook, String> {
    boolean existsByEventId(String eventId);
}
