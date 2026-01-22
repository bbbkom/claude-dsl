package com.finance.factor;

import com.finance.factor.data.Snapshot;
import com.finance.factor.data.Trade;
import com.finance.factor.data.Order;
import com.finance.factor.dsl.FactorDSLParser;
import com.finance.factor.engine.ExpressionCalculator;
import com.finance.factor.engine.FactorEngine;
import com.finance.factor.model.FactorDefinition;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Demo application showing how to use the Factor DSL system
 */
@Slf4j
public class FactorDemo {

    public static void main(String[] args) {
        log.info("=== Financial Factor DSL Demo ===\n");

        // Initialize the factor engine
        FactorEngine engine = new FactorEngine();
        engine.registerCalculator(new ExpressionCalculator());

        // Parse and register factors from YAML files
        FactorDSLParser parser = new FactorDSLParser();
        loadFactors(engine, parser);

        // Simulate market data
        log.info("\n=== Simulating Market Data ===");
        simulateMarketData(engine);

        log.info("\n=== Demo Complete ===");
    }

    /**
     * Load factor definitions from YAML files
     */
    private static void loadFactors(FactorEngine engine, FactorDSLParser parser) {
        log.info("Loading factor definitions...");

        String factorsDir = "src/main/resources/factors";
        File dir = new File(factorsDir);

        if (!dir.exists() || !dir.isDirectory()) {
            log.warn("Factors directory not found: {}", factorsDir);
            return;
        }

        File[] files = dir.listFiles((d, name) -> name.endsWith(".yaml"));
        if (files == null || files.length == 0) {
            log.warn("No factor files found in: {}", factorsDir);
            return;
        }

        int loaded = 0;
        for (File file : files) {
            try {
                FactorDefinition factor = parser.parseFromFile(file.getAbsolutePath());
                engine.registerFactor(factor);
                log.info("  ✓ Loaded: {} - {}", factor.getName(), factor.getDescription());
                loaded++;
            } catch (Exception e) {
                log.error("  ✗ Failed to load: {}", file.getName(), e);
            }
        }

        log.info("Loaded {} factors successfully\n", loaded);
    }

    /**
     * Simulate processing market data
     */
    private static void simulateMarketData(FactorEngine engine) {
        String symbol = "AAPL";
        LocalDateTime now = LocalDateTime.now();

        // Create sample snapshot data
        Snapshot snapshot = createSampleSnapshot(symbol, now);
        log.info("Processing snapshot for {}", symbol);
        log.info("  Last Price: {}", snapshot.getLastPrice());
        log.info("  Bid1: {}, Ask1: {}", snapshot.getBidPrices()[0], snapshot.getAskPrices()[0]);
        log.info("  Volume: {}", snapshot.getVolume());

        // Process snapshot and calculate factors
        Map<String, Object> snapshotResults = engine.processSnapshot(snapshot);
        printResults("Snapshot-based Factors", snapshotResults);

        // Create sample trade data
        Trade trade = createSampleTrade(symbol, now);
        log.info("\nProcessing trade for {}", symbol);
        log.info("  Trade Price: {}", trade.getPrice());
        log.info("  Trade Volume: {}", trade.getVolume());
        log.info("  Direction: {}", trade.getDirection());

        // Process trade and calculate factors
        Map<String, Object> tradeResults = engine.processTrade(trade);
        printResults("Trade-based Factors", tradeResults);

        // Create sample order data
        Order order = createSampleOrder(symbol, now);
        log.info("\nProcessing order for {}", symbol);
        log.info("  Order Price: {}", order.getPrice());
        log.info("  Order Volume: {}", order.getVolume());
        log.info("  Side: {}, Status: {}", order.getSide(), order.getStatus());

        // Process order and calculate factors
        Map<String, Object> orderResults = engine.processOrder(order);
        printResults("Order-based Factors", orderResults);
    }

    /**
     * Create sample snapshot data
     */
    private static Snapshot createSampleSnapshot(String symbol, LocalDateTime timestamp) {
        return Snapshot.builder()
            .symbol(symbol)
            .timestamp(timestamp)
            .lastPrice(new BigDecimal("150.25"))
            .openPrice(new BigDecimal("149.50"))
            .highPrice(new BigDecimal("151.00"))
            .lowPrice(new BigDecimal("149.00"))
            .closePrice(new BigDecimal("150.25"))
            .volume(1000000L)
            .turnover(new BigDecimal("150250000"))
            .bidPrices(new BigDecimal[]{
                new BigDecimal("150.20"),
                new BigDecimal("150.15"),
                new BigDecimal("150.10"),
                new BigDecimal("150.05"),
                new BigDecimal("150.00")
            })
            .askPrices(new BigDecimal[]{
                new BigDecimal("150.30"),
                new BigDecimal("150.35"),
                new BigDecimal("150.40"),
                new BigDecimal("150.45"),
                new BigDecimal("150.50")
            })
            .bidVolumes(new Long[]{5000L, 3000L, 2000L, 1500L, 1000L})
            .askVolumes(new Long[]{4500L, 2800L, 2200L, 1600L, 900L})
            .vwap(new BigDecimal("150.25"))
            .totalBidVolume(12500L)
            .totalAskVolume(12000L)
            .build();
    }

    /**
     * Create sample trade data
     */
    private static Trade createSampleTrade(String symbol, LocalDateTime timestamp) {
        return Trade.builder()
            .symbol(symbol)
            .timestamp(timestamp)
            .tradeId("TRD" + System.currentTimeMillis())
            .price(new BigDecimal("150.25"))
            .volume(1000L)
            .amount(new BigDecimal("150250"))
            .direction(Trade.TradeDirection.BUY)
            .type(Trade.TradeType.NORMAL)
            .build();
    }

    /**
     * Create sample order data
     */
    private static Order createSampleOrder(String symbol, LocalDateTime timestamp) {
        return Order.builder()
            .symbol(symbol)
            .timestamp(timestamp)
            .orderId("ORD" + System.currentTimeMillis())
            .side(Order.OrderSide.BUY)
            .type(Order.OrderType.LIMIT)
            .price(new BigDecimal("150.20"))
            .volume(500L)
            .remainingVolume(500L)
            .status(Order.OrderStatus.NEW)
            .build();
    }

    /**
     * Print calculation results
     */
    private static void printResults(String category, Map<String, Object> results) {
        if (results.isEmpty()) {
            log.info("\n{}: No factors calculated", category);
            return;
        }

        log.info("\n{}:", category);
        results.forEach((factorName, value) -> {
            if (value != null) {
                log.info("  {} = {}", factorName, value);
            }
        });
    }
}
