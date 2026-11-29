package br.com.lojapix.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class ClientRateLimiterTests {
    @Test
    void isolatesClientsAndReopensAtTheWindowBoundary() {
        var clock = new AtomicLong();
        var limiter = new ClientRateLimiter(2, 4, clock::get);

        assertThat(limiter.retryAfterSeconds("client-a")).isZero();
        assertThat(limiter.retryAfterSeconds("client-a")).isZero();
        assertThat(limiter.retryAfterSeconds("client-a")).isEqualTo(60);
        assertThat(limiter.retryAfterSeconds("client-b")).isZero();

        clock.set(Duration.ofMinutes(1).toNanos() - 1);
        assertThat(limiter.retryAfterSeconds("client-a")).isEqualTo(1);
        clock.incrementAndGet();
        assertThat(limiter.retryAfterSeconds("client-a")).isZero();
    }

    @Test
    void boundsNewClientsAndKeepsExistingQuotasWhenFull() {
        var clock = new AtomicLong();
        var limiter = new ClientRateLimiter(2, 1, clock::get);

        assertThat(limiter.retryAfterSeconds("existing")).isZero();
        assertThat(limiter.retryAfterSeconds("new")).isEqualTo(60);
        assertThat(limiter.retryAfterSeconds("existing")).isZero();
        assertThat(limiter.retryAfterSeconds("existing")).isEqualTo(60);

        clock.set(Duration.ofMinutes(1).toNanos());
        assertThat(limiter.retryAfterSeconds("new")).isZero();
    }
}
