package dev.herdshield.product;

import dev.herdshield.cache.CachePolicy;
import dev.herdshield.cache.CacheStrategy;
import dev.herdshield.cache.CacheStrategyRegistry;
import dev.herdshield.cache.CacheStrategyType;
import dev.herdshield.cache.LoadResult;
import dev.herdshield.metrics.MetricsCollector;
import dev.herdshield.origin.OriginOptions;
import dev.herdshield.origin.ProductOriginService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository repository;
    private final ProductOriginService origin;
    private final CacheStrategyRegistry strategies;
    private final MetricsCollector metrics;

    public ProductService(
            ProductRepository repository,
            ProductOriginService origin,
            CacheStrategyRegistry strategies,
            MetricsCollector metrics) {
        this.repository = repository;
        this.origin = origin;
        this.strategies = strategies;
        this.metrics = metrics;
    }

    public ProductResponse getProduct(
            long id, CacheStrategyType strategyType, CachePolicy policy, OriginOptions originOptions) {
        metrics.request();
        long started = System.nanoTime();
        try {
            CacheStrategy<Long, ProductResponse> strategy = strategies.get(strategyType);
            LoadResult<ProductResponse> result = strategy.get(
                    id, key -> origin.load(key, originOptions), policy);
            return result.value().orElseThrow(() -> new ProductNotFoundException(id));
        } catch (ProductNotFoundException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            metrics.error();
            throw exception;
        } finally {
            metrics.recordLatencyNanos(System.nanoTime() - started);
        }
    }

    @Transactional
    public ProductResponse updateProduct(long id, UpdateProductRequest request) {
        Product product = repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
        product.update(request.name(), request.description(), request.price(), request.stock());
        ProductResponse response = ProductResponse.from(repository.saveAndFlush(product));
        strategies.invalidateAll(id);
        return response;
    }
}
