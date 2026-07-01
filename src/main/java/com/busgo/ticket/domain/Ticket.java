package com.busgo.ticket.domain;

import com.busgo.booking.domain.Booking;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tickets")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(nullable = false, unique = true)
    private String ticketRef;

    @Column(nullable = false, length = 1000)
    private String qrToken;

    @Column(nullable = false)
    private String qrImageUrl;

    @Column(nullable = false)
    @Builder.Default
    private String status = "VALID";

    @Builder.Default
    private boolean used = false;

    private Instant usedAt;
    private UUID scannedBy;

    @Column(nullable = false)
    @Builder.Default
    private Instant issuedAt = Instant.now();
}
