package com.busgo.schedule.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "schedules")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class Schedule {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID routeId;

    @Column(nullable = false)
    private UUID operatorId;

    @Column(nullable = false)
    private UUID busId;

    @Column(nullable = false)
    private Instant departureTime;

    @Column(nullable = false)
    private Instant arrivalTime;

    @Column(nullable = false)
    private Long basePrice;

    @Column(nullable = false)
    private String busType;

    @Column(nullable = false)
    private Integer availableSeats;

    @Column(nullable = false)
    private String status = "SCHEDULED";

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
