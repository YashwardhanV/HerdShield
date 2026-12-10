package dev.herdshield.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TtlJitterCalculatorTest {

    @Test
    void jitterIsBoundedDeterministicAndDistributedAcrossKeys() {
        Set<Long> observed = new HashSet<>();
        for (long key = 1; key <= 1_000; key++) {
            long first = TtlJitterCalculator.effectiveTtlMillis(key, 60_000, 10_000, 42);
            long second = TtlJitterCalculator.effectiveTtlMillis(key, 60_000, 10_000, 42);
            assertEquals(first, second);
            assertTrue(first >= 50_000 && first <= 70_000);
            observed.add(first / 1_000);
        }
        assertTrue(observed.size() >= 15, "keys should occupy most one-second expiration buckets");
    }
}
