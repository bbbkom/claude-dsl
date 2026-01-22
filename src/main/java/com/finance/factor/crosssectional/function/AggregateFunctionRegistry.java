package com.finance.factor.crosssectional.function;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry for aggregate functions
 */
@Slf4j
public class AggregateFunctionRegistry {

    private final Map<String, AggregateFunction> functions = new ConcurrentHashMap<>();

    public AggregateFunctionRegistry() {
        // Register default functions
        registerDefaults();
    }

    /**
     * Register default aggregate functions
     */
    private void registerDefaults() {
        register(RankFunction.descending());
        register(new ZScoreFunction());
        register(PercentileFunction.descending());
    }

    /**
     * Register a function
     */
    public void register(AggregateFunction function) {
        functions.put(function.getName().toUpperCase(), function);
        log.info("Registered aggregate function: {}", function.getName());
    }

    /**
     * Get a function by name
     */
    public AggregateFunction get(String name) {
        return functions.get(name.toUpperCase());
    }

    /**
     * Check if a function exists
     */
    public boolean has(String name) {
        return functions.containsKey(name.toUpperCase());
    }

    /**
     * Get all registered function names
     */
    public java.util.Set<String> getFunctionNames() {
        return functions.keySet();
    }
}
