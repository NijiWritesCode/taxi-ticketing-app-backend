package com.busgo.schedule.controller;

import com.busgo.common.response.ApiResponse;
import com.busgo.route.dto.RouteResponse;
import com.busgo.route.service.RouteService;
import com.busgo.schedule.dto.ScheduleResponse;
import com.busgo.schedule.dto.ScheduleSearchRequest;
import com.busgo.schedule.dto.ScheduleSeatsResponse;
import com.busgo.schedule.service.ScheduleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Routes & Schedules")
public class ScheduleController {

    private final RouteService    routeSvc;
    private final ScheduleService scheduleSvc;

    @GetMapping("/routes/search")
    public ApiResponse<List<RouteResponse>> searchRoutes(
            @RequestParam String originCity,
            @RequestParam String destinationCity) {
        return ApiResponse.success(routeSvc.search(originCity, destinationCity));
    }

    @GetMapping("/schedules/search")
    public ApiResponse<List<ScheduleResponse>> searchSchedules(
            @Valid ScheduleSearchRequest req) {
        return ApiResponse.success(scheduleSvc.search(req));
    }

    @GetMapping("/schedules/{id}")
    public ApiResponse<ScheduleResponse> getSchedule(@PathVariable UUID id) {
        return ApiResponse.success(scheduleSvc.getById(id));
    }

    @GetMapping("/schedules/{id}/seats")
    public ApiResponse<ScheduleSeatsResponse> getSeats(@PathVariable UUID id) {
        return ApiResponse.success(scheduleSvc.getSeats(id));
    }
}
