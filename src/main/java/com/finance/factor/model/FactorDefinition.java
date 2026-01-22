package com.finance.factor.model;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * Factor definition model
 */
@Data
@Builder
public class FactorDefinition {
    private String name;
    private String description;
    private FactorType type;

    // Data sources
    private List<DataSource> dataSources;

    // Dependencies on other factors
    private List<String> dependencies;

    // Window configuration
    private WindowConfig window;

    // Multi-symbol support
    private SymbolScope symbolScope;

    // Calculation expression
    private String expression;

    // Output type
    private OutputType outputType;

    // Parameters
    private Map<String, Object> parameters;

    public enum FactorType {
        SNAPSHOT_BASED,
        TRADE_BASED,
        ORDER_BASED,
        COMPOSITE
    }

    public enum OutputType {
        SINGLE_VALUE,
        TIME_SERIES,
        CROSS_SECTIONAL
    }
}
