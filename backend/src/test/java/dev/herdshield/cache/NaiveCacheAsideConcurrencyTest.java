package dev.herdshield.cache;

import static dev.herdshield.cache.StrategyTestSupport.POLICY;
import static dev.herdshield.cache.StrategyTestSupport.await;
import static dev.herdshield.cache.StrategyTestSupport.awaitAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.herdshield.cache.strategy.NaiveCacheAsideStrategy;
import dev.herdshield.metrics.MetricsCollector;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class NaiveCacheAsideConcurrencyTest {

    @Test
    void sameKeyColdMissesReachTheOriginManyTimes() {
        int callers = 100;
        MetricsCollector metrics = new MetricsCollector();
        NaiveCacheAsideStrategy<Long, String> strategy =
                new NaiveCacheAsideStrategy<>(1_000, metrics, TimeSource.system());
        AtomicInteger originLoads = new AtomicInteger();
        CountDownLatch allLoadersEntered = new CountDownLatch(callers);
        ExecutorService pool = Executors.newFixedThreadPool(callers);
        List<Future<?>> futures = new ArrayList<>();

        try {
            for (int index = 0; index < callers; index++) {
                futures.add(pool.submit(() -> strategy.get(42L, key -> {
                    originLoads.incrementAndGet();
                    allLoadersEntered.countDown();
                    await(allLoadersEntered);
                    return LoadResult.found("value");
                }, POLICY)));
            }
            awaitAll(futures);
        } finally {
            pool.shutdownNow();
        }

        assertEquals(callers, originLoads.get(), "the baseline intentionally exposes the stampede");
        assertEquals(callers, metrics.snapshot().cacheMisses());
    }
}
