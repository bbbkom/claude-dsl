# Financial Factor DSL

A Java-based Domain-Specific Language (DSL) for defining and calculating financial factors with support for multi-symbol analysis, time windows, and factor dependencies.

## Features

- **YAML-based DSL** for declarative factor definitions
- **Multiple Data Sources**: Snapshot (Level-1), Trade, and Order (Level-2) data
- **Factor Dependencies**: Automatically resolve and calculate factors in correct order
- **Time Windows**: Tumbling, sliding, session, and tick-count based windows
- **Multi-Symbol Support**: Single symbol, multiple symbols, cross-sectional, and pair trading
- **Flexible Triggers**: Time-based, event-based, or hybrid triggering
- **Extensible Architecture**: Easy to add custom calculators and data sources

## Project Structure

```
factor-dsl/
├── src/main/java/com/finance/factor/
│   ├── data/              # Data models (Snapshot, Trade, Order)
│   ├── model/             # DSL model classes
│   ├── dsl/               # DSL parser and builder
│   ├── dependency/        # Dependency resolution
│   ├── window/            # Time window management
│   └── engine/            # Factor calculation engine
├── src/main/resources/
│   └── factors/           # 20 example factor definitions
└── pom.xml
```

## Quick Start

### 1. Build the Project

```bash
mvn clean install
```

### 2. Define a Factor using DSL

Create a YAML file (e.g., `my_factor.yaml`):

```yaml
name: bid_ask_spread
description: Bid-Ask spread as percentage of mid price
type: SNAPSHOT_BASED

dataSources:
  - name: snapshot
    type: SNAPSHOT
    field: ALL

window:
  type: TUMBLING
  size: PT1M
  trigger:
    type: EVENT_BASED

symbolScope:
  type: SINGLE

expression: "($ask1 - $bid1) / (($ask1 + $bid1) / 2)"

outputType: SINGLE_VALUE
```

### 3. Use in Code

```java
// Initialize engine
FactorEngine engine = new FactorEngine();
engine.registerCalculator(new ExpressionCalculator());

// Parse and register factors
FactorDSLParser parser = new FactorDSLParser();
FactorDefinition factor = parser.parseFromFile("factors/bid_ask_spread.yaml");
engine.registerFactor(factor);

// Process market data
Snapshot snapshot = Snapshot.builder()
    .symbol("AAPL")
    .timestamp(LocalDateTime.now())
    .bidPrices(new BigDecimal[]{new BigDecimal("150.10")})
    .askPrices(new BigDecimal[]{new BigDecimal("150.15")})
    .build();

Map<String, Object> results = engine.processSnapshot(snapshot);
System.out.println("Bid-Ask Spread: " + results.get("bid_ask_spread"));
```

## Data Models

### Snapshot (Level-1 Market Data)
- Price data: last, open, high, low, close
- Volume data: volume, turnover
- Order book: 5-level bid/ask prices and volumes
- VWAP, total bid/ask volumes

### Trade (Tick Data)
- Trade price, volume, amount
- Trade direction: BUY, SELL, NEUTRAL
- Trade type: NORMAL, BLOCK_TRADE, AUCTION

### Order (Level-2 Data)
- Order side: BUY, SELL
- Order type: LIMIT, MARKET, STOP, STOP_LIMIT
- Order status: NEW, PARTIALLY_FILLED, FILLED, CANCELLED, REJECTED

## DSL Components

### Factor Types
- `SNAPSHOT_BASED`: Based on market snapshot data
- `TRADE_BASED`: Based on trade tick data
- `ORDER_BASED`: Based on order book data
- `COMPOSITE`: Depends on other factors

### Window Types
- `TUMBLING`: Non-overlapping fixed windows
- `SLIDING`: Overlapping windows with slide interval
- `SESSION`: Session-based windows
- `TICK_COUNT`: Based on number of events

### Trigger Types
- `TIME_BASED`: Trigger at regular intervals
- `EVENT_BASED`: Trigger on each event
- `COUNT_BASED`: Trigger after N events
- `HYBRID`: Combination of time and event

### Symbol Scope
- `SINGLE`: Single symbol factor
- `MULTIPLE`: Specific list of symbols
- `CROSS_SECTIONAL`: All symbols in a group (for ranking/comparison)
- `PAIR`: Pair trading factors

## 20 Factor Examples

The project includes 20 ready-to-use factor definitions in `src/main/resources/factors/`:

1. **bid_ask_spread** - Bid-ask spread as percentage
2. **vwap** - Volume Weighted Average Price
3. **price_momentum_5m** - 5-minute price momentum
4. **order_imbalance** - Order book imbalance ratio
5. **trade_intensity** - Trades per minute
6. **buy_sell_ratio** - Buy/sell volume ratio
7. **realized_volatility_10m** - 10-minute realized volatility
8. **large_trade_ratio** - Large trade detection
9. **price_range_ratio** - High-low range percentage
10. **relative_strength_index** - RSI indicator
11. **order_cancellation_ratio** - Order cancellation rate
12. **tick_direction_ratio** - Uptick ratio
13. **quote_slope** - Price trend slope
14. **market_depth_imbalance** - 5-level depth imbalance
15. **alpha_reversal** - Mean reversion alpha (uses VWAP dependency)
16. **cross_sectional_momentum** - Relative momentum ranking
17. **liquidity_score** - Composite liquidity measure
18. **trade_aggression_index** - Trade aggression metric
19. **volume_shock** - Volume z-score
20. **pair_correlation** - Pair trading correlation

## Factor Dependencies

Factors can depend on other factors. The engine automatically:
- Resolves dependencies using topological sort
- Calculates factors in correct order
- Detects circular dependencies
- Caches results for efficiency

Example:
```yaml
name: alpha_reversal
type: COMPOSITE
dependencies:
  - vwap
expression: "($factor(vwap) - $lastPrice) / $factor(vwap)"
```

## Expression Syntax

The DSL supports simple expressions with variable substitution:

### Snapshot Variables
- `$lastPrice`, `$openPrice`, `$highPrice`, `$lowPrice`
- `$volume`, `$turnover`, `$vwap`
- `$bid1`, `$ask1` (first level bid/ask)
- `$totalBidVolume`, `$totalAskVolume`

### Trade Variables
- `$tradePrice`, `$tradeVolume`

### Order Variables
- `$orderPrice`, `$orderVolume`

### Factor References
- `$factor(factor_name)` - Reference another factor's result

### Functions (conceptual - extend ExpressionCalculator for full support)
- `AVG()`, `SUM()`, `COUNT()`, `STDDEV()`
- `MAX()`, `MIN()`, `MEDIAN()`
- `RANK()`, `NORMALIZE()`
- `LAG()`, `LEAD()`
- `CORRELATION()`, `LINREG_SLOPE()`

## Programmatic Factor Definition

You can also define factors programmatically:

```java
FactorDefinition factor = FactorBuilder.factor("my_momentum")
    .description("Custom momentum factor")
    .type(FactorDefinition.FactorType.SNAPSHOT_BASED)
    .addDataSource(DataSource.DataType.SNAPSHOT, "snapshot", "lastPrice")
    .slidingWindow(Duration.ofMinutes(5), Duration.ofMinutes(1))
    .timeTrigger(Duration.ofMinutes(1))
    .singleSymbol()
    .expression("($lastPrice - $lastPrice_5m) / $lastPrice_5m")
    .outputType(FactorDefinition.OutputType.SINGLE_VALUE)
    .build();
```

## Advanced Features

### Multi-Symbol Factors

Cross-sectional factors for ranking across multiple symbols:

```yaml
symbolScope:
  type: CROSS_SECTIONAL
  symbolGroup: SECTOR_ALL
expression: "RANK($lastPrice / AVG($lastPrice_30m))"
```

### Pair Trading Factors

Correlation and spread for pair trading:

```yaml
symbolScope:
  type: PAIR
  symbols: [AAPL, MSFT]
expression: "CORRELATION($lastPrice[AAPL], $lastPrice[MSFT])"
```

### Time Window Cleanup

Automatically clean up old windows:

```java
windowManager.cleanupOldWindows("my_factor", cutoffTime);
```

### Factor Caching

Results are cached per symbol and timestamp. Clear cache when needed:

```java
engine.clearCache();           // Clear all
engine.clearCache("AAPL");     // Clear specific symbol
```

## Extension Points

### Custom Calculators

Implement `FactorCalculator` interface:

```java
public class MyCustomCalculator implements FactorCalculator {
    @Override
    public Object calculate(FactorDefinition definition, FactorContext context) {
        // Your calculation logic
    }

    @Override
    public String getName() {
        return "custom";
    }

    @Override
    public boolean supports(FactorDefinition.FactorType type) {
        return type == FactorDefinition.FactorType.CUSTOM;
    }
}

engine.registerCalculator(new MyCustomCalculator());
```

### Custom Data Sources

Extend data models or add new data source types in `DataSource.DataType` enum.

## Performance Considerations

- Use appropriate window sizes to balance accuracy and memory
- Enable caching for frequently accessed factors
- Use tumbling windows instead of sliding when possible
- Batch process data when real-time calculation is not required
- Consider using time-based triggers with intervals instead of event-based for high-frequency data

## Production Recommendations

1. **Expression Engine**: Replace the simple expression evaluator with a robust engine like MVEL, JEXL, or Spring Expression Language (SpEL)
2. **Persistence**: Add database storage for factor definitions and results
3. **Streaming**: Integrate with streaming platforms (Kafka, Flink) for real-time processing
4. **Monitoring**: Add metrics and monitoring for factor calculation performance
5. **Validation**: Add schema validation for factor definitions
6. **Testing**: Comprehensive unit and integration tests for all factors
7. **Concurrency**: Add thread-safe concurrent processing for multiple symbols

## Dependencies

- Java 17+
- Lombok 1.18.30
- Jackson 2.16.0 (JSON/YAML parsing)
- SLF4J 2.0.9 (Logging)
- JUnit 5.10.1 (Testing)

## License

This is a demonstration project for educational purposes.

## Contributing

Feel free to extend this framework with:
- Additional factor examples
- More sophisticated calculators
- Integration with data providers
- Backtesting capabilities
- Risk management factors
