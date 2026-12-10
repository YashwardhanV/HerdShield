package dev.herdshield.product;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.herdshield.cache.CacheLoader;
import dev.herdshield.cache.CachePolicy;
import dev.herdshield.cache.CacheStrategy;
import dev.herdshield.cache.CacheStrategyRegistry;
import dev.herdshield.cache.CacheStrategyType;
import dev.herdshield.metrics.MetricsCollector;
import dev.herdshield.origin.OriginMode;
import dev.herdshield.origin.OriginOptions;
import dev.herdshield.origin.ProductOriginService;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class ProductServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void originFailureIsCountedAndPropagated() {
        ProductRepository repository = mock(ProductRepository.class);
        ProductOriginService origin = mock(ProductOriginService.class);
        CacheStrategyRegistry registry = mock(CacheStrategyRegistry.class);
        CacheStrategy<Long, ProductResponse> strategy = mock(CacheStrategy.class);
        MetricsCollector metrics = new MetricsCollector();
        ProductService service = new ProductService(repository, origin, registry, metrics);
        CachePolicy policy = new CachePolicy(
                Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofMillis(100),
                Duration.ofSeconds(1), Duration.ZERO, 42);
        OriginOptions options = new OriginOptions(OriginMode.REAL_DATABASE, 0);

        when(registry.get(CacheStrategyType.NAIVE_CACHE_ASIDE)).thenReturn(strategy);
        when(strategy.get(anyLong(), any(), any())).thenAnswer(invocation -> {
            CacheLoader<Long, ProductResponse> loader = invocation.getArgument(1);
            return loader.load(invocation.getArgument(0));
        });
        when(origin.load(42L, options)).thenThrow(new IllegalStateException("database unavailable"));

        assertThrows(IllegalStateException.class, () -> service.getProduct(
                42L, CacheStrategyType.NAIVE_CACHE_ASIDE, policy, options));
        assertEquals(1, metrics.snapshot().errors());
        assertEquals(1, metrics.snapshot().totalRequests());
    }
}
