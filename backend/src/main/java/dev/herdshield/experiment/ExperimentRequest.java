package dev.herdshield.experiment;

import dev.herdshield.cache.CacheStrategyType;
import dev.herdshield.origin.OriginMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class ExperimentRequest {

    @NotNull
    private CacheStrategyType strategy = CacheStrategyType.SINGLE_FLIGHT;
    @Positive
    private long key = 42;
    @Min(1) @Max(5_000)
    private int requests = 500;
    @Min(1) @Max(500)
    private int concurrency = 100;
    @Min(1) @Max(250)
    private int keyCount = 1;
    @Min(10) @Max(60_000)
    private long ttlMs = 1_000;
    @Min(0) @Max(60_000)
    private long staleTtlMs = 1_000;
    @Min(1) @Max(60_000)
    private long negativeTtlMs = 500;
    @Min(1) @Max(30_000)
    private long loadTimeoutMs = 5_000;
    @Min(0) @Max(30_000)
    private long jitterMs = 300;
    private long jitterSeed = 42;
    @NotNull
    private OriginMode originMode = OriginMode.CONTROLLED_LATENCY;
    @Min(0) @Max(5_000)
    private long originLatencyMs = 50;
    private boolean clearCacheBeforeRun = true;
    private boolean warmCache = false;
    private boolean waitForExpiry = false;
    private boolean scheduleAtExpiry = false;
    @Min(10) @Max(5_000)
    private long expirationBucketMs = 100;

    public CacheStrategyType getStrategy() { return strategy; }
    public void setStrategy(CacheStrategyType strategy) { this.strategy = strategy; }
    public long getKey() { return key; }
    public void setKey(long key) { this.key = key; }
    public int getRequests() { return requests; }
    public void setRequests(int requests) { this.requests = requests; }
    public int getConcurrency() { return concurrency; }
    public void setConcurrency(int concurrency) { this.concurrency = concurrency; }
    public int getKeyCount() { return keyCount; }
    public void setKeyCount(int keyCount) { this.keyCount = keyCount; }
    public long getTtlMs() { return ttlMs; }
    public void setTtlMs(long ttlMs) { this.ttlMs = ttlMs; }
    public long getStaleTtlMs() { return staleTtlMs; }
    public void setStaleTtlMs(long staleTtlMs) { this.staleTtlMs = staleTtlMs; }
    public long getNegativeTtlMs() { return negativeTtlMs; }
    public void setNegativeTtlMs(long negativeTtlMs) { this.negativeTtlMs = negativeTtlMs; }
    public long getLoadTimeoutMs() { return loadTimeoutMs; }
    public void setLoadTimeoutMs(long loadTimeoutMs) { this.loadTimeoutMs = loadTimeoutMs; }
    public long getJitterMs() { return jitterMs; }
    public void setJitterMs(long jitterMs) { this.jitterMs = jitterMs; }
    public long getJitterSeed() { return jitterSeed; }
    public void setJitterSeed(long jitterSeed) { this.jitterSeed = jitterSeed; }
    public OriginMode getOriginMode() { return originMode; }
    public void setOriginMode(OriginMode originMode) { this.originMode = originMode; }
    public long getOriginLatencyMs() { return originLatencyMs; }
    public void setOriginLatencyMs(long originLatencyMs) { this.originLatencyMs = originLatencyMs; }
    public boolean isClearCacheBeforeRun() { return clearCacheBeforeRun; }
    public void setClearCacheBeforeRun(boolean clearCacheBeforeRun) { this.clearCacheBeforeRun = clearCacheBeforeRun; }
    public boolean isWarmCache() { return warmCache; }
    public void setWarmCache(boolean warmCache) { this.warmCache = warmCache; }
    public boolean isWaitForExpiry() { return waitForExpiry; }
    public void setWaitForExpiry(boolean waitForExpiry) { this.waitForExpiry = waitForExpiry; }
    public boolean isScheduleAtExpiry() { return scheduleAtExpiry; }
    public void setScheduleAtExpiry(boolean scheduleAtExpiry) { this.scheduleAtExpiry = scheduleAtExpiry; }
    public long getExpirationBucketMs() { return expirationBucketMs; }
    public void setExpirationBucketMs(long expirationBucketMs) { this.expirationBucketMs = expirationBucketMs; }
}
