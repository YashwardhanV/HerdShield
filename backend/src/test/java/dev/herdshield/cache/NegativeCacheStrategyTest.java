package dev.herdshield.cache;

import static dev.herdshield.cache.StrategyTestSupport.POLICY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.herdshield.cache.strategy.NegativeCacheStrategy;
import dev.herdshield.metrics.MetricsCollector;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class NegativeCacheStrategyTest {

    @Test
    void repeatedMissingKeyUsesShortLivedTypedNegativeEntry() {
        MetricsCollector metrics = new MetricsCollector();
        NegativeCacheStrategy<Long, String> strategy =
                new NegativeCacheStrategy<>(100, metrics, TimeSource.system());
        AtomicInteger originLoads = new AtomicInteger();

        for (int index = 0; index < 100; index++) {
            LoadResult<String> result = strategy.get(999_999L, key -> {
                originLoads.incrementAndGet();
                return LoadResult.notFound();
            }, POLICY);
            assertFalse(result.isFound());
        }

        assertEquals(1, originLoads.get());
        assertEquals(99, metrics.snapshot().negativeCacheHits());
    }

    @Test
    void transientFailuresAreNeverStoredAsNotFound() {
        NegativeCacheStrategy<Long, String> strategy =
                new NegativeCacheStrategy<>(100, new MetricsCollector(), TimeSource.system());
        AtomicInteger attempts = new AtomicInteger();

        for (int index = 0; index < 2; index++) {
            assertThrows(IllegalStateException.class, () -> strategy.get(8L, key -> {
                attempts.incrementAndGet();
                throw new IllegalStateException("database unavailable");
            }, POLICY));
        }
        assertEquals(2, attempts.get());
    }
}
