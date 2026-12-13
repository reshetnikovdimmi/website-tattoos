package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitServiceTest {

    private final RateLimitService service = new RateLimitService();

    @Test
    void blocksAfterTheConfiguredLimitAndResets() {
        String key = "login:127.0.0.1|alice";
        Duration window = Duration.ofMinutes(1);

        assertThat(service.tryAcquire(key, 2, window)).isTrue();
        assertThat(service.tryAcquire(key, 2, window)).isTrue();
        assertThat(service.tryAcquire(key, 2, window)).isFalse();

        service.reset(key);

        assertThat(service.tryAcquire(key, 2, window)).isTrue();
    }

    @Test
    void differentKeysHaveIndependentWindows() {
        Duration window = Duration.ofMinutes(1);

        assertThat(service.tryAcquire("a", 1, window)).isTrue();
        assertThat(service.tryAcquire("b", 1, window)).isTrue();
        assertThat(service.tryAcquire("a", 1, window)).isFalse();
    }
}
