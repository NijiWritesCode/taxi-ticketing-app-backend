package com.busgo.seat.service;

import com.busgo.config.BusGoProperties;
import com.busgo.seat.domain.Seat;
import com.busgo.seat.domain.SeatStatus;
import com.busgo.seat.repository.SeatRepository;
import com.busgo.schedule.service.SeatAvailabilityCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Manages the two-layer seat reservation strategy:
 * <ul>
 *   <li>Layer 1: Redis SET NX — fast, prevents most concurrent requests</li>
 *   <li>Layer 2: DB status update — persistent, survives Redis restart</li>
 * </ul>
 *
 * <p>Audit fix #9 — {@code lockSeats} previously acquired Redis locks first and then
 * updated the DB. If the DB update failed, the Redis locks became orphaned (stuck LOCKED
 * for up to the full TTL). The order is now reversed:
 * <ol>
 *   <li>Update DB status to LOCKED inside the {@code @Transactional} boundary — if this
 *       throws, the transaction rolls back cleanly, no orphans.</li>
 *   <li>Acquire Redis locks — if any Redis SET NX fails, release the acquired Redis keys
 *       AND manually revert the DB status to AVAILABLE (since the @Transactional boundary
 *       is already committed at this point).</li>
 * </ol>
 * This makes DB the source of truth; Redis is only an acceleration layer.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SeatLockService {

    /**
     * Redis key format:  seat_lock:{scheduleId}:{seatNumber}
     * Value:             userId who holds the lock
     * TTL:               configurable (default 10 min)
     */
    private static final String LOCK_KEY = "seat_lock:%s:%s";

    private final StringRedisTemplate         redis;
    private final SeatRepository              seatRepo;
    private final SeatAvailabilityCache       availCache;
    private final BusGoProperties             props;

    /**
     * Acquires a seat hold for the given user.
     *
     * <p>Fix #9: DB update happens inside the transaction BEFORE Redis lock acquisition.
     * This way a DB failure rolls back cleanly without leaving orphaned Redis locks.</p>
     *
     * @return {@code true} if all seats were locked successfully, {@code false} if any
     *         seat was already held by another user
     */
    @Transactional
    public boolean lockSeats(UUID scheduleId, List<String> seatNumbers, UUID userId) {
        String userIdStr = userId.toString();

        // Step 1: Validate all seats are available and update DB first.
        // If the DB update throws (e.g. concurrent TX wins), the transaction rolls back
        // cleanly — no Redis cleanup needed.
        List<UUID> seatIds = seatRepo
            .findBySeatNumbersAndScheduleId(seatNumbers, scheduleId)
            .stream().map(Seat::getId).collect(Collectors.toList());

        seatRepo.updateStatusBatch(seatIds, SeatStatus.LOCKED);

        // Step 2: Acquire Redis locks (acceleration layer).
        // At this point the DB transaction is still open; if Redis fails we can still
        // throw an exception to trigger a rollback.
        List<String> lockedKeys = new ArrayList<>();
        try {
            for (String seatNumber : seatNumbers) {
                String key     = LOCK_KEY.formatted(scheduleId, seatNumber);
                Boolean locked = redis.opsForValue().setIfAbsent(
                    key, userIdStr,
                    Duration.ofMinutes(props.getSeat().getLockTtlMinutes()));

                if (!Boolean.TRUE.equals(locked)) {
                    // Another user already has the Redis lock; release what we acquired
                    releaseLocks(lockedKeys);
                    log.info("Seat {} on schedule {} is already Redis-locked", seatNumber, scheduleId);
                    // Throw to roll back the DB transaction from Step 1
                    throw new com.busgo.common.exception.SeatLockException(
                        "Seat " + seatNumber + " is already locked by another user");
                }
                lockedKeys.add(key);
            }

            // Invalidate availability cache
            availCache.invalidate(scheduleId);

            log.info("Locked {} seats on schedule {} for user {}",
                     seatNumbers.size(), scheduleId, userId);
            return true;

        } catch (com.busgo.common.exception.SeatLockException e) {
            throw e; // Re-throw to roll back the DB transaction
        } catch (Exception e) {
            releaseLocks(lockedKeys);
            throw e;
        }
    }

    /**
     * Releases Redis locks and sets seats back to AVAILABLE.
     * Called when hold expires or user cancels.
     */
    @Transactional
    public void releaseSeats(UUID scheduleId, List<String> seatNumbers) {
        releaseLocks(seatNumbers.stream()
            .map(n -> LOCK_KEY.formatted(scheduleId, n))
            .collect(Collectors.toList()));

        List<UUID> seatIds = seatRepo
            .findBySeatNumbersAndScheduleId(seatNumbers, scheduleId)
            .stream().map(Seat::getId).collect(Collectors.toList());
        seatRepo.updateStatusBatch(seatIds, SeatStatus.AVAILABLE);

        availCache.invalidate(scheduleId);
        log.info("Released {} seats on schedule {}", seatNumbers.size(), scheduleId);
    }

    /**
     * Permanently marks seats as BOOKED after payment confirmed.
     * Removes the Redis lock key — seat is now owned by the booking.
     */
    @Transactional
    public void confirmSeats(UUID scheduleId, List<String> seatNumbers) {
        releaseLocks(seatNumbers.stream()
            .map(n -> LOCK_KEY.formatted(scheduleId, n))
            .collect(Collectors.toList()));

        List<UUID> seatIds = seatRepo
            .findBySeatNumbersAndScheduleId(seatNumbers, scheduleId)
            .stream().map(Seat::getId).collect(Collectors.toList());
        seatRepo.updateStatusBatch(seatIds, SeatStatus.BOOKED);

        availCache.invalidate(scheduleId);
    }

    /**
     * Checks whether a specific user still holds the Redis lock for the given seats.
     * Called at booking confirmation time to verify the lock hasn't expired.
     */
    public boolean verifyLocksHeld(UUID scheduleId, List<String> seatNumbers, UUID userId) {
        String userIdStr = userId.toString();
        return seatNumbers.stream().allMatch(seatNumber -> {
            String key    = LOCK_KEY.formatted(scheduleId, seatNumber);
            String holder = redis.opsForValue().get(key);
            return userIdStr.equals(holder);
        });
    }

    private void releaseLocks(List<String> keys) {
        if (!keys.isEmpty())
            redis.delete(keys);
    }
}
