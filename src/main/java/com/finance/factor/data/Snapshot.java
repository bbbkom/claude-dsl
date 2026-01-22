package com.finance.factor.data;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Market snapshot data (Level-1 market data)
 */
@Data
@Builder
public class Snapshot {
    private String symbol;
    private LocalDateTime timestamp;

    // Price data
    private BigDecimal lastPrice;
    private BigDecimal openPrice;
    private BigDecimal highPrice;
    private BigDecimal lowPrice;
    private BigDecimal closePrice;

    // Volume data
    private Long volume;
    private BigDecimal turnover;

    // Bid/Ask data (5 levels)
    private BigDecimal[] bidPrices;  // bid1-bid5
    private Long[] bidVolumes;
    private BigDecimal[] askPrices;  // ask1-ask5
    private Long[] askVolumes;

    // Derived fields
    private BigDecimal vwap; // Volume weighted average price
    private Long totalBidVolume;
    private Long totalAskVolume;
}
