package dev.herdshield.metrics;

import java.util.Arrays;
import java.util.Collection;

public record LatencySummary(double p50Ms, double p95Ms, double p99Ms, long count) {

    public static LatencySummary fromNanos(Collection<Long> nanos) {
        long[] values = nanos.stream().mapToLong(Long::longValue).sorted().toArray();
        return fromSortedNanos(values);
    }

    static LatencySummary fromMicros(long[] micros, int length) {
        long[] copy = Arrays.copyOf(micros, length);
        Arrays.sort(copy);
        if (copy.length == 0) {
            return new LatencySummary(0, 0, 0, 0);
        }
        return new LatencySummary(
                percentile(copy, 0.50) / 1_000.0,
                percentile(copy, 0.95) / 1_000.0,
                percentile(copy, 0.99) / 1_000.0,
                copy.length);
    }

    private static LatencySummary fromSortedNanos(long[] nanos) {
        if (nanos.length == 0) {
            return new LatencySummary(0, 0, 0, 0);
        }
        return new LatencySummary(
                percentile(nanos, 0.50) / 1_000_000.0,
                percentile(nanos, 0.95) / 1_000_000.0,
                percentile(nanos, 0.99) / 1_000_000.0,
                nanos.length);
    }

    private static long percentile(long[] sorted, double percentile) {
        int index = Math.max(0, (int) Math.ceil(percentile * sorted.length) - 1);
        return sorted[Math.min(index, sorted.length - 1)];
    }
}
