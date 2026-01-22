package com.finance.factor.crosssectional;

import com.finance.factor.crosssectional.function.AggregateFunction;
import com.finance.factor.crosssectional.function.AggregateFunctionRegistry;
import com.finance.factor.data.Snapshot;
import com.finance.factor.model.FactorDefinition;
import com.finance.factor.model.SymbolScope;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Engine for cross-sectional factor calculation
 * Handles factors that need to compare/rank multiple symbols
 */
@Slf4j
public class CrossSectionalEngine {

    @Getter
    private final SymbolGroupRegistry groupRegistry;

    @Getter
    private final AggregateFunctionRegistry functionRegistry;

    @Getter
    private final CrossSectionalResultStore resultStore;

    // factorName -> SnapshotCollector
    private final Map<String, SnapshotCollector> collectors = new ConcurrentHashMap<>();

    // factorName -> FactorDefinition
    private final Map<String, FactorDefinition> factors = new ConcurrentHashMap<>();

    // Pattern to extract function name and inner expression: FUNC(expression)
    private static final Pattern FUNCTION_PATTERN = Pattern.compile("^(\\w+)\\((.+)\\)$");

    public CrossSectionalEngine() {
        this.groupRegistry = new SymbolGroupRegistry();
        this.functionRegistry = new AggregateFunctionRegistry();
        this.resultStore = new CrossSectionalResultStore();
    }

    /**
     * Register a cross-sectional factor
     */
    public void registerFactor(FactorDefinition factor) {
        if (!isCrossSectional(factor)) {
            log.warn("Factor {} is not cross-sectional, ignoring", factor.getName());
            return;
        }

        factors.put(factor.getName(), factor);

        // Create collector for this factor
        Duration windowSize = factor.getWindow() != null ? factor.getWindow().getSize() : Duration.ofMinutes(5);
        Duration triggerInterval = factor.getWindow() != null && factor.getWindow().getTrigger() != null
                ? factor.getWindow().getTrigger().getInterval()
                : Duration.ofMinutes(1);

        SnapshotCollector collector = new SnapshotCollector(windowSize, triggerInterval);
        collector.setOnWindowReady((groupName, windowData) ->
                calculateFactor(factor, groupName, windowData));
        collectors.put(factor.getName(), collector);

        log.info("Registered cross-sectional factor: {}", factor.getName());
    }

    /**
     * Check if a factor is cross-sectional
     */
    public boolean isCrossSectional(FactorDefinition factor) {
        if (factor.getSymbolScope() == null) {
            return false;
        }
        return factor.getSymbolScope().getType() == SymbolScope.ScopeType.CROSS_SECTIONAL;
    }

    /**
     * Process a snapshot for all registered cross-sectional factors
     */
    public void processSnapshot(Snapshot snapshot) {
        for (Map.Entry<String, FactorDefinition> entry : factors.entrySet()) {
            String factorName = entry.getKey();
            FactorDefinition factor = entry.getValue();

            String groupName = factor.getSymbolScope().getSymbolGroup();
            SnapshotCollector collector = collectors.get(factorName);

            if (collector != null) {
                collector.collect(snapshot, groupName);
            }
        }
    }

    /**
     * Force calculation for a factor at given timestamp
     */
    public Map<String, CrossSectionalResult> forceCalculate(String factorName,
                                                             LocalDateTime timestamp) {
        FactorDefinition factor = factors.get(factorName);
        SnapshotCollector collector = collectors.get(factorName);

        if (factor == null || collector == null) {
            log.warn("Factor {} not found", factorName);
            return Collections.emptyMap();
        }

        String groupName = factor.getSymbolScope().getSymbolGroup();
        Map<String, Snapshot> snapshots = collector.getSnapshots(groupName, timestamp);

        if (snapshots.isEmpty()) {
            log.warn("No snapshots available for factor {} at {}", factorName, timestamp);
            return Collections.emptyMap();
        }

        SnapshotCollector.WindowData windowData = new SnapshotCollector.WindowData(
                timestamp, timestamp.plus(Duration.ofMinutes(5)), snapshots);

        return calculateFactor(factor, groupName, windowData);
    }

    /**
     * Calculate factor for collected window data
     */
    private Map<String, CrossSectionalResult> calculateFactor(FactorDefinition factor,
                                                               String groupName,
                                                               SnapshotCollector.WindowData windowData) {
        String factorName = factor.getName();
        LocalDateTime timestamp = windowData.getWindowStart();
        Map<String, Snapshot> snapshots = windowData.getSnapshots();

        log.info("Calculating cross-sectional factor {} for {} symbols at {}",
                 factorName, snapshots.size(), timestamp);

        // Create context
        CrossSectionalContext context = new CrossSectionalContext(
                timestamp, factorName, groupName, snapshots);

        // Step 1: Calculate raw value for each symbol
        String expression = factor.getExpression();
        ParsedExpression parsed = parseExpression(expression);

        for (Map.Entry<String, Snapshot> entry : snapshots.entrySet()) {
            String symbol = entry.getKey();
            Snapshot snapshot = entry.getValue();

            BigDecimal rawValue = evaluateInnerExpression(parsed.getInnerExpression(), snapshot);
            context.setRawValue(symbol, rawValue);
        }

        // Step 2: Apply aggregate function (e.g., RANK)
        AggregateFunction aggregateFunc = functionRegistry.get(parsed.getFunctionName());
        if (aggregateFunc == null) {
            log.error("Unknown aggregate function: {}", parsed.getFunctionName());
            return Collections.emptyMap();
        }

        Map<String, BigDecimal> aggregatedValues = aggregateFunc.apply(context.getRawValues());

        // Step 3: Build results
        int totalSymbols = snapshots.size();
        Map<String, CrossSectionalResult> results = new HashMap<>();

        for (Map.Entry<String, BigDecimal> entry : aggregatedValues.entrySet()) {
            String symbol = entry.getKey();
            BigDecimal aggregatedValue = entry.getValue();
            BigDecimal rawValue = context.getRawValue(symbol);

            // For RANK function, the aggregated value is the rank
            int rank = aggregatedValue.intValue();

            CrossSectionalResult result = CrossSectionalResult.builder()
                    .symbol(symbol)
                    .factorName(factorName)
                    .timestamp(timestamp)
                    .rawValue(rawValue)
                    .rank(rank)
                    .totalSymbols(totalSymbols)
                    .percentile(CrossSectionalResult.calculatePercentile(rank, totalSymbols))
                    .normalizedRank(CrossSectionalResult.calculateNormalizedRank(rank, totalSymbols))
                    .build();

            results.put(symbol, result);
            context.setResult(symbol, result);
        }

        // Step 4: Store results
        resultStore.putAll(factorName, timestamp, results);

        log.info("Completed calculation for factor {}: {} results", factorName, results.size());

        return results;
    }

    /**
     * Parse expression to extract function name and inner expression
     * e.g., "RANK(($lastPrice - $prevPrice) / $prevPrice)" ->
     *       functionName="RANK", innerExpression="($lastPrice - $prevPrice) / $prevPrice"
     */
    private ParsedExpression parseExpression(String expression) {
        Matcher matcher = FUNCTION_PATTERN.matcher(expression.trim());
        if (matcher.matches()) {
            return new ParsedExpression(matcher.group(1), matcher.group(2));
        }
        // No function wrapper, treat as raw expression with default RANK
        return new ParsedExpression("RANK", expression);
    }

    /**
     * Evaluate inner expression for a single snapshot
     */
    private BigDecimal evaluateInnerExpression(String expression, Snapshot snapshot) {
        try {
            String result = expression;

            // Replace snapshot fields
            if (snapshot.getLastPrice() != null) {
                result = result.replace("$lastPrice", snapshot.getLastPrice().toString());
            }
            if (snapshot.getVolume() != null) {
                result = result.replace("$volume", snapshot.getVolume().toString());
            }
            if (snapshot.getTurnover() != null) {
                result = result.replace("$turnover", snapshot.getTurnover().toString());
            }
            if (snapshot.getVwap() != null) {
                result = result.replace("$vwap", snapshot.getVwap().toString());
            }
            if (snapshot.getOpenPrice() != null) {
                result = result.replace("$openPrice", snapshot.getOpenPrice().toString());
            }
            if (snapshot.getHighPrice() != null) {
                result = result.replace("$highPrice", snapshot.getHighPrice().toString());
            }
            if (snapshot.getLowPrice() != null) {
                result = result.replace("$lowPrice", snapshot.getLowPrice().toString());
            }
            if (snapshot.getClosePrice() != null) {
                result = result.replace("$closePrice", snapshot.getClosePrice().toString());
            }

            // Handle bid/ask prices
            if (snapshot.getBidPrices() != null && snapshot.getBidPrices().length > 0) {
                result = result.replace("$bid1", snapshot.getBidPrices()[0].toString());
            }
            if (snapshot.getAskPrices() != null && snapshot.getAskPrices().length > 0) {
                result = result.replace("$ask1", snapshot.getAskPrices()[0].toString());
            }

            // Simple arithmetic evaluation
            return evaluateArithmetic(result);
        } catch (Exception e) {
            log.error("Failed to evaluate expression '{}' for symbol {}",
                      expression, snapshot.getSymbol(), e);
            return null;
        }
    }

    /**
     * Simple arithmetic expression evaluator
     * Supports +, -, *, / and parentheses
     */
    private BigDecimal evaluateArithmetic(String expression) {
        try {
            // Remove spaces
            expression = expression.replaceAll("\\s+", "");

            // Handle parentheses recursively
            while (expression.contains("(")) {
                int start = expression.lastIndexOf("(");
                int end = expression.indexOf(")", start);
                if (end == -1) {
                    throw new IllegalArgumentException("Mismatched parentheses");
                }
                String inner = expression.substring(start + 1, end);
                BigDecimal innerResult = evaluateArithmetic(inner);
                expression = expression.substring(0, start) +
                             innerResult.toPlainString() +
                             expression.substring(end + 1);
            }

            // Handle addition and subtraction (left to right, lower precedence)
            int addIdx = findOperator(expression, '+');
            int subIdx = findOperator(expression, '-');

            if (addIdx > 0 || subIdx > 0) {
                int opIdx = Math.max(addIdx, subIdx);
                if (addIdx > 0 && subIdx > 0) {
                    opIdx = Math.max(addIdx, subIdx);  // rightmost for left-to-right
                }

                String left = expression.substring(0, opIdx);
                String right = expression.substring(opIdx + 1);
                char op = expression.charAt(opIdx);

                BigDecimal leftVal = evaluateArithmetic(left);
                BigDecimal rightVal = evaluateArithmetic(right);

                return op == '+' ? leftVal.add(rightVal) : leftVal.subtract(rightVal);
            }

            // Handle multiplication and division (left to right, higher precedence)
            int mulIdx = findOperator(expression, '*');
            int divIdx = findOperator(expression, '/');

            if (mulIdx > 0 || divIdx > 0) {
                int opIdx = Math.max(mulIdx, divIdx);

                String left = expression.substring(0, opIdx);
                String right = expression.substring(opIdx + 1);
                char op = expression.charAt(opIdx);

                BigDecimal leftVal = evaluateArithmetic(left);
                BigDecimal rightVal = evaluateArithmetic(right);

                if (op == '*') {
                    return leftVal.multiply(rightVal);
                } else {
                    return leftVal.divide(rightVal, 10, RoundingMode.HALF_UP);
                }
            }

            // Just a number
            return new BigDecimal(expression);
        } catch (Exception e) {
            log.error("Failed to evaluate arithmetic expression: {}", expression, e);
            return BigDecimal.ZERO;
        }
    }

    /**
     * Find operator index, skipping negative numbers
     */
    private int findOperator(String expr, char op) {
        for (int i = expr.length() - 1; i > 0; i--) {
            if (expr.charAt(i) == op) {
                // Make sure it's not a negative sign (e.g., "3*-2")
                char prevChar = expr.charAt(i - 1);
                if (op == '-' && (prevChar == '*' || prevChar == '/' || prevChar == '+' || prevChar == '-')) {
                    continue;
                }
                return i;
            }
        }
        return -1;
    }

    /**
     * Get result for a symbol
     */
    public CrossSectionalResult getResult(String factorName, LocalDateTime timestamp, String symbol) {
        return resultStore.get(factorName, timestamp, symbol);
    }

    /**
     * Get rank for a symbol
     */
    public Integer getRank(String factorName, LocalDateTime timestamp, String symbol) {
        return resultStore.getRank(factorName, timestamp, symbol);
    }

    /**
     * Clear old data
     */
    public void clearBefore(LocalDateTime before) {
        resultStore.clearBefore(before);
        for (SnapshotCollector collector : collectors.values()) {
            collector.clearOldWindows(before);
        }
    }

    /**
     * Parsed expression holder
     */
    @Getter
    private static class ParsedExpression {
        private final String functionName;
        private final String innerExpression;

        public ParsedExpression(String functionName, String innerExpression) {
            this.functionName = functionName;
            this.innerExpression = innerExpression;
        }
    }
}
