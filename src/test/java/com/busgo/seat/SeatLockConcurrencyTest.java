package com.busgo.seat;

import com.busgo.booking.repository.BookingRepository;
import com.busgo.seat.domain.Seat;
import com.busgo.seat.domain.SeatStatus;
import com.busgo.seat.repository.SeatRepository;
import com.busgo.seat.service.SeatLockService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Testcontainers
class SeatLockConcurrencyTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
        .withExposedPorts(6379);

    @Autowired SeatLockService    seatLockSvc;
    @Autowired SeatRepository     seatRepo;
    @Autowired BookingRepository  bookingRepo;

    @Test
    @DisplayName("Only ONE seat lock succeeds when 200 concurrent users attempt same seat")
    void only_one_lock_succeeds_under_heavy_concurrency() throws Exception {
        UUID scheduleId = UUID.randomUUID(); // Mocked
        String seatNumber = "A1";

        int threads = 200;
        CountDownLatch start    = new CountDownLatch(1);
        CountDownLatch done     = new CountDownLatch(threads);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger failures  = new AtomicInteger(0);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int i = 0; i < threads; i++) {
            UUID userId = UUID.randomUUID();
            pool.submit(() -> {
                try {
                    start.await();
                    boolean locked = seatLockSvc.lockSeats(scheduleId,
                        List.of(seatNumber), userId);
                    if (locked) successes.incrementAndGet();
                    else        failures.incrementAndGet();
                } catch (Exception e) {
                    failures.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }

        start.countDown();
        assertTrue(done.await(30, TimeUnit.SECONDS));

        assertThat(successes.get()).isEqualTo(1);
        assertThat(failures.get()).isEqualTo(threads - 1);
    }
}
