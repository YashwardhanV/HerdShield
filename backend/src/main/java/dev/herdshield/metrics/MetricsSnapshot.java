package dev.herdshield.metrics;

import java.time.Instant;

public record MetricsSnapshot(
        long totalRequests,
        long cacheHits,
        long cacheMisses,
        long originLoads,
        long coalescedRequests,
        long staleResponses,
        long backgroundRefreshes,
        long refreshFailures,
        long negativeCacheHits,
        long errors,
        double p50Ms,
        double p95Ms,
        double p99Ms,
        long latencySampleCount,
        Instant generatedAt) {
}
