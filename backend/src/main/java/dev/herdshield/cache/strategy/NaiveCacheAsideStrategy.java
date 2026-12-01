package dev.herdshield.cache.strategy;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.herdshield.cache.CacheEntryView;
import dev.herdshield.cache.CacheLoader;
import dev.herdshield.cache.CachePolicy;
import dev.herdshield.cache.CacheStrategy;
import dev.herdshield.cache.CacheStrategyType;
import dev.herdshield.cache.LoadResult;
import dev.herdshield.cache.TimeSource;
import dev.herdshield.cache.TimedEntry;
import dev.herdshield.metrics.MetricsCollector;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class NaiveCacheAsideStrategy<K, V> implements CacheStrategy<K, V> {

    private final Cache<K, TimedEntry<V>> cache;
    private final MetricsCollector metrics;
    private final TimeSource timeSource;

    public NaiveCacheAsideStrategy(long maximumSize, MetricsCollector metrics, TimeSource timeSource) {
        this.cache = Caffeine.newBuilder().maximumSize(maximumSize).build();
        this.metrics = metrics;
        this.timeSource = timeSource;
    }

    @Override
    public CacheStrategyType type() {
        return CacheStrategyType.NAIVE_CACHE_ASIDE;
    }

    @Override
    public LoadResult<V> get(K key, CacheLoader<K, V> loader, CachePolicy policy) {
        long now = timeSource.nanoTime();
        TimedEntry<V> entry = cache.getIfPresent(key);
        if (entry != null && entry.isFresh(now)) {
            metrics.cacheHit();
            return entry.result();
        }
        if (entry != null) {
            cache.invalidate(key);
        }
        metrics.cacheMiss();
        LoadResult<V> loaded = loader.load(key);
        if (loaded.isFound()) {
            long expiresAt = nowPlus(timeSource.nanoTime(), policy.ttl().toNanos());
            cache.put(key, new TimedEntry<>(loaded, expiresAt, expiresAt));
        }
        return loaded;
    }

    @Override
    public void invalidate(K key) {
        cache.invalidate(key);
    }

    @Override
    public void clear() {
        cache.invalidateAll();
    }

    @Override
    public List<CacheEntryView<K>> inspect() {
        long now = timeSource.nanoTime();
        return cache.asMap().entrySet().stream()
                .map(entry -> view(entry.getKey(), entry.getValue(), now))
                .toList();
    }

    @Override
    public int inFlightCount() {
        return 0;
    }

    private CacheEntryView<K> view(K key, TimedEntry<V> entry, long now) {
        long freshFor = Math.max(0, TimeUnit.NANOSECONDS.toMillis(entry.freshUntilNanos() - now));
        return new CacheEntryView<>(key, freshFor > 0 ? "FRESH" : "EXPIRED", false, freshFor, freshFor);
    }

    private static long nowPlus(long now, long durationNanos) {
        return Math.addExact(now, durationNanos);
    }
}
