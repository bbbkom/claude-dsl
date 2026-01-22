package com.finance.factor.crosssectional;

import lombok.Builder;
import lombok.Data;

import java.util.Set;

/**
 * Represents a group of symbols for cross-sectional analysis
 */
@Data
@Builder
public class SymbolGroup {
    private String name;
    private String description;
    private Set<String> symbols;

    /**
     * Check if a symbol belongs to this group
     */
    public boolean contains(String symbol) {
        return symbols != null && symbols.contains(symbol);
    }

    /**
     * Get the number of symbols in this group
     */
    public int size() {
        return symbols == null ? 0 : symbols.size();
    }
}
