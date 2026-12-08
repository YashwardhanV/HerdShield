package dev.herdshield.cache;

import static dev.herdshield.cache.StrategyTestSupport.POLICY;
import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.herdshield.cache.strategy.NaiveCacheAsideStrategy;
import dev.herdshield.metrics.MetricsCollector;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class InvalidationBehaviorTest {

    @Test
    void missingInvalidationServesOldDataAndExplicitInvalidationRestoresFreshness() {
        NaiveCacheAsideStrategy<Long, String> strategy =
                new NaiveCacheAsideStrategy<>(100, new MetricsCollector(), TimeSource.system());
        AtomicReference<String> origin = new AtomicReference<>("before-update");

        assertEquals("before-update", strategy.get(42L,
                key -> LoadResult.found(origin.get()), POLICY).value().orElseThrow());
        origin.set("after-update");
        assertEquals("before-update", strategy.get(42L,
                key -> LoadResult.found(origin.get()), POLICY).value().orElseThrow(),
                "without invalidation, a cache hit legitimately returns the old snapshot");

        strategy.invalidate(42L);
        assertEquals("after-update", strategy.get(42L,
                key -> LoadResult.found(origin.get()), POLICY).value().orElseThrow());
    }
}
