package dev.herdshield.cache;

public final class TtlJitterCalculator {

    private TtlJitterCalculator() {
    }

    public static long effectiveTtlMillis(Object key, long baseTtlMs, long jitterMs, long seed) {
        if (jitterMs == 0) {
            return Math.max(1, baseTtlMs);
        }
        long range = Math.addExact(Math.multiplyExact(jitterMs, 2), 1);
        long mixed = mix64(((long) key.hashCode() << 32) ^ seed);
        long offset = Math.floorMod(mixed, range) - jitterMs;
        return Math.max(1, Math.addExact(baseTtlMs, offset));
    }

    private static long mix64(long value) {
        long mixed = value;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58476d1ce4e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d049bb133111ebL;
        return mixed ^ (mixed >>> 31);
    }
}
