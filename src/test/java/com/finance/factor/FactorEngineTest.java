package com.finance.factor;

import com.finance.factor.data.Snapshot;
import com.finance.factor.dsl.FactorBuilder;
import com.finance.factor.engine.ExpressionCalculator;
import com.finance.factor.engine.FactorEngine;
import com.finance.factor.model.DataSource;
import com.finance.factor.model.FactorDefinition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Factor Engine
 */
class FactorEngineTest {

    private FactorEngine engine;

    @BeforeEach
    void setUp() {
        engine = new FactorEngine();
        engine.registerCalculator(new ExpressionCalculator());
    }

    @Test
    void testSimpleFactorCalculation() {
        // Create a simple bid-ask spread factor
        FactorDefinition factor = FactorBuilder.factor("test_spread")
            .description("Test spread factor")
            .type(FactorDefinition.FactorType.SNAPSHOT_BASED)
            .addDataSource(DataSource.DataType.SNAPSHOT, "snapshot", "ALL")
            .singleSymbol()
            .expression("($ask1 - $bid1)")
            .outputType(FactorDefinition.OutputType.SINGLE_VALUE)
            .build();

        engine.registerFactor(factor);

        // Create test data
        Snapshot snapshot = Snapshot.builder()
            .symbol("TEST")
            .timestamp(LocalDateTime.now())
            .bidPrices(new BigDecimal[]{new BigDecimal("100.00")})
            .askPrices(new BigDecimal[]{new BigDecimal("100.10")})
            .build();

        // Process
        Map<String, Object> results = engine.processSnapshot(snapshot);

        // Verify
        assertNotNull(results);
        assertTrue(results.containsKey("test_spread"));
    }

    @Test
    void testFactorWithDependency() {
        // Create base factor
        FactorDefinition vwapFactor = FactorBuilder.factor("test_vwap")
            .type(FactorDefinition.FactorType.SNAPSHOT_BASED)
            .addDataSource(DataSource.DataType.SNAPSHOT, "snapshot", "turnover,volume")
            .singleSymbol()
            .expression("$turnover / $volume")
            .outputType(FactorDefinition.OutputType.SINGLE_VALUE)
            .build();

        // Create dependent factor
        FactorDefinition deviationFactor = FactorBuilder.factor("test_deviation")
            .type(FactorDefinition.FactorType.COMPOSITE)
            .addDataSource(DataSource.DataType.SNAPSHOT, "snapshot", "lastPrice")
            .addDependency("test_vwap")
            .singleSymbol()
            .expression("$lastPrice - $factor(test_vwap)")
            .outputType(FactorDefinition.OutputType.SINGLE_VALUE)
            .build();

        engine.registerFactor(vwapFactor);
        engine.registerFactor(deviationFactor);

        // Create test data
        Snapshot snapshot = Snapshot.builder()
            .symbol("TEST")
            .timestamp(LocalDateTime.now())
            .lastPrice(new BigDecimal("100.50"))
            .turnover(new BigDecimal("1000000"))
            .volume(10000L)
            .build();

        // Process
        Map<String, Object> results = engine.processSnapshot(snapshot);

        // Verify both factors were calculated
        assertNotNull(results);
        assertTrue(results.containsKey("test_vwap"));
        assertTrue(results.containsKey("test_deviation"));
    }

    @Test
    void testCacheClearing() {
        FactorDefinition factor = FactorBuilder.factor("test_cache")
            .type(FactorDefinition.FactorType.SNAPSHOT_BASED)
            .addDataSource(DataSource.DataType.SNAPSHOT, "snapshot", "lastPrice")
            .singleSymbol()
            .expression("$lastPrice")
            .outputType(FactorDefinition.OutputType.SINGLE_VALUE)
            .build();

        engine.registerFactor(factor);

        Snapshot snapshot = Snapshot.builder()
            .symbol("TEST")
            .timestamp(LocalDateTime.now())
            .lastPrice(new BigDecimal("100.00"))
            .build();

        // Calculate
        engine.processSnapshot(snapshot);

        // Clear cache
        assertDoesNotThrow(() -> engine.clearCache());
        assertDoesNotThrow(() -> engine.clearCache("TEST"));
    }
}
