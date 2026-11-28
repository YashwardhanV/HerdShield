package dev.herdshield.cache;

import java.time.Duration;
import java.util.Objects;

public record CachePolicy(
        Duration ttl,
        Duration staleTtl,
        Duration negativeTtl,
        Duration loadTimeout,
        Duration jitter,
        long jitterSeed) {

    public CachePolicy {
        requirePositive(ttl, "ttl");
        Objects.requireNonNull(staleTtl, "staleTtl");
        requirePositive(negativeTtl, "negativeTtl");
        requirePositive(loadTimeout, "loadTimeout");
        Objects.requireNonNull(jitter, "jitter");
        if (staleTtl.isNegative() || jitter.isNegative()) {
            throw new IllegalArgumentException("staleTtl and jitter must not be negative");
        }
    }

    private static void requirePositive(Duration value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException(name + " must be positive");
        }
    }
}
