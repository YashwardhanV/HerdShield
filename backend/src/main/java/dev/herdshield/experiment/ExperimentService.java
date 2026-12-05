package dev.herdshield.experiment;

import dev.herdshield.cache.CachePolicy;
import dev.herdshield.cache.CachePolicyFactory;
import dev.herdshield.cache.CacheStrategy;
import dev.herdshield.cache.CacheStrategyRegistry;
import dev.herdshield.metrics.LatencySummary;
import dev.herdshield.metrics.MetricsCollector;
import dev.herdshield.metrics.MetricsSnapshot;
import dev.herdshield.origin.OriginLoadTracker;
import dev.herdshield.origin.OriginOptions;
import dev.herdshield.product.ProductNotFoundException;
import dev.herdshield.product.ProductResponse;
import dev.herdshield.product.ProductService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import org.springframework.stereotype.Service;

@Service
public class ExperimentService {

    private static final long EXPIRY_MARGIN_MS = 15;

    private final ProductService products;
    private final CacheStrategyRegistry strategies;
    private final CachePolicyFactory policies;
    private final MetricsCollector metrics;
    private final OriginLoadTracker originLoads;

    public ExperimentService(
            ProductService products,
            CacheStrategyRegistry strategies,
            CachePolicyFactory policies,
            MetricsCollector metrics,
            OriginLoadTracker originLoads) {
        this.products = products;
        this.strategies = strategies;
        this.policies = policies;
        this.metrics = metrics;
        this.originLoads = originLoads;
    }

    public ExperimentResult run(ExperimentRequest request) {
        validateCrossFields(request);
        CachePolicy policy = policies.create(
                request.getTtlMs(), request.getStaleTtlMs(), request.getNegativeTtlMs(),
                request.getLoadTimeoutMs(), request.getJitterMs(), request.getJitterSeed());
        CacheStrategy<Long, ProductResponse> strategy = strategies.get(request.getStrategy());
        OriginOptions originOptions = new OriginOptions(request.getOriginMode(), request.getOriginLatencyMs());

        if (request.isClearCacheBeforeRun()) {
            strategy.clear();
        }
        if (request.isWarmCache() || request.isScheduleAtExpiry()) {
            warmKeys(request, policy, originOptions);
        }
        if (request.isWaitForExpiry() && !request.isScheduleAtExpiry()) {
            long longestTtl = request.getTtlMs() + request.getJitterMs() + EXPIRY_MARGIN_MS;
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(longestTtl));
        }

        MetricsSnapshot before = metrics.snapshot();
        long originCursor = originLoads.cursor();
        long runStarted = System.nanoTime();
        List<Long> latencies = Collections.synchronizedList(new ArrayList<>(request.getRequests()));
        AtomicLong errors = new AtomicLong();
        AtomicLong notFound = new AtomicLong();
        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService workers = Executors.newFixedThreadPool(
                request.getConcurrency(), Thread.ofPlatform().name("experiment-worker-", 0).factory());
        List<Future<?>> futures = new ArrayList<>(request.getRequests());

        try {
            for (int index = 0; index < request.getRequests(); index++) {
                long key = request.getKey() + (index % request.getKeyCount());
                futures.add(workers.submit(() -> runOne(
                        key, request, policy, strategy, originOptions, startGate, runStarted,
                        latencies, errors, notFound)));
            }
            startGate.countDown();
            long timeoutSeconds = Math.max(30,
                    TimeUnit.MILLISECONDS.toSeconds(request.getLoadTimeoutMs()
                            + request.getTtlMs() + request.getJitterMs()) + 10);
            for (Future<?> future : futures) {
                future.get(timeoutSeconds, TimeUnit.SECONDS);
            }
        } catch (Exception exception) {
            futures.forEach(future -> future.cancel(true));
            throw new IllegalStateException("Experiment did not complete within its safety bound", exception);
        } finally {
            workers.shutdownNow();
        }

        long wallClockMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - runStarted);
        MetricsSnapshot after = metrics.snapshot();
        LatencySummary latency = LatencySummary.fromNanos(latencies);
        List<Long> timestamps = originLoads.timestampsSince(originCursor);
        int peak = peakPerBucket(timestamps, request.getExpirationBucketMs());
        int peakPerSecond = peakPerBucket(timestamps, 1_000);

        return new ExperimentResult(
                UUID.randomUUID().toString(), request.getStrategy(), request.getKey(), request.getKeyCount(),
                request.getRequests(), request.getConcurrency(), request.getOriginMode(),
                request.getOriginLatencyMs(), request.getTtlMs(), request.getJitterMs(),
                delta(after.cacheHits(), before.cacheHits()),
                delta(after.cacheMisses(), before.cacheMisses()),
                delta(after.originLoads(), before.originLoads()),
                delta(after.coalescedRequests(), before.coalescedRequests()),
                delta(after.staleResponses(), before.staleResponses()),
                delta(after.backgroundRefreshes(), before.backgroundRefreshes()),
                delta(after.refreshFailures(), before.refreshFailures()),
                delta(after.negativeCacheHits(), before.negativeCacheHits()),
                errors.get(), notFound.get(), latency.p50Ms(), latency.p95Ms(), latency.p99Ms(),
                wallClockMs, request.getExpirationBucketMs(), peak,
                peakPerSecond,
                expirationDistribution(request, policy, strategy), Instant.now());
    }

    private void runOne(
            long key,
            ExperimentRequest request,
            CachePolicy policy,
            CacheStrategy<Long, ProductResponse> strategy,
            OriginOptions originOptions,
            CountDownLatch startGate,
            long runStarted,
            List<Long> latencies,
            AtomicLong errors,
            AtomicLong notFound) {
        try {
            startGate.await();
            if (request.isScheduleAtExpiry()) {
                long delayMs = strategy.effectiveTtlMillis(key, policy) + EXPIRY_MARGIN_MS;
                waitUntil(runStarted + TimeUnit.MILLISECONDS.toNanos(delayMs));
            }
            long started = System.nanoTime();
            try {
                products.getProduct(key, request.getStrategy(), policy, originOptions);
            } catch (ProductNotFoundException expected) {
                notFound.incrementAndGet();
            } catch (RuntimeException failure) {
                errors.incrementAndGet();
            } finally {
                latencies.add(System.nanoTime() - started);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            errors.incrementAndGet();
        }
    }

    private void warmKeys(ExperimentRequest request, CachePolicy policy, OriginOptions options) {
        for (int offset = 0; offset < request.getKeyCount(); offset++) {
            try {
                products.getProduct(request.getKey() + offset, request.getStrategy(), policy, options);
            } catch (ProductNotFoundException ignored) {
                // Missing keys are a valid warm-up result for negative-cache experiments.
            }
        }
    }

    private Map<Long, Integer> expirationDistribution(
            ExperimentRequest request,
            CachePolicy policy,
            CacheStrategy<Long, ProductResponse> strategy) {
        TreeMap<Long, Integer> buckets = new TreeMap<>();
        for (int offset = 0; offset < request.getKeyCount(); offset++) {
            long ttl = strategy.effectiveTtlMillis(request.getKey() + offset, policy);
            long bucket = (ttl / request.getExpirationBucketMs()) * request.getExpirationBucketMs();
            buckets.merge(bucket, 1, Integer::sum);
        }
        return Collections.unmodifiableMap(buckets);
    }

    private int peakPerBucket(List<Long> timestamps, long bucketMs) {
        if (timestamps.isEmpty()) {
            return 0;
        }
        long first = timestamps.stream().mapToLong(Long::longValue).min().orElseThrow();
        Map<Long, Integer> buckets = new TreeMap<>();
        long bucketNanos = TimeUnit.MILLISECONDS.toNanos(bucketMs);
        timestamps.forEach(timestamp -> buckets.merge((timestamp - first) / bucketNanos, 1, Integer::sum));
        return buckets.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    private void waitUntil(long deadlineNanos) {
        while (true) {
            long remaining = deadlineNanos - System.nanoTime();
            if (remaining <= 0) {
                return;
            }
            LockSupport.parkNanos(remaining);
            if (Thread.currentThread().isInterrupted()) {
                return;
            }
        }
    }

    private void validateCrossFields(ExperimentRequest request) {
        if (request.getConcurrency() > request.getRequests()) {
            throw new IllegalArgumentException("concurrency must not exceed requests");
        }
        if (request.getKey() + request.getKeyCount() - 1 > 1_000_000) {
            throw new IllegalArgumentException("key range is too large for a controlled experiment");
        }
        if (request.isScheduleAtExpiry() && request.getKeyCount() == 1) {
            throw new IllegalArgumentException("scheduleAtExpiry requires keyCount greater than 1");
        }
        if (request.isWaitForExpiry() && !request.isWarmCache()) {
            throw new IllegalArgumentException("waitForExpiry requires warmCache");
        }
    }

    private long delta(long after, long before) {
        return Math.max(0, after - before);
    }
}
