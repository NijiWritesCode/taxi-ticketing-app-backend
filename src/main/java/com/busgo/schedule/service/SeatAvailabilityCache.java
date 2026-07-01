package com.busgo.schedule.service;

import com.busgo.schedule.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SeatAvailabilityCache {

    private final StringRedisTemplate redis;
    private final ScheduleRepository scheduleRepo;

    public int getAvailableCount(UUID scheduleId) {
        String key = "schedule_avail:" + scheduleId;
        String val = redis.opsForValue().get(key);
        if (val != null) {
            return Integer.parseInt(val);
        }
        
        int dbCount = scheduleRepo.findById(scheduleId).map(s -> s.getAvailableSeats()).orElse(0);
        redis.opsForValue().set(key, String.valueOf(dbCount), Duration.ofMinutes(15));
        return dbCount;
    }

    public void invalidate(UUID scheduleId) {
        redis.delete("schedule_avail:" + scheduleId);
    }
}
