package com.busgo.seat.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "seats")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class Seat {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID scheduleId;

    @Column(nullable = false)
    private String seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeatStatus status = SeatStatus.AVAILABLE;

    private UUID lockedBy;
    private Instant lockedUntil;
    private Instant updatedAt;
    
    @Column(nullable = false)
    private Instant createdAt = Instant.now();
    
    @Version
    private Integer version;
}
