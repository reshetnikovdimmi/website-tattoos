package ru.tattoo.maxsim.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window limiter for one application instance.
 * Move the counters to Redis before running more than one instance.
 */
@Service
public class RateLimitService {

    private record Window(Deque<Instant> attempts) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public boolean tryAcquire(String key, int maxAttempts, Duration window) {
        String safeKey = key == null || key.isBlank() ? "unknown" : key;
        Instant now = Instant.now();
        Instant threshold = now.minus(window);
        Deque<Instant> attempts = windows
                .computeIfAbsent(safeKey, ignored -> new Window(new ArrayDeque<>()))
                .attempts();

        synchronized (attempts) {
            while (!attempts.isEmpty() && attempts.peekFirst().isBefore(threshold)) {
                attempts.removeFirst();
            }
            if (attempts.size() >= maxAttempts) {
                return false;
            }
            attempts.addLast(now);
            return true;
        }
    }

    public void reset(String key) {
        if (key != null) {
            windows.remove(key);
        }
    }
}
