package com.finance.factor.data;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Order book data (Level-2)
 */
@Data
@Builder
public class Order {
    private String symbol;
    private LocalDateTime timestamp;
    private String orderId;

    private OrderSide side;
    private OrderType type;

    private BigDecimal price;
    private Long volume;
    private Long remainingVolume;

    private OrderStatus status;

    public enum OrderSide {
        BUY,
        SELL
    }

    public enum OrderType {
        LIMIT,
        MARKET,
        STOP,
        STOP_LIMIT
    }

    public enum OrderStatus {
        NEW,
        PARTIALLY_FILLED,
        FILLED,
        CANCELLED,
        REJECTED
    }
}
