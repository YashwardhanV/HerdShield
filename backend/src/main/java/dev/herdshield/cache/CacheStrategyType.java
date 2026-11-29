package dev.herdshield.cache;

public enum CacheStrategyType {
    NAIVE_CACHE_ASIDE,
    SINGLE_FLIGHT,
    STALE_WHILE_REVALIDATE,
    TTL_JITTER,
    NEGATIVE_CACHE
}
