package ua.kpi.comsys.polyglot.java;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

public class JavaRateRepository {
    public static final String MODULE_CODE = "FX-RISK-25";

    // Fixed demonstration data, not live market exchange rates.
    private final Map<String, BigDecimal> rates = Map.of(
            "USD/EUR", new BigDecimal("0.92"),
            "EUR/USD", new BigDecimal("1.09"),
            "USD/UAH", new BigDecimal("41.50"),
            "EUR/UAH", new BigDecimal("45.20"),
            "UAH/USD", new BigDecimal("0.024"),
            "UAH/EUR", new BigDecimal("0.022")
    );

    public @Nullable BigDecimal findExchangeRate(String from, String to) {
        Objects.requireNonNull(from, "Source currency required");
        Objects.requireNonNull(to, "Target currency required");
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(150, 251));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Exchange rate lookup interrupted", e);
        }
        return rates.get(from.toUpperCase(Locale.ROOT) + "/" + to.toUpperCase(Locale.ROOT));
    }

    public RateFeePolicy getFeePolicy(String clientTier) {
        return new RateFeePolicy(new BigDecimal("0.01"), "VIP".equalsIgnoreCase(clientTier));
    }
}
