package dev.herdshield.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("herdshield")
public class LabProperties {

    private int maximumCacheSize = 10_000;
    private int loaderThreads = 32;
    private int loaderQueueCapacity = 2_000;
    private Duration defaultTtl = Duration.ofSeconds(30);
    private Duration defaultStaleTtl = Duration.ofSeconds(30);
    private Duration defaultNegativeTtl = Duration.ofSeconds(5);
    private Duration defaultLoadTimeout = Duration.ofSeconds(5);

    public int getMaximumCacheSize() { return maximumCacheSize; }
    public void setMaximumCacheSize(int maximumCacheSize) { this.maximumCacheSize = maximumCacheSize; }
    public int getLoaderThreads() { return loaderThreads; }
    public void setLoaderThreads(int loaderThreads) { this.loaderThreads = loaderThreads; }
    public int getLoaderQueueCapacity() { return loaderQueueCapacity; }
    public void setLoaderQueueCapacity(int loaderQueueCapacity) { this.loaderQueueCapacity = loaderQueueCapacity; }
    public Duration getDefaultTtl() { return defaultTtl; }
    public void setDefaultTtl(Duration defaultTtl) { this.defaultTtl = defaultTtl; }
    public Duration getDefaultStaleTtl() { return defaultStaleTtl; }
    public void setDefaultStaleTtl(Duration defaultStaleTtl) { this.defaultStaleTtl = defaultStaleTtl; }
    public Duration getDefaultNegativeTtl() { return defaultNegativeTtl; }
    public void setDefaultNegativeTtl(Duration defaultNegativeTtl) { this.defaultNegativeTtl = defaultNegativeTtl; }
    public Duration getDefaultLoadTimeout() { return defaultLoadTimeout; }
    public void setDefaultLoadTimeout(Duration defaultLoadTimeout) { this.defaultLoadTimeout = defaultLoadTimeout; }
}
