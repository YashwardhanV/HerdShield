package dev.herdshield.cache;

import static org.junit.jupiter.api.Assertions.fail;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

final class StrategyTestSupport {

    static final CachePolicy POLICY = new CachePolicy(
            Duration.ofSeconds(5), Duration.ofSeconds(5), Duration.ofMillis(250),
            Duration.ofSeconds(2), Duration.ZERO, 42);

    private StrategyTestSupport() {
    }

    static void await(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                fail("Timed out waiting for test coordination latch");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            fail(exception);
        }
    }

    static void awaitAll(List<? extends Future<?>> futures) {
        futures.forEach(future -> {
            try {
                future.get(8, TimeUnit.SECONDS);
            } catch (Exception exception) {
                fail(exception);
            }
        });
    }
}
