package dev.herdshield.cache;

import dev.herdshield.config.LabProperties;
import java.time.Duration;
import org.springframework.stereotype.Component;

@Component
public class CachePolicyFactory {

    private final LabProperties properties;

    public CachePolicyFactory(LabProperties properties) {
        this.properties = properties;
    }

    public CachePolicy create(
            Long ttlMs,
            Long staleTtlMs,
            Long negativeTtlMs,
            Long loadTimeoutMs,
            Long jitterMs,
            long jitterSeed) {
        return new CachePolicy(
                durationOrDefault(ttlMs, properties.getDefaultTtl()),
                durationOrDefault(staleTtlMs, properties.getDefaultStaleTtl()),
                durationOrDefault(negativeTtlMs, properties.getDefaultNegativeTtl()),
                durationOrDefault(loadTimeoutMs, properties.getDefaultLoadTimeout()),
                Duration.ofMillis(jitterMs == null ? 0 : jitterMs),
                jitterSeed);
    }

    private Duration durationOrDefault(Long millis, Duration fallback) {
        return millis == null ? fallback : Duration.ofMillis(millis);
    }
}
