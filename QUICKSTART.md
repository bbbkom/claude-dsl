# Quick Start Guide

This guide will help you get started with the Financial Factor DSL system in minutes.

## 1. Setup

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Build the Project
```bash
cd claude-dsl
mvn clean install
```

## 2. Run the Demo

```bash
mvn exec:java -Dexec.mainClass="com.finance.factor.FactorDemo"
```

This will:
- Load all 20 factor definitions from YAML files
- Process sample market data (Snapshot, Trade, Order)
- Calculate and display factor values

## 3. Your First Factor

### Create a Simple Factor (YAML)

Create `my_first_factor.yaml`:

```yaml
name: my_momentum
description: Simple 1-minute price momentum
type: SNAPSHOT_BASED

dataSources:
  - name: snapshot
    type: SNAPSHOT
    field: lastPrice

window:
  type: TUMBLING
  size: PT1M
  trigger:
    type: EVENT_BASED

symbolScope:
  type: SINGLE

expression: "$lastPrice"

outputType: SINGLE_VALUE
```

### Use It in Code

```java
import com.finance.factor.dsl.FactorDSLParser;
import com.finance.factor.engine.FactorEngine;
import com.finance.factor.engine.ExpressionCalculator;
import com.finance.factor.model.FactorDefinition;
import com.finance.factor.data.Snapshot;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class MyFirstFactor {
    public static void main(String[] args) throws Exception {
        // 1. Create engine
        FactorEngine engine = new FactorEngine();
        engine.registerCalculator(new ExpressionCalculator());

        // 2. Load factor
        FactorDSLParser parser = new FactorDSLParser();
        FactorDefinition factor = parser.parseFromFile("my_first_factor.yaml");
        engine.registerFactor(factor);

        // 3. Create market data
        Snapshot snapshot = Snapshot.builder()
            .symbol("AAPL")
            .timestamp(LocalDateTime.now())
            .lastPrice(new BigDecimal("150.25"))
            .build();

        // 4. Calculate
        var results = engine.processSnapshot(snapshot);
        System.out.println("Momentum: " + results.get("my_momentum"));
    }
}
```

## 4. Common Patterns

### Pattern 1: Simple Snapshot Factor

```yaml
name: simple_return
type: SNAPSHOT_BASED
dataSources:
  - name: snapshot
    type: SNAPSHOT
    field: lastPrice,openPrice
expression: "($lastPrice - $openPrice) / $openPrice"
symbolScope:
  type: SINGLE
outputType: SINGLE_VALUE
```

### Pattern 2: Time Window Aggregation

```yaml
name: avg_volume_5m
type: SNAPSHOT_BASED
dataSources:
  - name: snapshot
    type: SNAPSHOT
    field: volume
window:
  type: TUMBLING
  size: PT5M          # 5 minutes
  trigger:
    type: TIME_BASED
    interval: PT1M    # Calculate every minute
expression: "AVG($volume)"
symbolScope:
  type: SINGLE
outputType: SINGLE_VALUE
```

### Pattern 3: Factor with Dependency

```yaml
# First define base factor
name: sma_price
type: SNAPSHOT_BASED
dataSources:
  - name: snapshot
    type: SNAPSHOT
    field: lastPrice
window:
  type: SLIDING
  size: PT10M
  slide: PT1M
expression: "AVG($lastPrice)"
outputType: SINGLE_VALUE

---
# Then define dependent factor
name: price_deviation
type: COMPOSITE
dataSources:
  - name: snapshot
    type: SNAPSHOT
    field: lastPrice
dependencies:
  - sma_price
expression: "$lastPrice - $factor(sma_price)"
outputType: SINGLE_VALUE
```

### Pattern 4: Multi-Symbol Cross-Sectional

```yaml
name: sector_relative_strength
type: SNAPSHOT_BASED
dataSources:
  - name: snapshot
    type: SNAPSHOT
    field: lastPrice
window:
  type: TUMBLING
  size: PT30M
symbolScope:
  type: CROSS_SECTIONAL
  symbolGroup: TECH_SECTOR
expression: "RANK($lastPrice / $lastPrice_30m_ago)"
outputType: CROSS_SECTIONAL
```

### Pattern 5: Trade-Based Factor

```yaml
name: buy_pressure
type: TRADE_BASED
dataSources:
  - name: trade
    type: TRADE
    field: volume,direction
window:
  type: TUMBLING
  size: PT5M
expression: "SUM($volume WHERE direction=BUY) / SUM($volume)"
outputType: SINGLE_VALUE
```

## 5. Programmatic Factor Definition

You can also define factors in code:

```java
import com.finance.factor.dsl.FactorBuilder;
import com.finance.factor.model.FactorDefinition;
import com.finance.factor.model.DataSource;
import java.time.Duration;

FactorDefinition factor = FactorBuilder.factor("my_spread")
    .description("Bid-ask spread factor")
    .type(FactorDefinition.FactorType.SNAPSHOT_BASED)
    .addDataSource(DataSource.DataType.SNAPSHOT, "snapshot", "bidPrices,askPrices")
    .tumblingWindow(Duration.ofMinutes(1))
    .eventTrigger()
    .singleSymbol()
    .expression("($ask1 - $bid1)")
    .outputType(FactorDefinition.OutputType.SINGLE_VALUE)
    .parameter("unit", "price")
    .build();

engine.registerFactor(factor);
```

## 6. Processing Different Data Types

### Snapshot Data
```java
Snapshot snapshot = Snapshot.builder()
    .symbol("AAPL")
    .timestamp(LocalDateTime.now())
    .lastPrice(new BigDecimal("150.25"))
    .volume(1000000L)
    .bidPrices(new BigDecimal[]{new BigDecimal("150.20")})
    .askPrices(new BigDecimal[]{new BigDecimal("150.30")})
    .build();

Map<String, Object> results = engine.processSnapshot(snapshot);
```

### Trade Data
```java
Trade trade = Trade.builder()
    .symbol("AAPL")
    .timestamp(LocalDateTime.now())
    .price(new BigDecimal("150.25"))
    .volume(1000L)
    .direction(Trade.TradeDirection.BUY)
    .build();

Map<String, Object> results = engine.processTrade(trade);
```

### Order Data
```java
Order order = Order.builder()
    .symbol("AAPL")
    .timestamp(LocalDateTime.now())
    .side(Order.OrderSide.BUY)
    .price(new BigDecimal("150.20"))
    .volume(500L)
    .status(Order.OrderStatus.NEW)
    .build();

Map<String, Object> results = engine.processOrder(order);
```

## 7. Loading Multiple Factors

```java
FactorDSLParser parser = new FactorDSLParser();
List<FactorDefinition> factors = parser.parseFromDirectory("src/main/resources/factors");

for (FactorDefinition factor : factors) {
    engine.registerFactor(factor);
    System.out.println("Loaded: " + factor.getName());
}
```

## 8. Working with Results

```java
Map<String, Object> results = engine.processSnapshot(snapshot);

// Get specific factor
Object spread = results.get("bid_ask_spread");

// Iterate all results
results.forEach((name, value) -> {
    System.out.println(name + " = " + value);
});

// Filter results
results.entrySet().stream()
    .filter(e -> e.getKey().contains("momentum"))
    .forEach(e -> System.out.println(e.getKey() + " = " + e.getValue()));
```

## 9. Time Window Configurations

### Duration Format (ISO-8601)
- `PT1S` - 1 second
- `PT30S` - 30 seconds
- `PT1M` - 1 minute
- `PT5M` - 5 minutes
- `PT1H` - 1 hour
- `P1D` - 1 day

### Window Types

#### Tumbling Window (Non-overlapping)
```yaml
window:
  type: TUMBLING
  size: PT5M
```

#### Sliding Window (Overlapping)
```yaml
window:
  type: SLIDING
  size: PT10M      # Window size
  slide: PT1M      # Slide interval
```

#### Tick Count Window
```yaml
window:
  type: TICK_COUNT
  tickCount: 100
```

### Trigger Types

#### Time-Based
```yaml
trigger:
  type: TIME_BASED
  interval: PT1M    # Calculate every minute
```

#### Event-Based
```yaml
trigger:
  type: EVENT_BASED  # Calculate on every event
```

## 10. Testing Your Factors

```java
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

@Test
void testMyFactor() {
    FactorEngine engine = new FactorEngine();
    engine.registerCalculator(new ExpressionCalculator());

    FactorDefinition factor = FactorBuilder.factor("test")
        .type(FactorDefinition.FactorType.SNAPSHOT_BASED)
        .addDataSource(DataSource.DataType.SNAPSHOT, "snapshot", "lastPrice")
        .expression("$lastPrice")
        .singleSymbol()
        .outputType(FactorDefinition.OutputType.SINGLE_VALUE)
        .build();

    engine.registerFactor(factor);

    Snapshot snapshot = Snapshot.builder()
        .symbol("TEST")
        .timestamp(LocalDateTime.now())
        .lastPrice(new BigDecimal("100.00"))
        .build();

    Map<String, Object> results = engine.processSnapshot(snapshot);

    assertNotNull(results.get("test"));
}
```

## 11. Next Steps

1. **Explore the 20 example factors** in `src/main/resources/factors/`
2. **Read FACTORS.md** for detailed factor documentation
3. **Customize expressions** to fit your trading strategies
4. **Add custom calculators** for advanced logic
5. **Integrate with real data feeds** (e.g., WebSocket, Kafka)
6. **Build backtesting** framework using historical data
7. **Deploy to production** with proper monitoring

## 12. Common Issues

### Issue: Factor not calculating
- Check if the required data source fields are present
- Verify expression syntax
- Check logs for errors

### Issue: Dependency errors
- Ensure dependent factors are registered first
- Check for circular dependencies
- Verify factor names match exactly

### Issue: Window not triggering
- Check trigger configuration
- Ensure data timestamps are correct
- Verify window size is appropriate

## 13. Best Practices

1. **Start simple** - Test with basic expressions first
2. **Use descriptive names** - Factor names should be self-explanatory
3. **Document parameters** - Add parameters to YAML for clarity
4. **Test thoroughly** - Write unit tests for custom factors
5. **Monitor performance** - Use appropriate window sizes
6. **Cache wisely** - Clear cache periodically for long-running systems
7. **Handle nulls** - Check for null data in expressions
8. **Version control** - Keep factor definitions in git

## Resources

- **README.md** - Full documentation
- **FACTORS.md** - Complete factor library reference
- **FactorDemo.java** - Working example code
- **Test files** - Unit test examples

Happy factor building! 🚀
