package com.busgo.route.dto;

import java.util.UUID;

public record RouteResponse(
    UUID id,
    String originCity,
    String destinationCity,
    Integer distanceKm,
    Double estimatedDurationHours
) {}
