package cz.trinera.anakon.data_importer.common.retry;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.function.Predicate;

@Slf4j
public class Retrier {

    @FunctionalInterface
    public interface Action<T> {
        T run() throws IOException;
    }

    private final int maxRetries;
    private final long baseDelayMs;
    private final long maxDelayMs;

    public Retrier(int maxRetries, long baseDelayMs, long maxDelayMs) {
        this.maxRetries = maxRetries;
        this.baseDelayMs = baseDelayMs;
        this.maxDelayMs = maxDelayMs;
    }

    public <T> T execute(Action<T> action, Predicate<IOException> retryable) throws IOException {
        int attempt = 0;
        while (true) {
            try {
                return action.run();
            } catch (IOException e) {
                attempt++;
                if (attempt > maxRetries || !retryable.test(e)) {
                    throw e;
                }
                long delay = delayForAttempt(attempt);
                log.warn("Attempt {}/{} failed: {}. Retrying in {} ms.", attempt, maxRetries, e, delay);
                waitFor(delay);
            }
        }
    }

    private long delayForAttempt(int attempt) {
        long delay = baseDelayMs * (1L << (attempt - 1));
        return Math.min(delay, maxDelayMs);
    }

    private void waitFor(long delayMs) throws IOException {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while waiting to retry", e);
        }
    }
}
