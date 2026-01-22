package com.finance.factor.crosssectional.function;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * ZSCORE aggregate function
 * Standardizes values using z-score normalization: (value - mean) / stddev
 */
@Slf4j
public class ZScoreFunction implements AggregateFunction {

    @Override
    public String getName() {
        return "ZSCORE";
    }

    @Override
    public Map<String, BigDecimal> apply(Map<String, BigDecimal> rawValues) {
        if (rawValues == null || rawValues.isEmpty()) {
            return Collections.emptyMap();
        }

        // Filter out null values
        Map<String, BigDecimal> validValues = new HashMap<>();
        for (Map.Entry<String, BigDecimal> entry : rawValues.entrySet()) {
            if (entry.getValue() != null) {
                validValues.put(entry.getKey(), entry.getValue());
            }
        }

        if (validValues.size() < 2) {
            // Need at least 2 values for z-score
            return Collections.emptyMap();
        }

        // Calculate mean
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal value : validValues.values()) {
            sum = sum.add(value);
        }
        BigDecimal mean = sum.divide(BigDecimal.valueOf(validValues.size()), 10, RoundingMode.HALF_UP);

        // Calculate standard deviation
        BigDecimal sumSquaredDiff = BigDecimal.ZERO;
        for (BigDecimal value : validValues.values()) {
            BigDecimal diff = value.subtract(mean);
            sumSquaredDiff = sumSquaredDiff.add(diff.multiply(diff));
        }
        BigDecimal variance = sumSquaredDiff.divide(
                BigDecimal.valueOf(validValues.size()), 10, RoundingMode.HALF_UP);
        BigDecimal stdDev = BigDecimal.valueOf(Math.sqrt(variance.doubleValue()));

        if (stdDev.compareTo(BigDecimal.ZERO) == 0) {
            // All values are the same, return 0 for all
            Map<String, BigDecimal> result = new HashMap<>();
            for (String symbol : validValues.keySet()) {
                result.put(symbol, BigDecimal.ZERO);
            }
            return result;
        }

        // Calculate z-scores
        Map<String, BigDecimal> zScores = new HashMap<>();
        for (Map.Entry<String, BigDecimal> entry : validValues.entrySet()) {
            BigDecimal zScore = entry.getValue().subtract(mean)
                    .divide(stdDev, 4, RoundingMode.HALF_UP);
            zScores.put(entry.getKey(), zScore);
        }

        log.debug("Calculated z-scores for {} symbols, mean={}, stdDev={}",
                  validValues.size(), mean, stdDev);

        return zScores;
    }

    @Override
    public int getMinSymbols() {
        return 2;
    }
}
