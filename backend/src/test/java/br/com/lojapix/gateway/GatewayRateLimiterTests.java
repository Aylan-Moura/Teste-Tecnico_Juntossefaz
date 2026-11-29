package br.com.lojapix.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class GatewayRateLimiterTests {
    @Test
    void rejectsThe121stAttemptAndReopensWhenTheWindowExpires() {
        var clock = new AtomicLong();
        var limiter = new GatewayRateLimiter(clock::get);
        for (int index = 0; index < 120; index++) {
            limiter.acquire();
        }

        clock.set(Duration.ofSeconds(59).toNanos());
        assertThatExceptionOfType(GatewayException.class).isThrownBy(limiter::acquire)
            .satisfies(failure -> assertThat(failure.reason()).isEqualTo(GatewayException.Reason.RATE_LIMITED));

        clock.set(Duration.ofMinutes(1).toNanos());
        limiter.acquire();
    }
}
