package dev.herdshield.cache;

import static dev.herdshield.cache.StrategyTestSupport.await;
import static dev.herdshield.cache.StrategyTestSupport.awaitAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.herdshield.cache.strategy.StaleWhileRevalidateStrategy;
import dev.herdshield.metrics.MetricsCollector;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class StaleWhileRevalidateConcurrencyTest {

    @Test
    void staleCallersReturnImmediatelyAndElectOneRefresh() {
        MutableTimeSource time = new MutableTimeSource();
        MetricsCollector metrics = new MetricsCollector();
        ExecutorService loaderPool = Executors.newFixedThreadPool(4);
        ExecutorService callers = Executors.newFixedThreadPool(100);
        StaleWhileRevalidateStrategy<Long, String> strategy =
                new StaleWhileRevalidateStrategy<>(100, metrics, time, loaderPool);
        CachePolicy policy = new CachePolicy(
                Duration.ofMillis(100), Duration.ofSeconds(2), Duration.ofMillis(100),
                Duration.ofSeconds(2), Duration.ZERO, 42);
        AtomicInteger originLoads = new AtomicInteger();

        try {
            LoadResult<String> initial = strategy.get(42L, key -> {
                originLoads.incrementAndGet();
                return LoadResult.found("v1");
            }, policy);
            assertEquals("v1", initial.value().orElseThrow());
            time.advance(Duration.ofMillis(150));

            CountDownLatch refreshStarted = new CountDownLatch(1);
            CountDownLatch releaseRefresh = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();
            for (int index = 0; index < 100; index++) {
                futures.add(callers.submit(() -> {
                    LoadResult<String> result = strategy.get(42L, key -> {
                        originLoads.incrementAndGet();
                        refreshStarted.countDown();
                        await(releaseRefresh);
                        return LoadResult.found("v2");
                    }, policy);
                    assertEquals("v1", result.value().orElseThrow());
                }));
            }
            await(refreshStarted);
            awaitAll(futures);
            assertEquals(2, originLoads.get());
            assertEquals(100, metrics.snapshot().staleResponses());
            assertEquals(1, metrics.snapshot().backgroundRefreshes());
            releaseRefresh.countDown();
            waitForRefresh(strategy);
            assertEquals("v2", strategy.get(42L, key -> LoadResult.found("unexpected"), policy)
                    .value().orElseThrow());
        } finally {
            callers.shutdownNow();
            loaderPool.shutdownNow();
        }
    }

    @Test
    void failedRefreshKeepsStaleValueUntilHardExpiry() {
        MutableTimeSource time = new MutableTimeSource();
        MetricsCollector metrics = new MetricsCollector();
        ExecutorService loaderPool = Executors.newSingleThreadExecutor();
        StaleWhileRevalidateStrategy<Long, String> strategy =
                new StaleWhileRevalidateStrategy<>(100, metrics, time, loaderPool);
        CachePolicy policy = new CachePolicy(
                Duration.ofMillis(100), Duration.ofSeconds(1), Duration.ofMillis(100),
                Duration.ofSeconds(1), Duration.ZERO, 42);
        try {
            strategy.get(1L, key -> LoadResult.found("last-known"), policy);
            time.advance(Duration.ofMillis(150));
            assertEquals("last-known", strategy.get(1L, key -> {
                throw new IllegalStateException("origin down");
            }, policy).value().orElseThrow());
            waitForRefresh(strategy);
            assertEquals(1, metrics.snapshot().refreshFailures());
            assertEquals("STALE", strategy.inspect().getFirst().state());
        } finally {
            loaderPool.shutdownNow();
        }
    }

    private void waitForRefresh(StaleWhileRevalidateStrategy<Long, String> strategy) {
        long deadline = System.nanoTime() + Duration.ofSeconds(3).toNanos();
        while (strategy.inFlightCount() > 0 && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
        assertTrue(strategy.inFlightCount() == 0, "refresh should clean up its in-flight entry");
    }
}
