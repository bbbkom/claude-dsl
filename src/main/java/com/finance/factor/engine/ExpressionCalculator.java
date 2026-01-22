package com.finance.factor.engine;

import com.finance.factor.data.Snapshot;
import com.finance.factor.data.Trade;
import com.finance.factor.data.Order;
import com.finance.factor.model.FactorDefinition;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Simple expression-based calculator for factors
 */
@Slf4j
public class ExpressionCalculator implements FactorCalculator {

    @Override
    public Object calculate(FactorDefinition definition, FactorContext context) {
        String expression = definition.getExpression();
        if (expression == null || expression.isEmpty()) {
            return null;
        }

        // Replace variables in expression
        String evaluatedExpression = replaceVariables(expression, context);

        // Evaluate expression (simplified - in production use a proper expression engine)
        return evaluateExpression(evaluatedExpression, context);
    }

    @Override
    public String getName() {
        return "expression";
    }

    @Override
    public boolean supports(FactorDefinition.FactorType type) {
        return true;  // Supports all types
    }

    /**
     * Replace variables in expression with actual values
     */
    private String replaceVariables(String expression, FactorContext context) {
        String result = expression;

        // Replace snapshot fields
        Snapshot snapshot = context.getData("snapshot");
        if (snapshot != null) {
            result = result.replace("$lastPrice", String.valueOf(snapshot.getLastPrice()));
            result = result.replace("$volume", String.valueOf(snapshot.getVolume()));
            result = result.replace("$turnover", String.valueOf(snapshot.getTurnover()));
            result = result.replace("$vwap", String.valueOf(snapshot.getVwap()));
            if (snapshot.getBidPrices() != null && snapshot.getBidPrices().length > 0) {
                result = result.replace("$bid1", String.valueOf(snapshot.getBidPrices()[0]));
            }
            if (snapshot.getAskPrices() != null && snapshot.getAskPrices().length > 0) {
                result = result.replace("$ask1", String.valueOf(snapshot.getAskPrices()[0]));
            }
        }

        // Replace trade fields
        Trade trade = context.getData("trade");
        if (trade != null) {
            result = result.replace("$tradePrice", String.valueOf(trade.getPrice()));
            result = result.replace("$tradeVolume", String.valueOf(trade.getVolume()));
        }

        // Replace order fields
        Order order = context.getData("order");
        if (order != null) {
            result = result.replace("$orderPrice", String.valueOf(order.getPrice()));
            result = result.replace("$orderVolume", String.valueOf(order.getVolume()));
        }

        // Replace factor dependencies
        Pattern factorPattern = Pattern.compile("\\$factor\\(([^)]+)\\)");
        Matcher matcher = factorPattern.matcher(result);
        while (matcher.find()) {
            String factorName = matcher.group(1);
            Object factorValue = context.getFactorResult(factorName);
            result = result.replace("$factor(" + factorName + ")", String.valueOf(factorValue));
        }

        // Replace cross-sectional rank references: $rank(factorName)
        Pattern rankPattern = Pattern.compile("\\$rank\\(([^)]+)\\)");
        Matcher rankMatcher = rankPattern.matcher(result);
        while (rankMatcher.find()) {
            String factorName = rankMatcher.group(1);
            Object rankValue = context.getCrossSectionalRank(factorName);
            result = result.replace("$rank(" + factorName + ")",
                    rankValue != null ? String.valueOf(rankValue) : "0");
        }

        // Replace cross-sectional percentile references: $percentile(factorName)
        Pattern percentilePattern = Pattern.compile("\\$percentile\\(([^)]+)\\)");
        Matcher percentileMatcher = percentilePattern.matcher(result);
        while (percentileMatcher.find()) {
            String factorName = percentileMatcher.group(1);
            Object percentileValue = context.getCrossSectionalPercentile(factorName);
            result = result.replace("$percentile(" + factorName + ")",
                    percentileValue != null ? String.valueOf(percentileValue) : "0");
        }

        return result;
    }

    /**
     * Simple expression evaluation (for demonstration)
     * In production, use a proper expression engine like MVEL, JEXL, or SpEL
     */
    private Object evaluateExpression(String expression, FactorContext context) {
        try {
            // Handle simple arithmetic operations
            if (expression.contains("/")) {
                String[] parts = expression.split("/");
                if (parts.length == 2) {
                    BigDecimal numerator = new BigDecimal(parts[0].trim());
                    BigDecimal denominator = new BigDecimal(parts[1].trim());
                    return numerator.divide(denominator, 6, RoundingMode.HALF_UP);
                }
            }

            if (expression.contains("*")) {
                String[] parts = expression.split("\\*");
                if (parts.length == 2) {
                    BigDecimal a = new BigDecimal(parts[0].trim());
                    BigDecimal b = new BigDecimal(parts[1].trim());
                    return a.multiply(b);
                }
            }

            if (expression.contains("+")) {
                String[] parts = expression.split("\\+");
                if (parts.length == 2) {
                    BigDecimal a = new BigDecimal(parts[0].trim());
                    BigDecimal b = new BigDecimal(parts[1].trim());
                    return a.add(b);
                }
            }

            if (expression.contains("-")) {
                String[] parts = expression.split("-");
                if (parts.length == 2) {
                    BigDecimal a = new BigDecimal(parts[0].trim());
                    BigDecimal b = new BigDecimal(parts[1].trim());
                    return a.subtract(b);
                }
            }

            // Try to parse as number
            return new BigDecimal(expression);
        } catch (Exception e) {
            log.error("Failed to evaluate expression: {}", expression, e);
            return null;
        }
    }
}
