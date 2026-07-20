package cz.trinera.anakon.data_importer.common.retry;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RetrierTest {

    private static final Predicate<IOException> RETRY_ON_TIMEOUT = e -> e instanceof SocketTimeoutException;

    private final Retrier retrier = new Retrier(3, 0, 0);

    @Test
    void returnsResultWithoutRetryingWhenActionSucceeds() throws IOException {
        AtomicInteger calls = new AtomicInteger();

        String result = retrier.execute(() -> {
            calls.incrementAndGet();
            return "ok";
        }, RETRY_ON_TIMEOUT);

        assertThat(result).isEqualTo("ok");
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void retriesUntilActionSucceeds() throws IOException {
        AtomicInteger calls = new AtomicInteger();

        String result = retrier.execute(() -> {
            if (calls.incrementAndGet() < 3) {
                throw new SocketTimeoutException("timeout");
            }
            return "ok";
        }, RETRY_ON_TIMEOUT);

        assertThat(result).isEqualTo("ok");
        assertThat(calls.get()).isEqualTo(3);
    }

    @Test
    void rethrowsAfterExhaustingRetries() {
        AtomicInteger calls = new AtomicInteger();

        assertThatThrownBy(() -> retrier.execute(() -> {
            calls.incrementAndGet();
            throw new SocketTimeoutException("timeout");
        }, RETRY_ON_TIMEOUT)).isInstanceOf(SocketTimeoutException.class);

        assertThat(calls.get()).isEqualTo(4); // initial attempt + 3 retries
    }

    @Test
    void doesNotRetryNonRetryableException() {
        AtomicInteger calls = new AtomicInteger();

        assertThatThrownBy(() -> retrier.execute(() -> {
            calls.incrementAndGet();
            throw new IOException("mapping error");
        }, RETRY_ON_TIMEOUT)).isInstanceOf(IOException.class);

        assertThat(calls.get()).isEqualTo(1);
    }
}
