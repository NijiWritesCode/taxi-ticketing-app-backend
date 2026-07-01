package com.busgo.schedule.dto;

import java.time.Instant;
import java.util.UUID;

public record ScheduleResponse(
    UUID id,
    UUID routeId,
    UUID operatorId,
    UUID busId,
    Instant departureTime,
    Instant arrivalTime,
    Long basePrice,
    String busType,
    Integer availableSeats,
    String status
) {}
