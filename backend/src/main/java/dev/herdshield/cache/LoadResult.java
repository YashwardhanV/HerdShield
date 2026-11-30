package dev.herdshield.cache;

import java.util.Objects;
import java.util.Optional;

public record LoadResult<V>(Optional<V> value) {

    public LoadResult {
        Objects.requireNonNull(value, "value");
    }

    public static <V> LoadResult<V> found(V value) {
        return new LoadResult<>(Optional.of(Objects.requireNonNull(value, "value")));
    }

    public static <V> LoadResult<V> notFound() {
        return new LoadResult<>(Optional.empty());
    }

    public boolean isFound() {
        return value.isPresent();
    }
}
