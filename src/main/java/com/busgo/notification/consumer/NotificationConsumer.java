package com.busgo.notification.consumer;

import com.busgo.notification.domain.BookingConfirmedNotification;
import com.busgo.notification.service.EmailService;
import com.busgo.notification.service.SmsService;
import com.busgo.config.RabbitMQConfig;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationConsumer {

    private final SmsService   smsSvc;
    private final EmailService emailSvc;

    @RabbitListener(queues = RabbitMQConfig.BOOKING_QUEUE)
    @Bulkhead(name = "notifications")
    public void onBookingConfirmed(BookingConfirmedNotification event) {
        log.info("Processing booking confirmation notification for {}", event.getReference());
        try {
            smsSvc.send(event.getUserPhone(),
                "✅ Booking Confirmed! PNR: " + event.getReference() +
                " | " + event.getRouteInfo() +
                " | Download ticket: " + event.getBookingId());

            emailSvc.sendEmail(event.getUserEmail(), "Booking Confirmed", "Your booking is confirmed");

        } catch (Exception e) {
            log.error("Notification failed for booking {}: {}", event.getReference(), e.getMessage());
            // Message will be NACKed and sent to DLQ for manual inspection
            throw e;
        }
    }
}
