package dev.herdshield.cache;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

final class MutableTimeSource implements TimeSource {

    private final AtomicLong nanos = new AtomicLong();

    @Override
    public long nanoTime() {
        return nanos.get();
    }

    void advance(Duration duration) {
        nanos.addAndGet(duration.toNanos());
    }
}
