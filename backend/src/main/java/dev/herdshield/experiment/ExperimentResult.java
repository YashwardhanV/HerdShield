package dev.herdshield.experiment;

import dev.herdshield.cache.CacheStrategyType;
import dev.herdshield.origin.OriginMode;
import java.time.Instant;
import java.util.Map;

public record ExperimentResult(
        String experimentId,
        CacheStrategyType strategy,
        long key,
        int keyCount,
        int totalRequests,
        int concurrency,
        OriginMode originMode,
        long originLatencyMs,
        long ttlMs,
        long jitterMs,
        long cacheHits,
        long cacheMisses,
        long originLoads,
        long coalescedRequests,
        long staleResponses,
        long backgroundRefreshes,
        long refreshFailures,
        long negativeCacheHits,
        long errors,
        long notFoundResponses,
        double p50Ms,
        double p95Ms,
        double p99Ms,
        long wallClockMs,
        long expirationBucketMs,
        int peakOriginLoadsPerBucket,
        int peakOriginQueriesPerSecond,
        Map<Long, Integer> expirationDistribution,
        Instant completedAt) {
}
