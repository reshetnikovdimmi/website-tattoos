package ru.tattoo.maxsim.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ограничение частоты сообщений чата: не более 20 сообщений за 10 минут на пользователя.
 * Для одного инстанса приложения; при горизонтальном масштабировании
 * счётчик нужно вынести в Redis.
 */
@Service
public class ChatRateLimitService {

    private static final int MAX_MESSAGES = 20;
    private static final Duration WINDOW = Duration.ofMinutes(10);

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

    public boolean tryAcquire(String key) {
        String safeKey = key == null || key.isBlank() ? "unknown" : key;
        Instant now = Instant.now();
        Instant threshold = now.minus(WINDOW);

        Deque<Instant> timestamps = attempts.computeIfAbsent(safeKey, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(threshold)) {
                timestamps.removeFirst();
            }
            if (timestamps.size() >= MAX_MESSAGES) {
                return false;
            }
            timestamps.addLast(now);
            return true;
        }
    }
}
