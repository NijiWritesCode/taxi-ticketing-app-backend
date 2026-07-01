package com.busgo.schedule.dto;

import com.busgo.schedule.domain.Schedule;
import com.busgo.seat.domain.Seat;
import java.util.List;

public record ScheduleSeatsResponse(
    Schedule schedule,
    List<Seat> seats
) {}
