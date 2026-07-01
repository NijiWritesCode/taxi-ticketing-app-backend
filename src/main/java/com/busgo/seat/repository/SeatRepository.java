package com.busgo.seat.repository;

import com.busgo.seat.domain.Seat;
import com.busgo.seat.domain.SeatStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SeatRepository extends JpaRepository<Seat, UUID> {
    List<Seat> findByScheduleIdOrderBySeatNumber(UUID scheduleId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Seat s WHERE s.id IN :ids")
    List<Seat> findAllByIdWithLock(@Param("ids") List<UUID> ids);

    @Query("SELECT s FROM Seat s WHERE s.scheduleId = :sid AND s.status = 'AVAILABLE'")
    List<Seat> findAvailableSeats(@Param("sid") UUID scheduleId);

    @Modifying
    @Query("UPDATE Seat s SET s.status = :status WHERE s.id IN :ids")
    int updateStatusBatch(@Param("ids") List<UUID> ids, @Param("status") SeatStatus status);

    @Query("SELECT s FROM Seat s WHERE s.seatNumber IN :seatNumbers AND s.scheduleId = :scheduleId")
    List<Seat> findBySeatNumbersAndScheduleId(@Param("seatNumbers") List<String> seatNumbers, @Param("scheduleId") UUID scheduleId);
}
