package dev.herdshield.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.concurrent.atomic.AtomicLong;

public final class GenerationTracker<K> {

    private final Cache<K, AtomicLong> generations;
    private final AtomicLong epoch = new AtomicLong();

    public GenerationTracker(long maximumSize) {
        this.generations = Caffeine.newBuilder().maximumSize(maximumSize).build();
    }

    public Token capture(K key) {
        AtomicLong cell = generations.get(key, ignored -> new AtomicLong());
        return new Token(epoch.get(), cell, cell.get());
    }

    public long advance(K key) {
        return generations.get(key, ignored -> new AtomicLong()).incrementAndGet();
    }

    public boolean unchanged(K key, Token captured) {
        return epoch.get() == captured.epoch()
                && generations.getIfPresent(key) == captured.cell()
                && captured.cell().get() == captured.keyGeneration();
    }

    public void clear() {
        epoch.incrementAndGet();
        generations.invalidateAll();
    }

    public record Token(long epoch, AtomicLong cell, long keyGeneration) {
    }
}
