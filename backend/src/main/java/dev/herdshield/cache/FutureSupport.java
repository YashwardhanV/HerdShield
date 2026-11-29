package dev.herdshield.cache;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeoutException;

public final class FutureSupport {

    private FutureSupport() {
    }

    public static <V> V join(Object key, CompletableFuture<V> future) {
        try {
            return future.join();
        } catch (CompletionException exception) {
            Throwable cause = rootCause(exception);
            if (cause instanceof TimeoutException) {
                throw new CacheLoadTimeoutException(key, cause);
            }
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new CacheLoadException("Cache load failed for key " + key, cause);
        }
    }

    private static Throwable rootCause(Throwable throwable) {
        Throwable current = throwable;
        while ((current instanceof CompletionException || current instanceof java.util.concurrent.ExecutionException)
                && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }
}
