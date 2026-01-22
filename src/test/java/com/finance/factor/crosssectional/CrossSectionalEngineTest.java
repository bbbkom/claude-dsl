package com.finance.factor.crosssectional;

import com.finance.factor.data.Snapshot;
import com.finance.factor.model.FactorDefinition;
import com.finance.factor.model.SymbolScope;
import com.finance.factor.model.WindowConfig;
import com.finance.factor.model.TriggerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CrossSectionalEngine
 */
class CrossSectionalEngineTest {

    private CrossSectionalEngine engine;
    private LocalDateTime testTime;

    @BeforeEach
    void setUp() {
        engine = new CrossSectionalEngine();
        testTime = LocalDateTime.of(2024, 1, 15, 10, 0, 0);

        // Register a symbol group
        engine.getGroupRegistry().registerGroup(
                SymbolGroup.builder()
                        .name("TECH_SECTOR")
                        .description("Technology sector stocks")
                        .symbols(Set.of("AAPL", "GOOG", "MSFT", "META"))
                        .build()
        );
    }

    @Test
    void testRankCalculation() {
        // Create a cross-sectional factor
        FactorDefinition factor = FactorDefinition.builder()
                .name("price_rank")
                .description("Rank by last price")
                .type(FactorDefinition.FactorType.SNAPSHOT_BASED)
                .expression("RANK($lastPrice)")
                .symbolScope(SymbolScope.builder()
                        .type(SymbolScope.ScopeType.CROSS_SECTIONAL)
                        .symbolGroup("TECH_SECTOR")
                        .build())
                .window(WindowConfig.builder()
                        .type(WindowConfig.WindowType.TUMBLING)
                        .size(Duration.ofMinutes(5))
                        .trigger(TriggerConfig.builder()
                                .type(TriggerConfig.TriggerType.TIME_BASED)
                                .interval(Duration.ofSeconds(30))
                                .build())
                        .build())
                .build();

        engine.registerFactor(factor);

        // Create snapshots with different prices
        // GOOG: 150 (highest) -> rank 1
        // AAPL: 120 -> rank 2
        // META: 100 -> rank 3
        // MSFT: 80 (lowest) -> rank 4
        Snapshot googSnapshot = Snapshot.builder()
                .symbol("GOOG")
                .timestamp(testTime)
                .lastPrice(new BigDecimal("150.00"))
                .build();

        Snapshot aaplSnapshot = Snapshot.builder()
                .symbol("AAPL")
                .timestamp(testTime)
                .lastPrice(new BigDecimal("120.00"))
                .build();

        Snapshot metaSnapshot = Snapshot.builder()
                .symbol("META")
                .timestamp(testTime)
                .lastPrice(new BigDecimal("100.00"))
                .build();

        Snapshot msftSnapshot = Snapshot.builder()
                .symbol("MSFT")
                .timestamp(testTime)
                .lastPrice(new BigDecimal("80.00"))
                .build();

        // Process all snapshots
        engine.processSnapshot(googSnapshot);
        engine.processSnapshot(aaplSnapshot);
        engine.processSnapshot(metaSnapshot);
        engine.processSnapshot(msftSnapshot);

        // Force calculation
        Map<String, CrossSectionalResult> results = engine.forceCalculate("price_rank", testTime);

        // Verify results
        assertEquals(4, results.size());

        // GOOG should be rank 1 (highest price, descending order)
        CrossSectionalResult googResult = results.get("GOOG");
        assertNotNull(googResult);
        assertEquals(1, googResult.getRank());
        assertEquals(new BigDecimal("150.00"), googResult.getRawValue());

        // AAPL should be rank 2
        CrossSectionalResult aaplResult = results.get("AAPL");
        assertNotNull(aaplResult);
        assertEquals(2, aaplResult.getRank());

        // META should be rank 3
        CrossSectionalResult metaResult = results.get("META");
        assertNotNull(metaResult);
        assertEquals(3, metaResult.getRank());

        // MSFT should be rank 4 (lowest price)
        CrossSectionalResult msftResult = results.get("MSFT");
        assertNotNull(msftResult);
        assertEquals(4, msftResult.getRank());

        // Verify percentiles
        // Rank 1 of 4 -> percentile = (4-1)/(4-1) = 1.0
        assertEquals(0, googResult.getPercentile().compareTo(new BigDecimal("1.0000")));
        // Rank 4 of 4 -> percentile = (4-4)/(4-1) = 0.0
        assertEquals(0, msftResult.getPercentile().compareTo(new BigDecimal("0.0000")));
    }

    @Test
    void testMomentumRank() {
        // Create a momentum factor: (lastPrice - openPrice) / openPrice
        FactorDefinition factor = FactorDefinition.builder()
                .name("momentum_rank")
                .description("Rank by intraday momentum")
                .type(FactorDefinition.FactorType.SNAPSHOT_BASED)
                .expression("RANK(($lastPrice - $openPrice) / $openPrice)")
                .symbolScope(SymbolScope.builder()
                        .type(SymbolScope.ScopeType.CROSS_SECTIONAL)
                        .symbolGroup("TECH_SECTOR")
                        .build())
                .window(WindowConfig.builder()
                        .type(WindowConfig.WindowType.TUMBLING)
                        .size(Duration.ofMinutes(5))
                        .trigger(TriggerConfig.builder()
                                .type(TriggerConfig.TriggerType.TIME_BASED)
                                .interval(Duration.ofSeconds(30))
                                .build())
                        .build())
                .build();

        engine.registerFactor(factor);

        // Create snapshots with different momentum
        // AAPL: (110-100)/100 = 0.10 (10% up) -> rank 1
        // GOOG: (105-100)/100 = 0.05 (5% up) -> rank 2
        // META: (100-100)/100 = 0.00 (flat) -> rank 3
        // MSFT: (95-100)/100 = -0.05 (5% down) -> rank 4
        Snapshot aaplSnapshot = Snapshot.builder()
                .symbol("AAPL")
                .timestamp(testTime)
                .openPrice(new BigDecimal("100.00"))
                .lastPrice(new BigDecimal("110.00"))
                .build();

        Snapshot googSnapshot = Snapshot.builder()
                .symbol("GOOG")
                .timestamp(testTime)
                .openPrice(new BigDecimal("100.00"))
                .lastPrice(new BigDecimal("105.00"))
                .build();

        Snapshot metaSnapshot = Snapshot.builder()
                .symbol("META")
                .timestamp(testTime)
                .openPrice(new BigDecimal("100.00"))
                .lastPrice(new BigDecimal("100.00"))
                .build();

        Snapshot msftSnapshot = Snapshot.builder()
                .symbol("MSFT")
                .timestamp(testTime)
                .openPrice(new BigDecimal("100.00"))
                .lastPrice(new BigDecimal("95.00"))
                .build();

        // Process all snapshots
        engine.processSnapshot(aaplSnapshot);
        engine.processSnapshot(googSnapshot);
        engine.processSnapshot(metaSnapshot);
        engine.processSnapshot(msftSnapshot);

        // Force calculation
        Map<String, CrossSectionalResult> results = engine.forceCalculate("momentum_rank", testTime);

        // Verify ranks
        assertEquals(1, results.get("AAPL").getRank());  // 10% up, best
        assertEquals(2, results.get("GOOG").getRank());  // 5% up
        assertEquals(3, results.get("META").getRank());  // flat
        assertEquals(4, results.get("MSFT").getRank());  // 5% down, worst

        // Verify raw values (momentum)
        assertEquals(0, results.get("AAPL").getRawValue().compareTo(new BigDecimal("0.1")));
        assertEquals(0, results.get("MSFT").getRawValue().compareTo(new BigDecimal("-0.05")));
    }

    @Test
    void testTiedRanks() {
        FactorDefinition factor = FactorDefinition.builder()
                .name("tied_rank")
                .description("Rank with ties")
                .type(FactorDefinition.FactorType.SNAPSHOT_BASED)
                .expression("RANK($lastPrice)")
                .symbolScope(SymbolScope.builder()
                        .type(SymbolScope.ScopeType.CROSS_SECTIONAL)
                        .symbolGroup("TECH_SECTOR")
                        .build())
                .window(WindowConfig.builder()
                        .type(WindowConfig.WindowType.TUMBLING)
                        .size(Duration.ofMinutes(5))
                        .build())
                .build();

        engine.registerFactor(factor);

        // Create snapshots with tied prices
        // AAPL: 100 -> rank 1 (tied)
        // GOOG: 100 -> rank 1 (tied)
        // META: 80 -> rank 3
        // MSFT: 80 -> rank 3 (tied)
        Snapshot aaplSnapshot = Snapshot.builder()
                .symbol("AAPL")
                .timestamp(testTime)
                .lastPrice(new BigDecimal("100.00"))
                .build();

        Snapshot googSnapshot = Snapshot.builder()
                .symbol("GOOG")
                .timestamp(testTime)
                .lastPrice(new BigDecimal("100.00"))
                .build();

        Snapshot metaSnapshot = Snapshot.builder()
                .symbol("META")
                .timestamp(testTime)
                .lastPrice(new BigDecimal("80.00"))
                .build();

        Snapshot msftSnapshot = Snapshot.builder()
                .symbol("MSFT")
                .timestamp(testTime)
                .lastPrice(new BigDecimal("80.00"))
                .build();

        engine.processSnapshot(aaplSnapshot);
        engine.processSnapshot(googSnapshot);
        engine.processSnapshot(metaSnapshot);
        engine.processSnapshot(msftSnapshot);

        Map<String, CrossSectionalResult> results = engine.forceCalculate("tied_rank", testTime);

        // AAPL and GOOG should both be rank 1
        assertEquals(results.get("AAPL").getRank(), results.get("GOOG").getRank());
        assertEquals(1, results.get("AAPL").getRank());

        // META and MSFT should both be rank 3 (since ranks 1 and 2 are "used" by ties)
        assertEquals(results.get("META").getRank(), results.get("MSFT").getRank());
        assertEquals(3, results.get("META").getRank());
    }

    @Test
    void testResultStore() {
        FactorDefinition factor = FactorDefinition.builder()
                .name("store_test")
                .description("Test result store")
                .type(FactorDefinition.FactorType.SNAPSHOT_BASED)
                .expression("RANK($lastPrice)")
                .symbolScope(SymbolScope.builder()
                        .type(SymbolScope.ScopeType.CROSS_SECTIONAL)
                        .symbolGroup("TECH_SECTOR")
                        .build())
                .window(WindowConfig.builder()
                        .type(WindowConfig.WindowType.TUMBLING)
                        .size(Duration.ofMinutes(5))
                        .build())
                .build();

        engine.registerFactor(factor);

        Snapshot snapshot1 = Snapshot.builder()
                .symbol("AAPL")
                .timestamp(testTime)
                .lastPrice(new BigDecimal("100.00"))
                .build();

        Snapshot snapshot2 = Snapshot.builder()
                .symbol("GOOG")
                .timestamp(testTime)
                .lastPrice(new BigDecimal("150.00"))
                .build();

        engine.processSnapshot(snapshot1);
        engine.processSnapshot(snapshot2);
        engine.forceCalculate("store_test", testTime);

        // Query from result store
        Integer aaplRank = engine.getRank("store_test", testTime, "AAPL");
        Integer googRank = engine.getRank("store_test", testTime, "GOOG");

        assertEquals(2, aaplRank);  // Lower price, rank 2
        assertEquals(1, googRank);  // Higher price, rank 1

        // Query full result
        CrossSectionalResult aaplResult = engine.getResult("store_test", testTime, "AAPL");
        assertNotNull(aaplResult);
        assertEquals("AAPL", aaplResult.getSymbol());
        assertEquals("store_test", aaplResult.getFactorName());
        assertEquals(2, aaplResult.getTotalSymbols());
    }
}
