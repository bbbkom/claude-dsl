package com.finance.factor.crosssectional;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Result of cross-sectional factor calculation for a single symbol
 */
@Data
@Builder
public class CrossSectionalResult {
    private String symbol;
    private String factorName;
    private LocalDateTime timestamp;

    // Raw calculated value before aggregation (e.g., momentum = 0.05)
    private BigDecimal rawValue;

    // Rank among all symbols (1 = best)
    private Integer rank;

    // Total number of symbols in the ranking
    private Integer totalSymbols;

    // Percentile (0-1, higher is better, e.g., 0.75 means better than 75%)
    private BigDecimal percentile;

    // Normalized rank (0-1)
    private BigDecimal normalizedRank;

    /**
     * Calculate percentile from rank and total symbols
     */
    public static BigDecimal calculatePercentile(int rank, int total) {
        if (total <= 1) {
            return BigDecimal.ONE;
        }
        // rank 1 should have highest percentile
        return BigDecimal.valueOf(total - rank)
                         .divide(BigDecimal.valueOf(total - 1), 4, java.math.RoundingMode.HALF_UP);
    }

    /**
     * Calculate normalized rank (0-1 scale)
     */
    public static BigDecimal calculateNormalizedRank(int rank, int total) {
        if (total <= 1) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(rank - 1)
                         .divide(BigDecimal.valueOf(total - 1), 4, java.math.RoundingMode.HALF_UP);
    }
}
