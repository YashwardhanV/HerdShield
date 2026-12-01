package dev.herdshield.cache;

public record TimedEntry<V>(LoadResult<V> result, long freshUntilNanos, long staleUntilNanos) {

    public boolean isFresh(long nowNanos) {
        return nowNanos < freshUntilNanos;
    }

    public boolean isStaleButServable(long nowNanos) {
        return nowNanos >= freshUntilNanos && nowNanos < staleUntilNanos;
    }
}
