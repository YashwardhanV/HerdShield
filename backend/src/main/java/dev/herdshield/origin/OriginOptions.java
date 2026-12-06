package dev.herdshield.origin;

import java.util.Objects;

public record OriginOptions(OriginMode mode, long latencyMs) {

    public OriginOptions {
        Objects.requireNonNull(mode, "mode");
        if (latencyMs < 0 || latencyMs > 5_000) {
            throw new IllegalArgumentException("latencyMs must be between 0 and 5000");
        }
        if (mode == OriginMode.REAL_DATABASE && latencyMs != 0) {
            latencyMs = 0;
        }
    }
}
