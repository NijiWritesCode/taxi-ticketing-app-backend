package com.busgo.admin.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminService {
    
    public com.busgo.common.response.PagedResponse<com.busgo.booking.dto.BookingResponse> listBookings(int page, int size, com.busgo.booking.domain.BookingStatus status) {
        return new com.busgo.common.response.PagedResponse<>();
    }

    public com.busgo.payment.dto.PaymentSummaryResponse paymentSummary(java.time.LocalDate from, java.time.LocalDate to) {
        return new com.busgo.payment.dto.PaymentSummaryResponse(null, null, 0L, null);
    }

    public void cancelSchedule(java.util.UUID scheduleId, String reason) {
    }

    public com.busgo.auth.dto.UserDetailResponse getUserDetail(java.util.UUID userId) {
        return null;
    }

    public void suspendUser(java.util.UUID userId, String reason) {
    }
}
