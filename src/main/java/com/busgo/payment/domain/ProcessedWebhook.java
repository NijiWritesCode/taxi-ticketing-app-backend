package com.busgo.payment.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "processed_webhooks")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ProcessedWebhook {
    @Id
    @Column(name = "event_id")
    private String eventId;

    @Column(nullable = false)
    private String provider;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    @Column(name = "raw_payload")
    private String rawPayload;
}
