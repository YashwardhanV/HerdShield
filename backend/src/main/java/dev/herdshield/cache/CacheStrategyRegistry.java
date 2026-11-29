package dev.herdshield.cache;

import dev.herdshield.product.ProductResponse;
import java.util.EnumMap;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class CacheStrategyRegistry {

    private final Map<CacheStrategyType, CacheStrategy<Long, ProductResponse>> strategies;

    public CacheStrategyRegistry(List<CacheStrategy<Long, ProductResponse>> strategyList) {
        EnumMap<CacheStrategyType, CacheStrategy<Long, ProductResponse>> mapped =
                new EnumMap<>(CacheStrategyType.class);
        strategyList.forEach(strategy -> mapped.put(strategy.type(), strategy));
        this.strategies = Map.copyOf(mapped);
        if (strategies.size() != CacheStrategyType.values().length) {
            throw new IllegalStateException("Every cache strategy must be registered exactly once");
        }
    }

    public CacheStrategy<Long, ProductResponse> get(CacheStrategyType type) {
        CacheStrategy<Long, ProductResponse> strategy = strategies.get(type);
        if (strategy == null) {
            throw new IllegalArgumentException("Unsupported cache strategy: " + type);
        }
        return strategy;
    }

    public void invalidateAll(long key) {
        strategies.values().forEach(strategy -> strategy.invalidate(key));
    }

    public void clearAll() {
        strategies.values().forEach(CacheStrategy::clear);
    }

    public List<StrategyInspection> inspectAll() {
        return Arrays.stream(CacheStrategyType.values())
                .map(type -> new StrategyInspection(type, strategies.get(type).inFlightCount(),
                        strategies.get(type).inspect()))
                .toList();
    }

    public record StrategyInspection(
            CacheStrategyType strategy, int inFlightCount, List<CacheEntryView<Long>> entries) {
    }
}
