# Financial Factor DSL - Project Summary

## 项目概述 (Project Overview)

这是一个基于Java的金融因子DSL系统，支持通过YAML定义金融因子，具有因子依赖、定时窗口触发、多标的支持等特性。

A Java-based Financial Factor DSL system that supports defining financial factors through YAML, with features including factor dependencies, time window triggers, and multi-symbol support.

## 核心特性 (Core Features)

✅ **DSL定义** - YAML-based declarative factor definitions
✅ **多数据源** - Snapshot (Level-1), Trade, Order (Level-2)
✅ **因子依赖** - Automatic dependency resolution with topological sort
✅ **时间窗口** - Tumbling, Sliding, Session, Tick-count windows
✅ **多标的支持** - Single, Multiple, Cross-sectional, Pair trading
✅ **灵活触发** - Time-based, Event-based, Hybrid triggers
✅ **可扩展架构** - Easy to add custom calculators

## 项目结构 (Project Structure)

```
claude-dsl/
├── pom.xml                          # Maven配置
├── README.md                        # 完整文档
├── QUICKSTART.md                    # 快速入门指南
├── FACTORS.md                       # 因子库详细说明
├── PROJECT_SUMMARY.md              # 项目总结 (本文件)
│
├── src/main/java/com/finance/factor/
│   ├── FactorDemo.java             # 演示程序
│   │
│   ├── data/                        # 数据模型
│   │   ├── Snapshot.java           # 快照数据 (Level-1行情)
│   │   ├── Trade.java              # 成交数据
│   │   └── Order.java              # 订单数据 (Level-2)
│   │
│   ├── model/                       # DSL模型类
│   │   ├── FactorDefinition.java   # 因子定义
│   │   ├── DataSource.java         # 数据源配置
│   │   ├── WindowConfig.java       # 窗口配置
│   │   ├── TriggerConfig.java      # 触发器配置
│   │   └── SymbolScope.java        # 标的范围
│   │
│   ├── dsl/                         # DSL解析器
│   │   ├── FactorDSLParser.java    # YAML解析器
│   │   └── FactorBuilder.java      # 编程式构建器
│   │
│   ├── dependency/                  # 依赖解析
│   │   ├── DependencyGraph.java    # 依赖图
│   │   └── CyclicDependencyException.java
│   │
│   ├── window/                      # 窗口管理
│   │   ├── TimeWindow.java         # 时间窗口
│   │   └── WindowManager.java      # 窗口管理器
│   │
│   └── engine/                      # 计算引擎
│       ├── FactorEngine.java       # 主引擎
│       ├── FactorContext.java      # 计算上下文
│       ├── FactorCalculator.java   # 计算器接口
│       └── ExpressionCalculator.java # 表达式计算器
│
├── src/main/resources/
│   └── factors/                     # 20个因子示例 (YAML)
│       ├── 01_bid_ask_spread.yaml
│       ├── 02_vwap.yaml
│       ├── 03_price_momentum.yaml
│       ├── 04_order_imbalance.yaml
│       ├── 05_trade_intensity.yaml
│       ├── 06_buy_sell_ratio.yaml
│       ├── 07_volatility.yaml
│       ├── 08_large_trade_ratio.yaml
│       ├── 09_price_range.yaml
│       ├── 10_relative_strength.yaml
│       ├── 11_order_cancellation_ratio.yaml
│       ├── 12_tick_direction.yaml
│       ├── 13_quote_slope.yaml
│       ├── 14_market_depth.yaml
│       ├── 15_alpha_factor.yaml    # 依赖VWAP
│       ├── 16_cross_sectional_momentum.yaml # 截面因子
│       ├── 17_liquidity_score.yaml  # 复合因子
│       ├── 18_trade_aggression.yaml
│       ├── 19_volume_shock.yaml
│       └── 20_pair_correlation.yaml # 配对交易
│
└── src/test/java/
    └── com/finance/factor/
        └── FactorEngineTest.java    # 单元测试

```

## 数据模型 (Data Models)

### 1. Snapshot - 快照数据 (Level-1市场数据)
```java
- symbol: 标的代码
- timestamp: 时间戳
- lastPrice, openPrice, highPrice, lowPrice: 价格
- volume, turnover: 成交量、成交额
- bidPrices[5], askPrices[5]: 5档买卖价
- bidVolumes[5], askVolumes[5]: 5档买卖量
- vwap: 成交均价
```

### 2. Trade - 成交数据 (Tick数据)
```java
- symbol, timestamp, tradeId
- price, volume, amount: 成交价、量、额
- direction: BUY/SELL/NEUTRAL
- type: NORMAL/BLOCK_TRADE/AUCTION
```

### 3. Order - 订单数据 (Level-2数据)
```java
- symbol, timestamp, orderId
- side: BUY/SELL
- type: LIMIT/MARKET/STOP/STOP_LIMIT
- price, volume, remainingVolume
- status: NEW/PARTIALLY_FILLED/FILLED/CANCELLED/REJECTED
```

## 20个因子示例 (20 Factor Examples)

### 市场微观结构 (Market Microstructure)
1. **bid_ask_spread** - 买卖价差
2. **vwap** - 成交均价
3. **order_imbalance** - 订单簿失衡
4. **market_depth_imbalance** - 深度失衡 (5档)

### 动量因子 (Momentum)
5. **price_momentum_5m** - 5分钟价格动量
6. **cross_sectional_momentum** - 截面动量排名
7. **quote_slope** - 报价斜率

### 成交量因子 (Volume)
8. **trade_intensity** - 交易强度
9. **buy_sell_ratio** - 主动买卖比
10. **large_trade_ratio** - 大单占比
11. **volume_shock** - 成交量异常

### 波动率因子 (Volatility)
12. **realized_volatility_10m** - 已实现波动率
13. **price_range_ratio** - 价格波幅

### 技术指标 (Technical Indicators)
14. **relative_strength_index** - RSI指标

### 订单流因子 (Order Flow)
15. **order_cancellation_ratio** - 撤单率
16. **tick_direction_ratio** - Tick方向比率
17. **trade_aggression_index** - 交易激进度

### Alpha因子 (Alpha Factors)
18. **alpha_reversal** - 均值回归Alpha (依赖VWAP)
19. **liquidity_score** - 流动性综合评分 (依赖多因子)

### 多标的因子 (Multi-Symbol)
20. **pair_correlation** - 配对交易相关性

## DSL语法示例 (DSL Syntax Example)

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
  size: PT1M               # 1分钟
  trigger:
    type: EVENT_BASED

symbolScope:
  type: SINGLE

expression: "($ask1 - $bid1) / (($ask1 + $bid1) / 2)"

outputType: SINGLE_VALUE

parameters:
  unit: percentage
```

## 核心功能实现 (Core Features Implementation)

### 1. 因子依赖解析 (Factor Dependency Resolution)
- 使用拓扑排序自动确定计算顺序
- 检测循环依赖
- 支持因子间引用: `$factor(other_factor_name)`

### 2. 时间窗口 (Time Windows)
- **Tumbling**: 不重叠固定窗口
- **Sliding**: 重叠滑动窗口
- **Session**: 会话窗口
- **Tick Count**: 基于事件数量

### 3. 触发机制 (Trigger Mechanisms)
- **TIME_BASED**: 定时触发
- **EVENT_BASED**: 事件触发
- **COUNT_BASED**: 计数触发
- **HYBRID**: 混合触发

### 4. 多标的支持 (Multi-Symbol Support)
- **SINGLE**: 单标的
- **MULTIPLE**: 多个指定标的
- **CROSS_SECTIONAL**: 截面(板块内所有标的)
- **PAIR**: 配对交易(两个标的)

## 使用方法 (Usage)

### 1. 构建项目
```bash
mvn clean install
```

### 2. 运行演示
```bash
mvn exec:java -Dexec.mainClass="com.finance.factor.FactorDemo"
```

### 3. 代码示例
```java
// 初始化引擎
FactorEngine engine = new FactorEngine();
engine.registerCalculator(new ExpressionCalculator());

// 加载因子
FactorDSLParser parser = new FactorDSLParser();
FactorDefinition factor = parser.parseFromFile("factors/01_bid_ask_spread.yaml");
engine.registerFactor(factor);

// 处理数据
Snapshot snapshot = Snapshot.builder()
    .symbol("AAPL")
    .timestamp(LocalDateTime.now())
    .bidPrices(new BigDecimal[]{new BigDecimal("150.10")})
    .askPrices(new BigDecimal[]{new BigDecimal("150.15")})
    .build();

Map<String, Object> results = engine.processSnapshot(snapshot);
System.out.println("Spread: " + results.get("bid_ask_spread"));
```

## 技术栈 (Technology Stack)

- **Java 17** - 编程语言
- **Maven** - 构建工具
- **Lombok** - 减少样板代码
- **Jackson** - YAML/JSON解析
- **SLF4J + Logback** - 日志框架
- **JUnit 5** - 单元测试

## 扩展点 (Extension Points)

### 1. 自定义计算器
实现 `FactorCalculator` 接口:
```java
public class MyCalculator implements FactorCalculator {
    public Object calculate(FactorDefinition definition, FactorContext context) {
        // 自定义计算逻辑
    }
}
```

### 2. 自定义数据源
扩展 `DataSource.DataType` 枚举

### 3. 自定义窗口类型
扩展 `WindowConfig.WindowType` 枚举

## 性能优化建议 (Performance Recommendations)

1. ✅ 使用合适的窗口大小平衡精度和内存
2. ✅ 启用结果缓存提高计算效率
3. ✅ 优先使用tumbling窗口而非sliding窗口
4. ✅ 非实时场景考虑批量处理
5. ✅ 高频数据使用time-based trigger而非event-based

## 生产环境建议 (Production Recommendations)

1. **表达式引擎**: 使用MVEL、JEXL或SpEL替换简单计算器
2. **持久化**: 添加数据库存储因子定义和结果
3. **流处理**: 集成Kafka、Flink等流处理平台
4. **监控**: 添加性能监控和告警
5. **验证**: 增加Schema验证
6. **测试**: 完善单元测试和集成测试
7. **并发**: 添加线程安全的并发处理

## 文档索引 (Documentation Index)

- **README.md** - 完整系统文档
- **QUICKSTART.md** - 快速上手指南
- **FACTORS.md** - 20个因子详细说明
- **PROJECT_SUMMARY.md** - 项目总结 (本文件)

## 统计信息 (Statistics)

- **Java类数量**: 20+
- **因子示例**: 20个
- **支持的数据源**: 3种 (Snapshot, Trade, Order)
- **支持的窗口类型**: 4种
- **支持的触发类型**: 4种
- **代码行数**: ~2000+ lines

## 下一步计划 (Next Steps)

1. ⬜ 集成真实数据源 (WebSocket, Kafka)
2. ⬜ 实现更多技术指标 (MACD, Bollinger Bands, etc.)
3. ⬜ 添加回测框架
4. ⬜ 实现更复杂的表达式引擎
5. ⬜ 添加风险管理因子
6. ⬜ 性能基准测试
7. ⬜ 分布式计算支持

## 许可证 (License)

教育和演示用途项目 (Educational and demonstration purposes)

---

**创建时间**: 2026-01-18
**版本**: 1.0.0
**作者**: Claude & User
