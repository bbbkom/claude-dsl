package com.finance.factor.crosssectional;

import com.finance.factor.data.Snapshot;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Context for cross-sectional factor calculation
 * Contains data for all symbols at a specific timestamp
 */
@Data
public class CrossSectionalContext {
    private final LocalDateTime timestamp;
    private final String factorName;
    private final String groupName;

    // All symbols' snapshots
    private final Map<String, Snapshot> snapshots;

    // Raw calculated values for each symbol (before aggregation)
    private final Map<String, BigDecimal> rawValues = new HashMap<>();

    // Final results for each symbol (after aggregation)
    private final Map<String, CrossSectionalResult> results = new HashMap<>();

    public CrossSectionalContext(LocalDateTime timestamp, String factorName,
                                  String groupName, Map<String, Snapshot> snapshots) {
        this.timestamp = timestamp;
        this.factorName = factorName;
        this.groupName = groupName;
        this.snapshots = new HashMap<>(snapshots);
    }

    /**
     * Get snapshot for a specific symbol
     */
    public Snapshot getSnapshot(String symbol) {
        return snapshots.get(symbol);
    }

    /**
     * Get all symbols in this context
     */
    public Set<String> getSymbols() {
        return snapshots.keySet();
    }

    /**
     * Get number of symbols
     */
    public int getSymbolCount() {
        return snapshots.size();
    }

    /**
     * Set raw value for a symbol
     */
    public void setRawValue(String symbol, BigDecimal value) {
        rawValues.put(symbol, value);
    }

    /**
     * Get raw value for a symbol
     */
    public BigDecimal getRawValue(String symbol) {
        return rawValues.get(symbol);
    }

    /**
     * Set result for a symbol
     */
    public void setResult(String symbol, CrossSectionalResult result) {
        results.put(symbol, result);
    }

    /**
     * Get result for a symbol
     */
    public CrossSectionalResult getResult(String symbol) {
        return results.get(symbol);
    }

    /**
     * Check if all symbols have raw values
     */
    public boolean hasAllRawValues() {
        return rawValues.size() == snapshots.size();
    }

    /**
     * Check if all symbols have results
     */
    public boolean hasAllResults() {
        return results.size() == snapshots.size();
    }
}
