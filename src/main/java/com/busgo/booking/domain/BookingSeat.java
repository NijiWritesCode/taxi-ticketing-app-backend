package com.busgo.booking.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "booking_seats")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BookingSeat {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", nullable = false)
    private com.busgo.seat.domain.Seat seat;

    @Column(nullable = false)
    private String seatNumber;

    @Column(nullable = false)
    private Long price;
}
