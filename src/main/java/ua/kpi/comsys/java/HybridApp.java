package ua.kpi.comsys.java;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import ua.kpi.comsys.polyglot.java.ConversionRequest;
import ua.kpi.comsys.polyglot.java.JavaRateRepository;
import ua.kpi.comsys.polyglot.kotlin.CurrencyRiskProcessor;
import ua.kpi.comsys.polyglot.kotlin.RepositoryExtensionsKt;

public class HybridApp {
    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");
        var repo = new JavaRateRepository();
        String badge = RepositoryExtensionsKt.formattedHeader(repo);
        System.out.println("Extension Result: " + badge);

        var requests = List.of(
                new ConversionRequest("USD", "EUR", new BigDecimal("100")),
                new ConversionRequest("EUR", "UAH", new BigDecimal("50")),
                new ConversionRequest("GBP", "JPY", new BigDecimal("20"))
        );

        try (var service = new CurrencyRiskProcessor(repo)) {
            CompletableFuture<List<BigDecimal>> future = service.convertBatchAsync(requests);
            System.out.println("Processed result: " + future.join());
            System.out.println("Static facade result: " +
                    CurrencyRiskProcessor.convertBatchAsync(service, requests).join());
        }
    }
}
