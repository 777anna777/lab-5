package ua.kpi.comsys.polyglot;

import org.junit.jupiter.api.Test;
import ua.kpi.comsys.polyglot.java.ConversionRequest;
import ua.kpi.comsys.polyglot.java.JavaRateRepository;
import ua.kpi.comsys.polyglot.java.RateFeePolicy;
import ua.kpi.comsys.polyglot.kotlin.CurrencyRiskProcessor;
import ua.kpi.comsys.polyglot.kotlin.RepositoryExtensionsKt;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class InteropTest {
    private static ConversionRequest request(String from, String to, String amount) {
        return new ConversionRequest(from, to, new BigDecimal(amount));
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void validatesRecords() {
        assertThrows(NullPointerException.class, () -> new ConversionRequest(null, "EUR", BigDecimal.ONE));
        assertThrows(NullPointerException.class, () -> new ConversionRequest("USD", null, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> request("USD", "EUR", "0"));
        assertThrows(IllegalArgumentException.class, () -> request("USD", "EUR", "-1"));
        assertThrows(IllegalArgumentException.class, () -> new ConversionRequest("USD", "EUR", null));
        assertThrows(IllegalArgumentException.class, () -> new RateFeePolicy(new BigDecimal("-1"), false));
    }

    @Test
    void repositoryAndExtensionAreJavaFriendly() {
        var repo = new JavaRateRepository();
        assertAmount("0.92", repo.findExchangeRate("USD", "EUR"));
        assertNull(repo.findExchangeRate("GBP", "JPY"));
        assertTrue(repo.getFeePolicy("vip").isVip());
        assertFalse(repo.getFeePolicy("STANDARD").isVip());
        assertAmount("0.01", repo.getFeePolicy("VIP").feePercent());
        assertEquals("[PROVIDER: FX-RISK-25]", RepositoryExtensionsKt.formattedHeader(repo));
    }

    @Test
    void convertsKnownAndUnknownRatesWithDefaultArgumentsInInputOrder() {
        try (var processor = new CurrencyRiskProcessor(new JavaRateRepository())) {
            var result = processor.convertBatchAsync(List.of(
                    request("USD", "EUR", "100"), request("EUR", "UAH", "50"),
                    request("GBP", "JPY", "20"))).join();
            assertEquals(3, result.size());
            assertAmount("92.92", result.get(0));
            assertAmount("2282.60", result.get(1));
            assertAmount("20.20", result.get(2));
        }
    }

    @Test
    void staticFacadeAndExplicitFallback() {
        try (var processor = new CurrencyRiskProcessor(new JavaRateRepository())) {
            var requests = List.of(request("GBP", "JPY", "20"));
            assertAmount("20.20", CurrencyRiskProcessor.convertBatchAsync(processor, requests).join().getFirst());
            assertAmount("40.40", processor.convertBatchAsync(requests, new BigDecimal("2"), "VIP").join().getFirst());
            assertThrows(IllegalArgumentException.class, () -> processor.convertBatchAsync(requests, BigDecimal.ZERO));
            assertTrue(processor.convertBatchAsync(List.of()).join().isEmpty());
        }
    }

    @Test
    void executesAllLookupsInParallelOnVirtualThreads() throws Exception {
        var arrived = new CountDownLatch(3);
        var repository = new JavaRateRepository() {
            @Override
            public BigDecimal findExchangeRate(String from, String to) {
                if (!Thread.currentThread().isVirtual()) {
                    throw new IllegalStateException("Lookup must run on a virtual thread");
                }
                arrived.countDown();
                try {
                    if (!arrived.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Lookups were not started concurrently");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
                return BigDecimal.ONE;
            }
        };
        try (var processor = new CurrencyRiskProcessor(repository)) {
            var result = processor.convertBatchAsync(List.of(
                    request("USD", "EUR", "1"), request("USD", "EUR", "2"),
                    request("USD", "EUR", "3"))).get(10, TimeUnit.SECONDS);
            assertEquals(3, result.size());
            assertEquals(0, arrived.getCount());
            assertAmount("1.01", result.get(0));
            assertAmount("2.02", result.get(1));
            assertAmount("3.03", result.get(2));
        }
    }

    @Test
    void exposesAsyncFailureThroughCompletableFuture() {
        var repository = new JavaRateRepository() {
            @Override
            public BigDecimal findExchangeRate(String from, String to) {
                throw new IllegalStateException("Simulated repository failure");
            }
        };
        try (var processor = new CurrencyRiskProcessor(repository)) {
            var future = processor.convertBatchAsync(List.of(request("USD", "EUR", "1")));
            var exception = assertThrows(CompletionException.class, future::join);
            assertInstanceOf(IllegalStateException.class, exception.getCause());
        }
    }
}
