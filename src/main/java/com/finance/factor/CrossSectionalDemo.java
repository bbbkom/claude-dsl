package com.finance.factor;

import com.finance.factor.crosssectional.CrossSectionalEngine;
import com.finance.factor.crosssectional.CrossSectionalResult;
import com.finance.factor.crosssectional.SymbolGroup;
import com.finance.factor.data.Snapshot;
import com.finance.factor.engine.FactorEngine;
import com.finance.factor.model.FactorDefinition;
import com.finance.factor.model.SymbolScope;
import com.finance.factor.model.TriggerConfig;
import com.finance.factor.model.WindowConfig;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

/**
 * Demo showing cross-sectional RANK functionality
 */
public class CrossSectionalDemo {

    public static void main(String[] args) {
        System.out.println("=".repeat(60));
        System.out.println("Cross-Sectional RANK Factor Demo");
        System.out.println("=".repeat(60));

        // Create engine
        FactorEngine engine = new FactorEngine();
        CrossSectionalEngine csEngine = engine.getCrossSectionalEngine();

        // Step 1: Register symbol group
        System.out.println("\n[Step 1] Registering symbol group: TECH_SECTOR");
        csEngine.getGroupRegistry().registerGroup(
                SymbolGroup.builder()
                        .name("TECH_SECTOR")
                        .description("Technology sector stocks")
                        .symbols(Set.of("AAPL", "GOOG", "MSFT", "META"))
                        .build()
        );

        // Step 2: Register cross-sectional factor
        System.out.println("\n[Step 2] Registering cross-sectional momentum factor");
        FactorDefinition momentumFactor = FactorDefinition.builder()
                .name("momentum_rank")
                .description("Rank stocks by intraday momentum")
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
                                .interval(Duration.ofMinutes(1))
                                .build())
                        .build())
                .build();

        engine.registerFactor(momentumFactor);

        // Step 3: Simulate market data
        System.out.println("\n[Step 3] Simulating market data...");
        LocalDateTime timestamp = LocalDateTime.of(2024, 1, 15, 10, 0, 0);

        // AAPL: 10% up (best performer)
        Snapshot aaplSnapshot = Snapshot.builder()
                .symbol("AAPL")
                .timestamp(timestamp)
                .openPrice(new BigDecimal("100.00"))
                .lastPrice(new BigDecimal("110.00"))
                .build();

        // GOOG: 5% up
        Snapshot googSnapshot = Snapshot.builder()
                .symbol("GOOG")
                .timestamp(timestamp)
                .openPrice(new BigDecimal("150.00"))
                .lastPrice(new BigDecimal("157.50"))
                .build();

        // MSFT: flat
        Snapshot msftSnapshot = Snapshot.builder()
                .symbol("MSFT")
                .timestamp(timestamp)
                .openPrice(new BigDecimal("380.00"))
                .lastPrice(new BigDecimal("380.00"))
                .build();

        // META: 3% down (worst performer)
        Snapshot metaSnapshot = Snapshot.builder()
                .symbol("META")
                .timestamp(timestamp)
                .openPrice(new BigDecimal("350.00"))
                .lastPrice(new BigDecimal("339.50"))
                .build();

        // Process snapshots
        engine.processSnapshot(aaplSnapshot);
        engine.processSnapshot(googSnapshot);
        engine.processSnapshot(msftSnapshot);
        engine.processSnapshot(metaSnapshot);

        System.out.println("  Processed 4 snapshots:");
        System.out.println("    AAPL: $100.00 -> $110.00 (+10.0%)");
        System.out.println("    GOOG: $150.00 -> $157.50 (+5.0%)");
        System.out.println("    MSFT: $380.00 -> $380.00 (0.0%)");
        System.out.println("    META: $350.00 -> $339.50 (-3.0%)");

        // Step 4: Force calculate and show results
        System.out.println("\n[Step 4] Calculating cross-sectional RANK...");
        Map<String, CrossSectionalResult> results =
                csEngine.forceCalculate("momentum_rank", timestamp);

        // Step 5: Display results
        System.out.println("\n[Step 5] Results:");
        System.out.println("-".repeat(60));
        System.out.printf("%-8s | %-12s | %-6s | %-10s | %-12s%n",
                "Symbol", "Momentum", "Rank", "Percentile", "Normalized");
        System.out.println("-".repeat(60));

        results.entrySet().stream()
                .sorted((a, b) -> a.getValue().getRank().compareTo(b.getValue().getRank()))
                .forEach(entry -> {
                    CrossSectionalResult r = entry.getValue();
                    System.out.printf("%-8s | %+11.2f%% | %-6d | %-10.4f | %-12.4f%n",
                            r.getSymbol(),
                            r.getRawValue().multiply(new BigDecimal("100")),
                            r.getRank(),
                            r.getPercentile(),
                            r.getNormalizedRank());
                });
        System.out.println("-".repeat(60));

        // Step 6: Query individual results
        System.out.println("\n[Step 6] Querying individual results:");
        for (String symbol : new String[]{"AAPL", "GOOG", "MSFT", "META"}) {
            Integer rank = engine.getCrossSectionalRank("momentum_rank", timestamp, symbol);
            CrossSectionalResult result = engine.getCrossSectionalResult("momentum_rank", timestamp, symbol);
            System.out.printf("  %s: Rank=%d, Percentile=%.2f%n",
                    symbol, rank, result.getPercentile());
        }

        System.out.println("\n" + "=".repeat(60));
        System.out.println("Demo completed!");
        System.out.println("=".repeat(60));
    }
}
