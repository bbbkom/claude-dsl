# System Architecture

## Overview

The Financial Factor DSL system is a layered architecture designed for calculating financial factors from market data.

```
┌─────────────────────────────────────────────────────────────┐
│                     User Interface Layer                    │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────┐  │
│  │ YAML Files   │  │ Java Builder │  │ REST API (future)│  │
│  │ (DSL)        │  │ API          │  │                  │  │
│  └──────────────┘  └──────────────┘  └──────────────────┘  │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                      DSL Parser Layer                        │
│  ┌──────────────────────────────────────────────────────┐   │
│  │ FactorDSLParser                                      │   │
│  │ - parseFromFile()                                    │   │
│  │ - parseFromString()                                  │   │
│  │ - parseFromDirectory()                               │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                    Model Definition Layer                    │
│  ┌────────────────┐ ┌────────────────┐ ┌────────────────┐  │
│  │FactorDefinition│ │  WindowConfig  │ │  SymbolScope   │  │
│  │ - name         │ │  - type        │ │  - type        │  │
│  │ - type         │ │  - size        │ │  - symbols     │  │
│  │ - dataSources  │ │  - trigger     │ │  - symbolGroup │  │
│  │ - dependencies │ └────────────────┘ └────────────────┘  │
│  │ - expression   │                                         │
│  └────────────────┘                                         │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                   Dependency Resolution Layer                │
│  ┌──────────────────────────────────────────────────────┐   │
│  │ DependencyGraph                                      │   │
│  │ - addFactor()                                        │   │
│  │ - getComputationOrder() [Topological Sort]          │   │
│  │ - detectCycles()                                     │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                    Execution Engine Layer                    │
│  ┌──────────────────────────────────────────────────────┐   │
│  │ FactorEngine                                         │   │
│  │ - processSnapshot()                                  │   │
│  │ - processTrade()                                     │   │
│  │ - processOrder()                                     │   │
│  │ - calculateFactor()                                  │   │
│  └──────────────────────────────────────────────────────┘   │
│           │                    │                             │
│           ▼                    ▼                             │
│  ┌─────────────────┐  ┌─────────────────────────┐          │
│  │ WindowManager   │  │ FactorContext           │          │
│  │ - getWindows()  │  │ - symbol, timestamp     │          │
│  │ - cleanup()     │  │ - data, factorResults   │          │
│  └─────────────────┘  └─────────────────────────┘          │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                    Calculator Layer                          │
│  ┌──────────────────────────────────────────────────────┐   │
│  │ FactorCalculator (Interface)                        │   │
│  │ - calculate()                                        │   │
│  │ - supports()                                         │   │
│  └──────────────────────────────────────────────────────┘   │
│                       │                                      │
│                       ▼                                      │
│  ┌──────────────────────────────────────────────────────┐   │
│  │ ExpressionCalculator (Implementation)                │   │
│  │ - replaceVariables()                                 │   │
│  │ - evaluateExpression()                               │   │
│  └──────────────────────────────────────────────────────┘   │
│                                                              │
│  [Extensible: Add custom calculators here]                  │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                      Data Model Layer                        │
│  ┌────────────────┐ ┌────────────────┐ ┌────────────────┐  │
│  │  Snapshot      │ │     Trade      │ │     Order      │  │
│  │  (Level-1)     │ │   (Tick Data)  │ │   (Level-2)    │  │
│  │                │ │                │ │                │  │
│  │ - lastPrice    │ │ - price        │ │ - price        │  │
│  │ - volume       │ │ - volume       │ │ - volume       │  │
│  │ - bid/ask[5]   │ │ - direction    │ │ - side         │  │
│  │ - vwap         │ │ - type         │ │ - status       │  │
│  └────────────────┘ └────────────────┘ └────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

## Component Interactions

### Data Flow

```
Market Data → Engine → Dependency Resolution → Window Management
                                    ↓
                             Factor Calculation
                                    ↓
                            Results Aggregation
                                    ↓
                              User Output
```

### Factor Calculation Pipeline

```
1. Data Ingestion
   ├─ Snapshot stream
   ├─ Trade stream
   └─ Order stream
          │
          ▼
2. Context Building
   ├─ Extract timestamp
   ├─ Extract symbol
   └─ Populate data map
          │
          ▼
3. Dependency Resolution
   ├─ Build dependency graph
   ├─ Topological sort
   └─ Detect cycles
          │
          ▼
4. Window Management
   ├─ Identify applicable windows
   ├─ Add data to windows
   └─ Trigger calculations
          │
          ▼
5. Factor Calculation
   ├─ For each factor in order:
   │   ├─ Check cache
   │   ├─ Find calculator
   │   ├─ Replace variables
   │   ├─ Evaluate expression
   │   └─ Store result
   └─ Handle dependencies
          │
          ▼
6. Result Aggregation
   └─ Return Map<FactorName, Value>
```

## Design Patterns Used

### 1. Builder Pattern
```java
FactorDefinition factor = FactorBuilder.factor("name")
    .description("...")
    .addDataSource(...)
    .build();
```

### 2. Strategy Pattern
```java
interface FactorCalculator {
    Object calculate(FactorDefinition, FactorContext);
    boolean supports(FactorType);
}
```

### 3. Factory Pattern
```java
FactorEngine finds appropriate calculator
based on factor type
```

### 4. Dependency Injection
```java
engine.registerCalculator(new ExpressionCalculator());
engine.registerFactor(factorDefinition);
```

## Module Dependencies

```
┌─────────────┐
│    model    │ ← Core data structures (no dependencies)
└─────────────┘
       ↑
       │
┌─────────────┐
│    data     │ ← Market data models (depends on: none)
└─────────────┘
       ↑
       │
┌─────────────┐      ┌─────────────┐
│     dsl     │ ←────│ dependency  │
└─────────────┘      └─────────────┘
       ↑                    ↑
       │                    │
       └────────┬───────────┘
                │
         ┌─────────────┐
         │   window    │
         └─────────────┘
                ↑
                │
         ┌─────────────┐
         │   engine    │ ← Main execution engine
         └─────────────┘
```

## Key Algorithms

### 1. Topological Sort (Dependency Resolution)

```
Algorithm: Kahn's Algorithm
Input: Directed graph of factor dependencies
Output: Linear ordering of factors

1. Calculate in-degree for each factor
2. Add all factors with in-degree 0 to queue
3. While queue not empty:
   - Remove factor from queue
   - Add to result list
   - For each dependent factor:
     - Decrease in-degree
     - If in-degree becomes 0, add to queue
4. If result.size != factors.size:
   - Throw CyclicDependencyException
```

### 2. Window Management

```
Tumbling Window:
- windowIndex = timestamp / windowSize
- start = windowIndex * windowSize
- end = start + windowSize

Sliding Window:
- For each slide interval:
  - start = currentTime - windowSize
  - end = currentTime
  - Create/update window

Tick Count Window:
- Maintain fixed-size buffer
- Calculate when buffer is full
```

## Extensibility Points

### 1. Custom Calculators
```java
public class MyCalculator implements FactorCalculator {
    @Override
    public Object calculate(FactorDefinition def, FactorContext ctx) {
        // Custom logic
    }
}
```

### 2. Custom Data Sources
```java
enum DataType {
    SNAPSHOT,
    TRADE,
    ORDER,
    CUSTOM_SOURCE  // Add here
}
```

### 3. Custom Window Types
```java
enum WindowType {
    TUMBLING,
    SLIDING,
    SESSION,
    TICK_COUNT,
    CUSTOM_WINDOW  // Add here
}
```

### 4. Custom Triggers
```java
enum TriggerType {
    TIME_BASED,
    EVENT_BASED,
    COUNT_BASED,
    HYBRID,
    CUSTOM_TRIGGER  // Add here
}
```

## Performance Considerations

### 1. Caching Strategy
```
Cache Key: factorName:timestamp
Cache Scope: Per symbol
Invalidation: Time-based or manual
```

### 2. Window Cleanup
```
Periodic cleanup of old windows
Configurable retention policy
Memory-conscious design
```

### 3. Parallel Processing (Future)
```
Process multiple symbols concurrently
Thread-safe window management
Lock-free data structures
```

## Security Considerations

### 1. Expression Evaluation
- Current: Simple string replacement
- Production: Use sandboxed expression engine
- Validate all inputs
- Limit expression complexity

### 2. Data Validation
- Validate YAML schema
- Check data types
- Handle null values
- Prevent injection attacks

## Scalability Path

### Current State: Single-Process
```
Single JVM
In-memory processing
Local caching
```

### Future: Distributed
```
┌──────────────┐    ┌──────────────┐    ┌──────────────┐
│   Kafka      │───▶│    Flink     │───▶│   Storage    │
│  (Ingestion) │    │ (Processing) │    │  (Results)   │
└──────────────┘    └──────────────┘    └──────────────┘
                           │
                           ▼
                    ┌──────────────┐
                    │    Redis     │
                    │   (Cache)    │
                    └──────────────┘
```

## Testing Strategy

### Unit Tests
- Test each component in isolation
- Mock dependencies
- Test edge cases

### Integration Tests
- Test factor calculation pipeline
- Test with real-like data
- Verify dependency resolution

### Performance Tests
- Benchmark factor calculation
- Memory profiling
- Latency measurements

## Monitoring & Observability

### Metrics (Future)
```
- Factors calculated per second
- Calculation latency per factor
- Cache hit ratio
- Window memory usage
- Error rates
```

### Logging
```
INFO: Factor registration
DEBUG: Calculation steps
WARN: Missing data
ERROR: Calculation failures
```

## Configuration Management

### Current
```yaml
# Factor definitions in YAML
# Engine configuration in code
```

### Future
```yaml
# application.yml
engine:
  cache:
    enabled: true
    ttl: 300
  window:
    cleanup_interval: 60
  processing:
    threads: 4
```

## Documentation Structure

```
README.md           - Main documentation
QUICKSTART.md       - Getting started guide
FACTORS.md          - Factor library reference
ARCHITECTURE.md     - This file
PROJECT_SUMMARY.md  - Project overview
```

---

**Last Updated**: 2026-01-18
**Version**: 1.0.0
