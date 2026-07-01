package com.busgo.notification.domain;

import lombok.Builder;
import lombok.Data;
import java.util.UUID;

@Data
@Builder
public class BookingConfirmedNotification {
    private UUID bookingId;
    private String reference;
    private String userEmail;
    private String userPhone;
    private String passengerName;
    private String routeInfo;
}
