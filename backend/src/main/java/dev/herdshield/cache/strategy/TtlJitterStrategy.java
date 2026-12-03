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
import dev.herdshield.cache.TtlJitterCalculator;
import dev.herdshield.metrics.MetricsCollector;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class TtlJitterStrategy<K, V> implements CacheStrategy<K, V> {

    private final Cache<K, TimedEntry<V>> cache;
    private final MetricsCollector metrics;
    private final TimeSource timeSource;

    public TtlJitterStrategy(long maximumSize, MetricsCollector metrics, TimeSource timeSource) {
        this.cache = Caffeine.newBuilder().maximumSize(maximumSize).build();
        this.metrics = metrics;
        this.timeSource = timeSource;
    }

    @Override
    public CacheStrategyType type() {
        return CacheStrategyType.TTL_JITTER;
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
            long ttlNanos = TimeUnit.MILLISECONDS.toNanos(effectiveTtlMillis(key, policy));
            long deadline = Math.addExact(timeSource.nanoTime(), ttlNanos);
            cache.put(key, new TimedEntry<>(loaded, deadline, deadline));
        }
        return loaded;
    }

    @Override
    public long effectiveTtlMillis(K key, CachePolicy policy) {
        return TtlJitterCalculator.effectiveTtlMillis(
                key, policy.ttl().toMillis(), policy.jitter().toMillis(), policy.jitterSeed());
    }

    @Override
    public void invalidate(K key) { cache.invalidate(key); }

    @Override
    public void clear() { cache.invalidateAll(); }

    @Override
    public List<CacheEntryView<K>> inspect() {
        long now = timeSource.nanoTime();
        return cache.asMap().entrySet().stream().map(item -> {
            long remaining = Math.max(0, TimeUnit.NANOSECONDS.toMillis(item.getValue().freshUntilNanos() - now));
            return new CacheEntryView<>(item.getKey(), remaining > 0 ? "FRESH" : "EXPIRED",
                    false, remaining, remaining);
        }).toList();
    }

    @Override
    public int inFlightCount() { return 0; }
}
