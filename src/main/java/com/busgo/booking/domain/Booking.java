package com.busgo.booking.domain;

import com.busgo.auth.domain.User;
import com.busgo.common.exception.InvalidStateTransitionException;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "bookings")
@EntityListeners(AuditingEntityListener.class)
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private UUID scheduleId;

    @Column(unique = true, nullable = false)
    private String pnr;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BookingStatus status = BookingStatus.PENDING;

    @Column(nullable = false)
    private Long totalAmount;                // Kobo

    private String idempotencyKey;
    private String cancellationReason;
    private Instant expiresAt;

    @CreatedDate  private Instant createdAt;
    @LastModifiedDate private Instant updatedAt;

    // ---- State machine ----
    private static final Map<BookingStatus, Set<BookingStatus>> TRANSITIONS = Map.of(
        BookingStatus.PENDING,          Set.of(BookingStatus.PAYMENT_PENDING, BookingStatus.CANCELLED, BookingStatus.EXPIRED),
        BookingStatus.PAYMENT_PENDING,  Set.of(BookingStatus.CONFIRMED, BookingStatus.CANCELLED, BookingStatus.EXPIRED),
        BookingStatus.CONFIRMED,        Set.of(BookingStatus.CANCELLED),
        BookingStatus.CANCELLED,        Set.of(BookingStatus.REFUNDED),
        BookingStatus.EXPIRED,          Set.of(),
        BookingStatus.REFUNDED,         Set.of()
    );

    public void transitionTo(BookingStatus next) {
        Set<BookingStatus> allowed = TRANSITIONS.getOrDefault(this.status, Set.of());
        if (!allowed.contains(next))
            throw new InvalidStateTransitionException(
                "Cannot move booking " + this.id + " from " + this.status + " to " + next);
        this.status = next;
    }

    public void confirm()   { transitionTo(BookingStatus.CONFIRMED); }
    public void cancel()    { transitionTo(BookingStatus.CANCELLED); }
    public void expire()    { transitionTo(BookingStatus.EXPIRED); }
    public void refund()    { transitionTo(BookingStatus.REFUNDED); }
    public void startPayment() { transitionTo(BookingStatus.PAYMENT_PENDING); }

    public boolean isActive() {
        return status == BookingStatus.PENDING || status == BookingStatus.PAYMENT_PENDING;
    }
}
