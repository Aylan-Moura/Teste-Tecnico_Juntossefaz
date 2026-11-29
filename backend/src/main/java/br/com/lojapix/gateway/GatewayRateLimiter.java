package br.com.lojapix.gateway;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.LongSupplier;

final class GatewayRateLimiter {
    private static final int MAX_REQUESTS = 120;
    private static final long WINDOW_NANOS = Duration.ofMinutes(1).toNanos();

    private final LongSupplier nanoTime;
    private final Deque<Long> attempts = new ArrayDeque<>();

    GatewayRateLimiter(LongSupplier nanoTime) {
        this.nanoTime = nanoTime;
    }

    synchronized void acquire() {
        long now = nanoTime.getAsLong();
        while (!attempts.isEmpty() && now - attempts.getFirst() >= WINDOW_NANOS) {
            attempts.removeFirst();
        }
        if (attempts.size() >= MAX_REQUESTS) {
            throw new GatewayException(GatewayException.Reason.RATE_LIMITED);
        }
        attempts.addLast(now);
    }
}
