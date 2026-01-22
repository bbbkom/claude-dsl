package com.finance.factor.model;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Symbol scope for multi-symbol factors
 */
@Data
@Builder
public class SymbolScope {
    private ScopeType type;
    private List<String> symbols;
    private String symbolGroup;  // e.g., "INDEX_300", "SECTOR_TECH"

    public enum ScopeType {
        SINGLE,           // Single symbol factor
        MULTIPLE,         // Specific list of symbols
        CROSS_SECTIONAL,  // All symbols in a group
        PAIR              // Pair trading factors
    }
}
