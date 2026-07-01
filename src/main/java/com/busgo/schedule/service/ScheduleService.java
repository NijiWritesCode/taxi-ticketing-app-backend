package com.busgo.schedule.service;

import com.busgo.common.exception.ResourceNotFoundException;
import com.busgo.route.domain.Route;
import com.busgo.route.repository.RouteRepository;
import com.busgo.schedule.domain.Schedule;
import com.busgo.schedule.dto.ScheduleResponse;
import com.busgo.schedule.dto.ScheduleSearchRequest;
import com.busgo.schedule.dto.ScheduleSeatsResponse;
import com.busgo.schedule.repository.ScheduleRepository;
import com.busgo.seat.domain.Seat;
import com.busgo.seat.repository.SeatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScheduleService {

    private final ScheduleRepository scheduleRepo;
    private final SeatRepository     seatRepo;
    private final RouteRepository    routeRepo;
    private final SeatAvailabilityCache availCache;

    public List<ScheduleResponse> search(ScheduleSearchRequest req) {
        LocalDate date = req.travelDate();
        Instant from = date.atStartOfDay(ZoneId.of("Africa/Lagos")).toInstant();
        Instant to   = date.plusDays(1).atStartOfDay(ZoneId.of("Africa/Lagos")).toInstant();

        Route route = routeRepo
            .findByOriginCityIgnoreCaseAndDestinationCityIgnoreCase(
                req.originCity(), req.destinationCity())
            .orElseThrow(() -> new ResourceNotFoundException("Route not found"));

        return scheduleRepo.findAvailable(route.getId(), from, to)
            .stream()
            .map(s -> mapToResponse(s, availCache.getAvailableCount(s.getId())))
            .collect(Collectors.toList());
    }

    public ScheduleSeatsResponse getSeats(UUID scheduleId) {
        Schedule schedule = scheduleRepo.findById(scheduleId)
            .orElseThrow(() -> new ResourceNotFoundException("Schedule not found"));
        List<Seat> seats = seatRepo.findByScheduleIdOrderBySeatNumber(scheduleId);
        return new ScheduleSeatsResponse(schedule, seats);
    }

    private ScheduleResponse mapToResponse(Schedule s, int availableCount) {
        return new ScheduleResponse(s.getId(), s.getRouteId(), s.getOperatorId(), s.getBusId(), s.getDepartureTime(), s.getArrivalTime(), s.getBasePrice(), s.getBusType(), availableCount, s.getStatus());
    }

    public ScheduleResponse getById(UUID id) {
        Schedule schedule = scheduleRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Schedule not found"));
        return mapToResponse(schedule, availCache.getAvailableCount(schedule.getId()));
    }
}
