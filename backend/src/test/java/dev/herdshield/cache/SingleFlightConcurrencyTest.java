package dev.herdshield.cache;

import static dev.herdshield.cache.StrategyTestSupport.POLICY;
import static dev.herdshield.cache.StrategyTestSupport.await;
import static dev.herdshield.cache.StrategyTestSupport.awaitAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.herdshield.cache.strategy.SingleFlightStrategy;
import dev.herdshield.metrics.MetricsCollector;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SingleFlightConcurrencyTest {

    private ExecutorService loaderPool;
    private ExecutorService callers;
    private MetricsCollector metrics;
    private SingleFlightStrategy<Long, String> strategy;

    @BeforeEach
    void setUp() {
        loaderPool = Executors.newFixedThreadPool(4);
        callers = Executors.newFixedThreadPool(100);
        metrics = new MetricsCollector();
        strategy = new SingleFlightStrategy<>(1_000, metrics, TimeSource.system(), loaderPool);
    }

    @AfterEach
    void tearDown() {
        callers.shutdownNow();
        loaderPool.shutdownNow();
    }

    @Test
    void oneHundredSameKeyMissesShareOneOriginLoad() {
        AtomicInteger originLoads = new AtomicInteger();
        CountDownLatch loaderStarted = new CountDownLatch(1);
        CountDownLatch releaseLoader = new CountDownLatch(1);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int index = 0; index < 100; index++) {
            futures.add(callers.submit(() -> {
                await(startGate);
                return strategy.get(42L, key -> {
                    originLoads.incrementAndGet();
                    loaderStarted.countDown();
                    await(releaseLoader);
                    return LoadResult.found("value");
                }, POLICY);
            }));
        }
        startGate.countDown();
        await(loaderStarted);
        awaitCoalescedFollowers(90);
        releaseLoader.countDown();
        awaitAll(futures);

        assertEquals(1, originLoads.get());
        assertEquals(0, strategy.inFlightCount());
        assertTrue(metrics.snapshot().coalescedRequests() >= 90);
    }

    @Test
    void loaderFailurePropagatesAndTheWindowIsRemoved() {
        AtomicInteger originLoads = new AtomicInteger();
        CountDownLatch loaderStarted = new CountDownLatch(1);
        CountDownLatch releaseFailure = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int index = 0; index < 20; index++) {
            futures.add(callers.submit(() -> assertThrows(IllegalStateException.class,
                    () -> strategy.get(7L, key -> {
                        originLoads.incrementAndGet();
                        loaderStarted.countDown();
                        await(releaseFailure);
                        throw new IllegalStateException("origin unavailable");
                    }, POLICY))));
        }
        await(loaderStarted);
        awaitCoalescedFollowers(19);
        releaseFailure.countDown();
        awaitAll(futures);

        assertEquals(1, originLoads.get());
        assertEquals(0, strategy.inFlightCount());
        assertEquals("recovered", strategy.get(7L, key -> {
            originLoads.incrementAndGet();
            return LoadResult.found("recovered");
        }, POLICY).value().orElseThrow());
        assertEquals(2, originLoads.get());
    }

    @Test
    void timeoutRemovesHungWindow() {
        CachePolicy shortTimeout = new CachePolicy(
                Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofMillis(100),
                Duration.ofMillis(50), Duration.ZERO, 42);
        CountDownLatch loaderStarted = new CountDownLatch(1);
        CountDownLatch releaseLoader = new CountDownLatch(1);

        assertThrows(CacheLoadTimeoutException.class, () -> strategy.get(9L, key -> {
            loaderStarted.countDown();
            await(releaseLoader);
            return LoadResult.found("late");
        }, shortTimeout));
        await(loaderStarted);
        long deadline = System.nanoTime() + Duration.ofSeconds(1).toNanos();
        while (strategy.inFlightCount() != 0 && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
        assertEquals(0, strategy.inFlightCount());
        releaseLoader.countDown();
    }

    @Test
    void differentKeysLoadInParallel() {
        AtomicInteger active = new AtomicInteger();
        AtomicInteger maximumActive = new AtomicInteger();
        CountDownLatch bothStarted = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);

        Future<?> first = callers.submit(() -> strategy.get(1L, key -> parallelLoader(
                key, active, maximumActive, bothStarted, release), POLICY));
        Future<?> second = callers.submit(() -> strategy.get(2L, key -> parallelLoader(
                key, active, maximumActive, bothStarted, release), POLICY));

        await(bothStarted);
        assertEquals(2, maximumActive.get());
        release.countDown();
        awaitAll(List.of(first, second));
    }

    @Test
    void invalidationDuringLoadPreventsOldValueFromBeingCached() {
        AtomicInteger originLoads = new AtomicInteger();
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Future<LoadResult<String>> first = callers.submit(() -> strategy.get(42L, key -> {
            originLoads.incrementAndGet();
            started.countDown();
            await(release);
            return LoadResult.found("old");
        }, POLICY));

        await(started);
        strategy.invalidate(42L);
        release.countDown();
        awaitAll(List.of(first));
        LoadResult<String> second = strategy.get(42L, key -> {
            originLoads.incrementAndGet();
            return LoadResult.found("new");
        }, POLICY);

        assertEquals("new", second.value().orElseThrow());
        assertEquals(2, originLoads.get());
    }

    private LoadResult<String> parallelLoader(
            long key,
            AtomicInteger active,
            AtomicInteger maximumActive,
            CountDownLatch bothStarted,
            CountDownLatch release) {
        int nowActive = active.incrementAndGet();
        maximumActive.accumulateAndGet(nowActive, Math::max);
        bothStarted.countDown();
        await(release);
        active.decrementAndGet();
        return LoadResult.found("value-" + key);
    }

    private void awaitCoalescedFollowers(long target) {
        long deadline = System.nanoTime() + Duration.ofSeconds(3).toNanos();
        while (metrics.snapshot().coalescedRequests() < target && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
        assertTrue(metrics.snapshot().coalescedRequests() >= target,
                "expected followers to join the active load window");
    }
}
