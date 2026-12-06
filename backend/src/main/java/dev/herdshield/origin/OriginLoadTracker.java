package dev.herdshield.origin;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;
import org.springframework.stereotype.Component;

@Component
public class OriginLoadTracker {

    private static final int CAPACITY = 100_000;
    private final AtomicLong sequence = new AtomicLong();
    private final AtomicLongArray timestamps = new AtomicLongArray(CAPACITY);

    public void record(long timestampNanos) {
        long next = sequence.getAndIncrement();
        timestamps.set((int) (next % CAPACITY), timestampNanos);
    }

    public long cursor() {
        return sequence.get();
    }

    public List<Long> timestampsSince(long cursor) {
        long end = sequence.get();
        long start = Math.max(cursor, end - CAPACITY);
        List<Long> result = new ArrayList<>((int) Math.min(end - start, CAPACITY));
        for (long index = start; index < end; index++) {
            long timestamp = timestamps.get((int) (index % CAPACITY));
            if (timestamp > 0) {
                result.add(timestamp);
            }
        }
        return result;
    }
}
