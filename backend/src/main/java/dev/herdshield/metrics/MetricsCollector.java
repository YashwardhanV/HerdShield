package dev.herdshield.metrics;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;
import org.springframework.stereotype.Component;

@Component
public class MetricsCollector {

    private static final int LATENCY_CAPACITY = 50_000;
    private final AtomicReference<State> state = new AtomicReference<>(new State());

    public void request() { state.get().totalRequests.increment(); }
    public void cacheHit() { state.get().cacheHits.increment(); }
    public void cacheMiss() { state.get().cacheMisses.increment(); }
    public void originLoad() { state.get().originLoads.increment(); }
    public void coalescedRequest() { state.get().coalescedRequests.increment(); }
    public void staleResponse() { state.get().staleResponses.increment(); }
    public void backgroundRefresh() { state.get().backgroundRefreshes.increment(); }
    public void refreshFailure() { state.get().refreshFailures.increment(); }
    public void negativeCacheHit() { state.get().negativeCacheHits.increment(); }
    public void error() { state.get().errors.increment(); }

    public void recordLatencyNanos(long nanos) {
        State current = state.get();
        long index = current.latencyIndex.getAndIncrement();
        current.latencyMicros.set((int) (index % LATENCY_CAPACITY), Math.max(1, nanos / 1_000));
    }

    public MetricsSnapshot snapshot() {
        State current = state.get();
        int sampleCount = (int) Math.min(current.latencyIndex.get(), LATENCY_CAPACITY);
        long[] samples = new long[sampleCount];
        int actual = 0;
        for (int index = 0; index < sampleCount; index++) {
            long value = current.latencyMicros.get(index);
            if (value > 0) {
                samples[actual++] = value;
            }
        }
        LatencySummary latency = LatencySummary.fromMicros(samples, actual);
        return new MetricsSnapshot(
                current.totalRequests.sum(), current.cacheHits.sum(), current.cacheMisses.sum(),
                current.originLoads.sum(), current.coalescedRequests.sum(), current.staleResponses.sum(),
                current.backgroundRefreshes.sum(), current.refreshFailures.sum(),
                current.negativeCacheHits.sum(), current.errors.sum(), latency.p50Ms(), latency.p95Ms(),
                latency.p99Ms(), latency.count(), Instant.now());
    }

    public MetricsSnapshot reset() {
        state.set(new State());
        return snapshot();
    }

    private static final class State {
        private final LongAdder totalRequests = new LongAdder();
        private final LongAdder cacheHits = new LongAdder();
        private final LongAdder cacheMisses = new LongAdder();
        private final LongAdder originLoads = new LongAdder();
        private final LongAdder coalescedRequests = new LongAdder();
        private final LongAdder staleResponses = new LongAdder();
        private final LongAdder backgroundRefreshes = new LongAdder();
        private final LongAdder refreshFailures = new LongAdder();
        private final LongAdder negativeCacheHits = new LongAdder();
        private final LongAdder errors = new LongAdder();
        private final AtomicLong latencyIndex = new AtomicLong();
        private final AtomicLongArray latencyMicros = new AtomicLongArray(LATENCY_CAPACITY);
    }
}
