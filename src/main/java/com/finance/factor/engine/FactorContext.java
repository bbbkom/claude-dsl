package com.finance.factor.engine;

import com.finance.factor.crosssectional.CrossSectionalResult;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Context for factor calculation
 */
@Data
public class FactorContext {
    private String symbol;
    private LocalDateTime timestamp;
    private Map<String, Object> data;
    private Map<String, Object> factorResults;
    private List<String> symbols;  // For cross-sectional factors

    // Cross-sectional results cache
    private Map<String, CrossSectionalResult> crossSectionalResults;

    public FactorContext(String symbol, LocalDateTime timestamp) {
        this.symbol = symbol;
        this.timestamp = timestamp;
        this.data = new HashMap<>();
        this.factorResults = new HashMap<>();
        this.crossSectionalResults = new HashMap<>();
    }

    /**
     * Put data into context
     */
    public void putData(String key, Object value) {
        data.put(key, value);
    }

    /**
     * Get data from context
     */
    @SuppressWarnings("unchecked")
    public <T> T getData(String key) {
        return (T) data.get(key);
    }

    /**
     * Put factor result
     */
    public void putFactorResult(String factorName, Object value) {
        factorResults.put(factorName, value);
    }

    /**
     * Get factor result
     */
    @SuppressWarnings("unchecked")
    public <T> T getFactorResult(String factorName) {
        return (T) factorResults.get(factorName);
    }

    /**
     * Check if factor result exists
     */
    public boolean hasFactorResult(String factorName) {
        return factorResults.containsKey(factorName);
    }

    /**
     * Put cross-sectional result
     */
    public void putCrossSectionalResult(String factorName, CrossSectionalResult result) {
        crossSectionalResults.put(factorName, result);
    }

    /**
     * Get cross-sectional result
     */
    public CrossSectionalResult getCrossSectionalResult(String factorName) {
        return crossSectionalResults.get(factorName);
    }

    /**
     * Get cross-sectional rank for a factor
     */
    public Integer getCrossSectionalRank(String factorName) {
        CrossSectionalResult result = crossSectionalResults.get(factorName);
        return result != null ? result.getRank() : null;
    }

    /**
     * Get cross-sectional percentile for a factor
     */
    public Object getCrossSectionalPercentile(String factorName) {
        CrossSectionalResult result = crossSectionalResults.get(factorName);
        return result != null ? result.getPercentile() : null;
    }
}
