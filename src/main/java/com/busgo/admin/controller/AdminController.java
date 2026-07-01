package com.busgo.admin.controller;

import com.busgo.admin.service.AdminService;
import com.busgo.booking.domain.BookingStatus;
import com.busgo.booking.dto.BookingResponse;
import com.busgo.common.response.ApiResponse;
import com.busgo.common.response.PagedResponse;
import com.busgo.payment.dto.PaymentSummaryResponse;
import com.busgo.auth.dto.UserDetailResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('SYS_ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Admin")
public class AdminController {

    private final AdminService adminSvc;

    @GetMapping("/bookings")
    public ApiResponse<PagedResponse<BookingResponse>> listBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) BookingStatus status) {
        return ApiResponse.success(adminSvc.listBookings(page, size, status));
    }

    @GetMapping("/payments/summary")
    public ApiResponse<PaymentSummaryResponse> paymentSummary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ApiResponse.success(adminSvc.paymentSummary(from, to));
    }

    @PostMapping("/schedules/{id}/cancel")
    public ApiResponse<String> cancelSchedule(@PathVariable UUID id,
                                               @RequestParam String reason) {
        adminSvc.cancelSchedule(id, reason);
        return ApiResponse.success("Schedule cancelled and affected bookings notified");
    }

    @GetMapping("/users/{id}")
    public ApiResponse<UserDetailResponse> getUser(@PathVariable UUID id) {
        return ApiResponse.success(adminSvc.getUserDetail(id));
    }

    @PostMapping("/users/{id}/suspend")
    public ApiResponse<String> suspendUser(@PathVariable UUID id,
                                            @RequestParam String reason) {
        adminSvc.suspendUser(id, reason);
        return ApiResponse.success("User suspended");
    }
}
