package dev.herdshield.cache.strategy;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.herdshield.cache.CacheEntryView;
import dev.herdshield.cache.CacheLoader;
import dev.herdshield.cache.CachePolicy;
import dev.herdshield.cache.CacheStrategy;
import dev.herdshield.cache.CacheStrategyType;
import dev.herdshield.cache.FutureSupport;
import dev.herdshield.cache.GenerationTracker;
import dev.herdshield.cache.LoadResult;
import dev.herdshield.cache.TimeSource;
import dev.herdshield.cache.TimedEntry;
import dev.herdshield.metrics.MetricsCollector;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

public final class SingleFlightStrategy<K, V> implements CacheStrategy<K, V> {

    private final Cache<K, TimedEntry<V>> cache;
    private final ConcurrentHashMap<K, CompletableFuture<LoadResult<V>>> inFlight = new ConcurrentHashMap<>();
    private final GenerationTracker<K> generations;
    private final MetricsCollector metrics;
    private final TimeSource timeSource;
    private final Executor executor;

    public SingleFlightStrategy(
            long maximumSize, MetricsCollector metrics, TimeSource timeSource, Executor executor) {
        this.cache = Caffeine.newBuilder().maximumSize(maximumSize).build();
        this.generations = new GenerationTracker<>(maximumSize);
        this.metrics = metrics;
        this.timeSource = timeSource;
        this.executor = executor;
    }

    @Override
    public CacheStrategyType type() {
        return CacheStrategyType.SINGLE_FLIGHT;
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

        CompletableFuture<LoadResult<V>> candidate = new CompletableFuture<>();
        CompletableFuture<LoadResult<V>> existing = inFlight.putIfAbsent(key, candidate);
        if (existing != null) {
            metrics.coalescedRequest();
            return FutureSupport.join(key, existing);
        }

        GenerationTracker.Token generation = generations.capture(key);
        candidate.orTimeout(policy.loadTimeout().toMillis(), TimeUnit.MILLISECONDS)
                .whenComplete((ignored, failure) -> inFlight.remove(key, candidate));
        try {
            executor.execute(() -> loadAsLeader(key, loader, policy, candidate, generation));
        } catch (RejectedExecutionException exception) {
            candidate.completeExceptionally(exception);
        }
        return FutureSupport.join(key, candidate);
    }

    private void loadAsLeader(
            K key,
            CacheLoader<K, V> loader,
            CachePolicy policy,
            CompletableFuture<LoadResult<V>> promise,
            GenerationTracker.Token generation) {
        try {
            LoadResult<V> loaded = loader.load(key);
            if (loaded.isFound() && !promise.isDone() && generations.unchanged(key, generation)) {
                long now = timeSource.nanoTime();
                long deadline = Math.addExact(now, policy.ttl().toNanos());
                cache.put(key, new TimedEntry<>(loaded, deadline, deadline));
                if (!generations.unchanged(key, generation) || promise.isCompletedExceptionally()) {
                    cache.invalidate(key);
                }
            }
            promise.complete(loaded);
        } catch (Throwable failure) {
            promise.completeExceptionally(failure);
        }
    }

    @Override
    public void invalidate(K key) {
        generations.advance(key);
        cache.invalidate(key);
        inFlight.remove(key);
    }

    @Override
    public void clear() {
        generations.clear();
        cache.invalidateAll();
        inFlight.clear();
    }

    @Override
    public List<CacheEntryView<K>> inspect() {
        long now = timeSource.nanoTime();
        return cache.asMap().entrySet().stream().map(entry -> {
            long remaining = Math.max(0, TimeUnit.NANOSECONDS.toMillis(entry.getValue().freshUntilNanos() - now));
            return new CacheEntryView<>(entry.getKey(), remaining > 0 ? "FRESH" : "EXPIRED",
                    false, remaining, remaining);
        }).toList();
    }

    @Override
    public int inFlightCount() {
        return inFlight.size();
    }
}
