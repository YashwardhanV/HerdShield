package dev.herdshield.config;

import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class ExecutorConfiguration {

    @Bean
    @Qualifier("cacheLoaderExecutor")
    public Executor cacheLoaderExecutor(LabProperties properties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(properties.getLoaderThreads());
        executor.setMaxPoolSize(properties.getLoaderThreads());
        executor.setQueueCapacity(properties.getLoaderQueueCapacity());
        executor.setThreadNamePrefix("cache-loader-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        executor.initialize();
        return executor;
    }
}
