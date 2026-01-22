package com.finance.factor.engine;

import com.finance.factor.crosssectional.CrossSectionalEngine;
import com.finance.factor.crosssectional.CrossSectionalResult;
import com.finance.factor.data.Order;
import com.finance.factor.data.Snapshot;
import com.finance.factor.data.Trade;
import com.finance.factor.dependency.CyclicDependencyException;
import com.finance.factor.dependency.DependencyGraph;
import com.finance.factor.model.FactorDefinition;
import com.finance.factor.model.SymbolScope;
import com.finance.factor.window.WindowManager;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Main engine for factor calculation
 */
@Slf4j
public class FactorEngine {
    private final DependencyGraph dependencyGraph;
    private final WindowManager windowManager;
    private final Map<String, FactorCalculator> calculators;
    private final Map<String, Map<String, Object>> factorCache;

    @Getter
    private final CrossSectionalEngine crossSectionalEngine;

    public FactorEngine() {
        this.dependencyGraph = new DependencyGraph();
        this.windowManager = new WindowManager();
        this.calculators = new HashMap<>();
        this.factorCache = new ConcurrentHashMap<>();
        this.crossSectionalEngine = new CrossSectionalEngine();
    }

    /**
     * Register a factor definition
     */
    public void registerFactor(FactorDefinition factor) {
        // Route cross-sectional factors to the cross-sectional engine
        if (isCrossSectional(factor)) {
            crossSectionalEngine.registerFactor(factor);
            log.info("Registered cross-sectional factor: {}", factor.getName());
            return;
        }

        dependencyGraph.addFactor(factor);
        if (factor.getWindow() != null) {
            windowManager.registerWindow(factor.getName(), factor.getWindow());
        }
        log.info("Registered factor: {}", factor.getName());
    }

    /**
     * Check if a factor is cross-sectional
     */
    private boolean isCrossSectional(FactorDefinition factor) {
        if (factor.getSymbolScope() == null) {
            return false;
        }
        return factor.getSymbolScope().getType() == SymbolScope.ScopeType.CROSS_SECTIONAL;
    }

    /**
     * Register a factor calculator
     */
    public void registerCalculator(FactorCalculator calculator) {
        calculators.put(calculator.getName(), calculator);
        log.info("Registered calculator: {}", calculator.getName());
    }

    /**
     * Process snapshot data
     */
    public Map<String, Object> processSnapshot(Snapshot snapshot) {
        // Also send to cross-sectional engine for cross-sectional factors
        crossSectionalEngine.processSnapshot(snapshot);

        return processData(snapshot.getSymbol(), snapshot.getTimestamp(),
            context -> context.putData("snapshot", snapshot));
    }

    /**
     * Get cross-sectional result for a symbol
     */
    public CrossSectionalResult getCrossSectionalResult(String factorName,
                                                         LocalDateTime timestamp,
                                                         String symbol) {
        return crossSectionalEngine.getResult(factorName, timestamp, symbol);
    }

    /**
     * Get rank for a symbol in a cross-sectional factor
     */
    public Integer getCrossSectionalRank(String factorName,
                                          LocalDateTime timestamp,
                                          String symbol) {
        return crossSectionalEngine.getRank(factorName, timestamp, symbol);
    }

    /**
     * Process trade data
     */
    public Map<String, Object> processTrade(Trade trade) {
        return processData(trade.getSymbol(), trade.getTimestamp(),
            context -> context.putData("trade", trade));
    }

    /**
     * Process order data
     */
    public Map<String, Object> processOrder(Order order) {
        return processData(order.getSymbol(), order.getTimestamp(),
            context -> context.putData("order", order));
    }

    /**
     * Generic data processing
     */
    private Map<String, Object> processData(String symbol, LocalDateTime timestamp,
                                           ContextInitializer initializer) {
        FactorContext context = new FactorContext(symbol, timestamp);
        initializer.initialize(context);

        Map<String, Object> results = new HashMap<>();

        try {
            List<String> computationOrder = dependencyGraph.getComputationOrder();

            for (String factorName : computationOrder) {
                FactorDefinition factor = dependencyGraph.getFactor(factorName);
                if (shouldCalculate(factor, context)) {
                    Object result = calculateFactor(factor, context);
                    context.putFactorResult(factorName, result);
                    results.put(factorName, result);
                }
            }
        } catch (CyclicDependencyException e) {
            log.error("Cyclic dependency detected", e);
        }

        return results;
    }

    /**
     * Calculate a single factor
     */
    private Object calculateFactor(FactorDefinition factor, FactorContext context) {
        // Check cache
        String cacheKey = getCacheKey(factor.getName(), context.getSymbol(), context.getTimestamp());
        Map<String, Object> symbolCache = factorCache.computeIfAbsent(context.getSymbol(), k -> new ConcurrentHashMap<>());

        if (symbolCache.containsKey(cacheKey)) {
            return symbolCache.get(cacheKey);
        }

        // Find appropriate calculator
        FactorCalculator calculator = findCalculator(factor);
        if (calculator == null) {
            log.warn("No calculator found for factor: {}", factor.getName());
            return null;
        }

        // Calculate
        Object result = calculator.calculate(factor, context);
        symbolCache.put(cacheKey, result);

        log.debug("Calculated factor {} for symbol {} at {}: {}",
            factor.getName(), context.getSymbol(), context.getTimestamp(), result);

        return result;
    }

    /**
     * Find calculator for factor type
     */
    private FactorCalculator findCalculator(FactorDefinition factor) {
        for (FactorCalculator calculator : calculators.values()) {
            if (calculator.supports(factor.getType())) {
                return calculator;
            }
        }
        return null;
    }

    /**
     * Check if factor should be calculated for this context
     */
    private boolean shouldCalculate(FactorDefinition factor, FactorContext context) {
        // Check symbol scope
        if (factor.getSymbolScope() != null) {
            switch (factor.getSymbolScope().getType()) {
                case SINGLE:
                    return true;
                case MULTIPLE:
                    List<String> symbols = factor.getSymbolScope().getSymbols();
                    return symbols == null || symbols.contains(context.getSymbol());
                case CROSS_SECTIONAL:
                    // Cross-sectional factors are handled by CrossSectionalEngine
                    return false;
                case PAIR:
                    return true;
            }
        }
        return true;
    }

    /**
     * Generate cache key
     */
    private String getCacheKey(String factorName, String symbol, LocalDateTime timestamp) {
        return factorName + ":" + timestamp.toString();
    }

    /**
     * Clear cache
     */
    public void clearCache() {
        factorCache.clear();
    }

    /**
     * Clear cache for specific symbol
     */
    public void clearCache(String symbol) {
        factorCache.remove(symbol);
    }

    @FunctionalInterface
    private interface ContextInitializer {
        void initialize(FactorContext context);
    }
}
