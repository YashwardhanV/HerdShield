package dev.herdshield.cache;

import java.util.List;

public interface CacheStrategy<K, V> {

    CacheStrategyType type();

    LoadResult<V> get(K key, CacheLoader<K, V> loader, CachePolicy policy);

    void invalidate(K key);

    void clear();

    List<CacheEntryView<K>> inspect();

    int inFlightCount();

    default long effectiveTtlMillis(K key, CachePolicy policy) {
        return policy.ttl().toMillis();
    }
}
