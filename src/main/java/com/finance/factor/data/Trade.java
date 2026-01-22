package com.finance.factor.data;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Trade tick data
 */
@Data
@Builder
public class Trade {
    private String symbol;
    private LocalDateTime timestamp;
    private String tradeId;

    private BigDecimal price;
    private Long volume;
    private BigDecimal amount;

    // Trade direction: B=Buy, S=Sell, N=Neutral
    private TradeDirection direction;

    // Trade type
    private TradeType type;

    public enum TradeDirection {
        BUY,    // Active buy
        SELL,   // Active sell
        NEUTRAL // Unknown
    }

    public enum TradeType {
        NORMAL,
        BLOCK_TRADE,
        AUCTION
    }
}
