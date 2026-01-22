package com.finance.factor.crosssectional.function;

import lombok.Builder;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * PERCENTILE aggregate function
 * Returns the percentile rank of each symbol (0-1 scale)
 * Higher percentile = better relative position
 */
@Slf4j
@Builder
public class PercentileFunction implements AggregateFunction {

    @Builder.Default
    private final boolean ascending = false;  // Default: higher value = higher percentile

    @Override
    public String getName() {
        return "PERCENTILE";
    }

    @Override
    public Map<String, BigDecimal> apply(Map<String, BigDecimal> rawValues) {
        if (rawValues == null || rawValues.isEmpty()) {
            return Collections.emptyMap();
        }

        // Filter out null values and sort
        List<Map.Entry<String, BigDecimal>> sorted = rawValues.entrySet().stream()
                .filter(e -> e.getValue() != null)
                .sorted((a, b) -> ascending
                        ? a.getValue().compareTo(b.getValue())
                        : b.getValue().compareTo(a.getValue()))
                .collect(Collectors.toList());

        if (sorted.isEmpty()) {
            return Collections.emptyMap();
        }

        int totalSymbols = sorted.size();
        Map<String, BigDecimal> percentiles = new HashMap<>();

        if (totalSymbols == 1) {
            // Only one symbol, return 1.0 (100th percentile)
            percentiles.put(sorted.get(0).getKey(), BigDecimal.ONE);
            return percentiles;
        }

        // Assign percentiles
        // Rank 1 (best) -> percentile close to 1.0
        // Rank N (worst) -> percentile close to 0.0
        for (int i = 0; i < sorted.size(); i++) {
            String symbol = sorted.get(i).getKey();
            // (N - rank) / (N - 1), where rank = i + 1
            BigDecimal percentile = BigDecimal.valueOf(totalSymbols - i - 1)
                    .divide(BigDecimal.valueOf(totalSymbols - 1), 4, RoundingMode.HALF_UP);
            percentiles.put(symbol, percentile);
        }

        log.debug("Calculated percentiles for {} symbols", totalSymbols);

        return percentiles;
    }

    @Override
    public int getMinSymbols() {
        return 1;
    }

    /**
     * Create a percentile function where higher value = higher percentile
     */
    public static PercentileFunction descending() {
        return PercentileFunction.builder().ascending(false).build();
    }

    /**
     * Create a percentile function where lower value = higher percentile
     */
    public static PercentileFunction ascending() {
        return PercentileFunction.builder().ascending(true).build();
    }
}
