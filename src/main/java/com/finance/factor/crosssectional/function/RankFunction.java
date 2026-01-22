package com.finance.factor.crosssectional.function;

import lombok.Builder;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * RANK aggregate function
 * Ranks symbols based on their raw values
 */
@Slf4j
@Builder
public class RankFunction implements AggregateFunction {

    @Builder.Default
    private final boolean ascending = false;  // Default: descending (higher value = rank 1)

    @Builder.Default
    private final boolean normalize = false;  // If true, return normalized rank (0-1)

    @Builder.Default
    private final boolean handleTies = true;  // If true, same values get same rank

    @Override
    public String getName() {
        return "RANK";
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
        Map<String, BigDecimal> ranks = new HashMap<>();

        if (handleTies) {
            // Handle tied values - same value gets same rank
            int currentRank = 1;
            BigDecimal prevValue = null;
            int sameValueCount = 0;

            for (Map.Entry<String, BigDecimal> entry : sorted) {
                if (prevValue != null && entry.getValue().compareTo(prevValue) == 0) {
                    // Same value as previous, same rank
                    sameValueCount++;
                } else {
                    // Different value, update rank
                    currentRank += sameValueCount;
                    sameValueCount = 1;
                }

                BigDecimal rankValue = normalize
                        ? normalizeRank(currentRank, totalSymbols)
                        : BigDecimal.valueOf(currentRank);

                ranks.put(entry.getKey(), rankValue);
                prevValue = entry.getValue();
            }
        } else {
            // No tie handling - sequential ranks
            int rank = 1;
            for (Map.Entry<String, BigDecimal> entry : sorted) {
                BigDecimal rankValue = normalize
                        ? normalizeRank(rank, totalSymbols)
                        : BigDecimal.valueOf(rank);
                ranks.put(entry.getKey(), rankValue);
                rank++;
            }
        }

        log.debug("Ranked {} symbols, ascending={}, normalize={}",
                  totalSymbols, ascending, normalize);

        return ranks;
    }

    /**
     * Normalize rank to 0-1 scale
     * rank 1 -> 0.0 (best)
     * rank N -> 1.0 (worst)
     */
    private BigDecimal normalizeRank(int rank, int total) {
        if (total <= 1) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(rank - 1)
                         .divide(BigDecimal.valueOf(total - 1), 4, RoundingMode.HALF_UP);
    }

    @Override
    public int getMinSymbols() {
        return 2;
    }

    /**
     * Create a descending rank function (higher value = rank 1)
     */
    public static RankFunction descending() {
        return RankFunction.builder().ascending(false).build();
    }

    /**
     * Create an ascending rank function (lower value = rank 1)
     */
    public static RankFunction ascending() {
        return RankFunction.builder().ascending(true).build();
    }

    /**
     * Create a normalized rank function (0-1 scale)
     */
    public static RankFunction normalized() {
        return RankFunction.builder().normalize(true).build();
    }
}
