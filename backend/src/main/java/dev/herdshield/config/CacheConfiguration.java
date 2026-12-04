package dev.herdshield.config;

import dev.herdshield.cache.CacheStrategy;
import dev.herdshield.cache.CacheStrategyRegistry;
import dev.herdshield.cache.TimeSource;
import dev.herdshield.cache.strategy.NaiveCacheAsideStrategy;
import dev.herdshield.cache.strategy.NegativeCacheStrategy;
import dev.herdshield.cache.strategy.SingleFlightStrategy;
import dev.herdshield.cache.strategy.StaleWhileRevalidateStrategy;
import dev.herdshield.cache.strategy.TtlJitterStrategy;
import dev.herdshield.metrics.MetricsCollector;
import dev.herdshield.product.ProductResponse;
import java.util.List;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CacheConfiguration {

    @Bean
    TimeSource timeSource() {
        return TimeSource.system();
    }

    @Bean
    CacheStrategyRegistry cacheStrategyRegistry(
            LabProperties properties,
            MetricsCollector metrics,
            TimeSource timeSource,
            @Qualifier("cacheLoaderExecutor") Executor executor) {
        long size = properties.getMaximumCacheSize();
        List<CacheStrategy<Long, ProductResponse>> strategies = List.of(
                new NaiveCacheAsideStrategy<>(size, metrics, timeSource),
                new SingleFlightStrategy<>(size, metrics, timeSource, executor),
                new StaleWhileRevalidateStrategy<>(size, metrics, timeSource, executor),
                new TtlJitterStrategy<>(size, metrics, timeSource),
                new NegativeCacheStrategy<>(size, metrics, timeSource));
        return new CacheStrategyRegistry(strategies);
    }
}
