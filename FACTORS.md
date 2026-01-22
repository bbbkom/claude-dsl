# Factor Library - Complete List

This document provides a comprehensive overview of all 20 pre-defined factors included in the Factor DSL system.

## Market Microstructure Factors

### 1. Bid-Ask Spread
- **File**: `01_bid_ask_spread.yaml`
- **Description**: Measures the bid-ask spread as a percentage of mid price
- **Data Source**: Snapshot (Level-1)
- **Window**: 1-minute tumbling, event-based trigger
- **Use Case**: Liquidity measurement, transaction cost estimation
- **Formula**: `(Ask1 - Bid1) / ((Ask1 + Bid1) / 2)`

### 2. VWAP (Volume Weighted Average Price)
- **File**: `02_vwap.yaml`
- **Description**: Standard VWAP calculation
- **Data Source**: Snapshot
- **Window**: 5-minute tumbling, 1-minute trigger
- **Use Case**: Execution quality benchmark, algorithmic trading
- **Formula**: `Turnover / Volume`

### 3. Order Imbalance
- **File**: `04_order_imbalance.yaml`
- **Description**: Measures buying vs selling pressure in order book
- **Data Source**: Snapshot
- **Window**: 30-second tumbling, event-based trigger
- **Use Case**: Short-term price prediction, market pressure detection
- **Formula**: `(TotalBidVolume - TotalAskVolume) / (TotalBidVolume + TotalAskVolume)`

### 4. Market Depth Imbalance
- **File**: `14_market_depth.yaml`
- **Description**: Weighted order book depth across 5 levels
- **Data Source**: Snapshot
- **Window**: 1-minute tumbling, event-based trigger
- **Use Case**: Deep order book analysis, large order execution
- **Formula**: Weighted sum of depth imbalance across 5 levels

## Momentum Factors

### 5. Price Momentum (5-minute)
- **File**: `03_price_momentum.yaml`
- **Description**: Price change over 5 minutes
- **Data Source**: Snapshot
- **Window**: 5-minute sliding (1-minute slide)
- **Use Case**: Short-term trend following
- **Formula**: `(LastPrice - LastPrice_5m_ago) / LastPrice_5m_ago`

### 6. Cross-Sectional Momentum
- **File**: `16_cross_sectional_momentum.yaml`
- **Description**: Relative momentum ranking across sector
- **Data Source**: Snapshot
- **Window**: 30-minute tumbling
- **Symbol Scope**: Cross-sectional (all symbols in sector)
- **Use Case**: Stock selection, relative strength analysis
- **Formula**: `RANK((LastPrice - LastPrice_30m_ago) / LastPrice_30m_ago)`

### 7. Quote Slope
- **File**: `13_quote_slope.yaml`
- **Description**: Linear regression slope of mid-price over time
- **Data Source**: Snapshot
- **Window**: 3-minute sliding (30-second slide)
- **Use Case**: Short-term trend detection
- **Formula**: `LINREG_SLOPE((Bid1 + Ask1) / 2, Timestamp)`

## Volume Factors

### 8. Trade Intensity
- **File**: `05_trade_intensity.yaml`
- **Description**: Number of trades per minute
- **Data Source**: Trade ticks
- **Window**: 1-minute tumbling
- **Use Case**: Activity monitoring, liquidity proxy
- **Formula**: `COUNT(Trades)`

### 9. Buy-Sell Ratio
- **File**: `06_buy_sell_ratio.yaml`
- **Description**: Ratio of active buy to active sell volume
- **Data Source**: Trade ticks
- **Window**: 5-minute tumbling
- **Use Case**: Order flow analysis, directional bias
- **Formula**: `SUM(BuyVolume) / SUM(SellVolume)`

### 10. Large Trade Ratio
- **File**: `08_large_trade_ratio.yaml`
- **Description**: Proportion of volume from large trades
- **Data Source**: Trade ticks
- **Window**: 5-minute tumbling
- **Use Case**: Institutional activity detection
- **Formula**: `SUM(Volume WHERE Volume > Threshold) / SUM(Volume)`

### 11. Volume Shock
- **File**: `19_volume_shock.yaml`
- **Description**: Current volume vs historical average (z-score)
- **Data Source**: Snapshot
- **Window**: 1-hour sliding (5-minute slide)
- **Use Case**: Unusual activity detection, breakout signals
- **Formula**: `(Volume - AVG(Volume_1h)) / STDDEV(Volume_1h)`

## Volatility Factors

### 12. Realized Volatility (10-minute)
- **File**: `07_volatility.yaml`
- **Description**: Realized volatility using log returns
- **Data Source**: Snapshot
- **Window**: 10-minute sliding (1-minute slide)
- **Use Case**: Risk management, option pricing
- **Formula**: `STDDEV(LOG(LastPrice / LAG(LastPrice)))`

### 13. Price Range Ratio
- **File**: `09_price_range.yaml`
- **Description**: High-low range as percentage of open
- **Data Source**: Snapshot
- **Window**: 15-minute tumbling
- **Use Case**: Intraday volatility measure
- **Formula**: `(HighPrice - LowPrice) / OpenPrice`

## Technical Indicators

### 14. Relative Strength Index (RSI)
- **File**: `10_relative_strength.yaml`
- **Description**: Classic RSI over 14 periods
- **Data Source**: Snapshot
- **Window**: 14-minute sliding (1-minute slide)
- **Use Case**: Overbought/oversold detection
- **Formula**: `100 - (100 / (1 + (AVG(Gains) / AVG(Losses))))`
- **Parameters**: Overbought=70, Oversold=30

## Order Flow Factors

### 15. Order Cancellation Ratio
- **File**: `11_order_cancellation_ratio.yaml`
- **Description**: Proportion of cancelled orders
- **Data Source**: Order (Level-2)
- **Window**: 5-minute tumbling
- **Use Case**: Market manipulation detection, uncertainty measure
- **Formula**: `COUNT(Cancelled Orders) / COUNT(All Orders)`

### 16. Tick Direction Ratio
- **File**: `12_tick_direction.yaml`
- **Description**: Ratio of upticks in recent trades
- **Data Source**: Trade ticks
- **Window**: 100-tick count window
- **Use Case**: Short-term momentum, money flow
- **Formula**: `COUNT(Upticks) / COUNT(All Ticks)`

### 17. Trade Aggression Index
- **File**: `18_trade_aggression.yaml`
- **Description**: How far trades occur from mid-price
- **Data Source**: Trade + Snapshot
- **Window**: 2-minute tumbling (30-second trigger)
- **Use Case**: Buyer/seller initiative detection
- **Formula**: `AVG((TradePrice - MidPrice) / Spread)`

## Alpha Factors

### 18. Alpha Reversal
- **File**: `15_alpha_factor.yaml`
- **Description**: Mean reversion alpha using VWAP
- **Data Source**: Snapshot + Factor dependency
- **Dependencies**: VWAP factor
- **Window**: 10-minute sliding (1-minute slide)
- **Use Case**: Mean reversion trading strategy
- **Formula**: `(VWAP - LastPrice) / VWAP`

### 19. Liquidity Score
- **File**: `17_liquidity_score.yaml`
- **Description**: Composite liquidity measure
- **Data Source**: Snapshot + Multiple factor dependencies
- **Dependencies**: bid_ask_spread, trade_intensity
- **Window**: 5-minute tumbling
- **Use Case**: Execution quality, market impact estimation
- **Formula**: `0.4*NORM(Volume) + 0.3*(1-NORM(Spread)) + 0.3*NORM(Intensity)`

## Multi-Symbol Factors

### 20. Pair Correlation
- **File**: `20_pair_correlation.yaml`
- **Description**: Rolling correlation between two symbols
- **Data Source**: Snapshot
- **Window**: 30-minute sliding (5-minute slide)
- **Symbol Scope**: Pair trading (2 symbols)
- **Use Case**: Pairs trading strategy, hedging
- **Formula**: `CORRELATION(LastPrice[Symbol_A], LastPrice[Symbol_B])`

---

## Factor Categories Summary

| Category | Count | Files |
|----------|-------|-------|
| Market Microstructure | 4 | 01, 02, 04, 14 |
| Momentum | 3 | 03, 13, 16 |
| Volume | 4 | 05, 06, 08, 19 |
| Volatility | 2 | 07, 09 |
| Technical Indicators | 1 | 10 |
| Order Flow | 3 | 11, 12, 18 |
| Alpha/Composite | 2 | 15, 17 |
| Multi-Symbol | 1 | 20 |
| **Total** | **20** | |

## Data Source Usage

| Data Source | Factors |
|-------------|---------|
| Snapshot only | 12 factors |
| Trade only | 4 factors |
| Order only | 1 factor |
| Multiple sources | 3 factors |

## Window Type Distribution

| Window Type | Count |
|-------------|-------|
| Tumbling | 11 |
| Sliding | 8 |
| Tick Count | 1 |

## Dependency Chain

```
vwap (base)
  └── alpha_reversal (depends on vwap)

bid_ask_spread (base)
trade_intensity (base)
  └── liquidity_score (depends on both)
```

## Usage Examples

### Load Single Factor
```java
FactorDSLParser parser = new FactorDSLParser();
FactorDefinition spread = parser.parseFromFile("factors/01_bid_ask_spread.yaml");
```

### Load All Factors
```java
List<FactorDefinition> allFactors = parser.parseFromDirectory("src/main/resources/factors");
```

### Filter by Category
```java
// Get all momentum factors
List<FactorDefinition> momentumFactors = allFactors.stream()
    .filter(f -> f.getName().contains("momentum"))
    .collect(Collectors.toList());
```

## Extension Ideas

Additional factors you can implement using this framework:

1. **MACD** - Moving Average Convergence Divergence
2. **Bollinger Bands** - Volatility bands
3. **ATR** - Average True Range
4. **OBV** - On-Balance Volume
5. **Money Flow Index** - Volume-weighted RSI
6. **Ichimoku Cloud** - Japanese technical indicator
7. **Order Book Slope** - Price pressure from order book
8. **Kyle's Lambda** - Price impact measure
9. **Amihud Illiquidity** - Price impact of volume
10. **Roll Spread** - Spread estimator from prices
