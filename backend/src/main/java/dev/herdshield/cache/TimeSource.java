package dev.herdshield.cache;

@FunctionalInterface
public interface TimeSource {
    long nanoTime();

    static TimeSource system() {
        return System::nanoTime;
    }
}
