package com.busgo.schedule.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ScheduleSearchRequest(
    @NotBlank String originCity,
    @NotBlank String destinationCity,
    @NotNull LocalDate travelDate
) {}
