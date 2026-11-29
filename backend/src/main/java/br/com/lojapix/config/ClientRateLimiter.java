package br.com.lojapix.config;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

final class ClientRateLimiter {
    private static final long WINDOW_NANOS = Duration.ofMinutes(1).toNanos();

    private final int maxRequests;
    private final int maxClients;
    private final LongSupplier nanoTime;
    private final LinkedHashMap<String, Window> windows = new LinkedHashMap<>();

    ClientRateLimiter(int maxRequests, int maxClients, LongSupplier nanoTime) {
        if (maxRequests < 1 || maxClients < 1) {
            throw new IllegalArgumentException("Os limites de requisições e clientes devem ser positivos.");
        }
        this.maxRequests = maxRequests;
        this.maxClients = maxClients;
        this.nanoTime = nanoTime;
    }

    synchronized long retryAfterSeconds(String address) {
        long now = nanoTime.getAsLong();
        while (!windows.isEmpty() && now - windows.firstEntry().getValue().startedAt >= WINDOW_NANOS) {
            windows.pollFirstEntry();
        }
        var client = windows.get(address);
        if (client == null) {
            if (windows.size() == maxClients) {
                return retryAfter(now, windows.firstEntry().getValue());
            }
            windows.put(address, new Window(now));
            return 0;
        }
        if (client.requests == maxRequests) {
            return retryAfter(now, client);
        }
        client.requests++;
        return 0;
    }

    private static long retryAfter(long now, Window window) {
        long remaining = WINDOW_NANOS - (now - window.startedAt);
        return TimeUnit.NANOSECONDS.toSeconds(remaining - 1) + 1;
    }

    private static final class Window {
        private final long startedAt;
        private int requests = 1;

        Window(long startedAt) {
            this.startedAt = startedAt;
        }
    }
}
