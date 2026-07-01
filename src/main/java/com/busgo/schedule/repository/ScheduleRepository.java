package com.busgo.schedule.repository;

import com.busgo.schedule.domain.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, UUID> {
    
    @Query("""
        SELECT s FROM Schedule s 
        WHERE s.routeId = :routeId 
          AND s.departureTime >= :from 
          AND s.departureTime < :to 
          AND s.status = 'SCHEDULED'
        ORDER BY s.departureTime ASC
    """)
    List<Schedule> findAvailable(@Param("routeId") UUID routeId, @Param("from") Instant from, @Param("to") Instant to);

    @Modifying
    @Query("UPDATE Schedule s SET s.availableSeats = s.availableSeats - :count WHERE s.id = :scheduleId AND s.availableSeats >= :count")
    int decrementAvailableSeats(@Param("scheduleId") UUID scheduleId, @Param("count") int count);
}
