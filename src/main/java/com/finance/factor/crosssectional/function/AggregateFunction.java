package com.finance.factor.crosssectional.function;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Interface for cross-sectional aggregate functions
 * These functions operate on values from multiple symbols at the same timestamp
 */
public interface AggregateFunction {

    /**
     * Get the function name (e.g., "RANK", "ZSCORE", "PERCENTILE")
     */
    String getName();

    /**
     * Apply the aggregate function to raw values
     *
     * @param rawValues Map of symbol to raw calculated value
     * @return Map of symbol to aggregated result
     */
    Map<String, BigDecimal> apply(Map<String, BigDecimal> rawValues);

    /**
     * Check if this function requires all symbols to have values
     */
    default boolean requiresAllValues() {
        return false;
    }

    /**
     * Get minimum number of symbols required
     */
    default int getMinSymbols() {
        return 2;
    }
}
