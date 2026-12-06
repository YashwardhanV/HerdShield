package dev.herdshield.origin;

import dev.herdshield.cache.LoadResult;
import dev.herdshield.metrics.MetricsCollector;
import dev.herdshield.product.ProductRepository;
import dev.herdshield.product.ProductResponse;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import org.springframework.stereotype.Service;

@Service
public class ProductOriginService {

    private final ProductRepository repository;
    private final MetricsCollector metrics;
    private final OriginLoadTracker loadTracker;

    public ProductOriginService(
            ProductRepository repository, MetricsCollector metrics, OriginLoadTracker loadTracker) {
        this.repository = repository;
        this.metrics = metrics;
        this.loadTracker = loadTracker;
    }

    public LoadResult<ProductResponse> load(long id, OriginOptions options) {
        metrics.originLoad();
        loadTracker.record(System.nanoTime());
        if (options.mode() == OriginMode.CONTROLLED_LATENCY && options.latencyMs() > 0) {
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(options.latencyMs()));
            if (Thread.currentThread().isInterrupted()) {
                throw new IllegalStateException("Origin load interrupted");
            }
        }
        return repository.findById(id)
                .map(ProductResponse::from)
                .map(LoadResult::found)
                .orElseGet(LoadResult::notFound);
    }
}
