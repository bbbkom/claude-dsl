package com.finance.factor.model;

import lombok.Builder;
import lombok.Data;

/**
 * Data source configuration
 */
@Data
@Builder
public class DataSource {
    private String name;
    private DataType type;
    private String field;

    public enum DataType {
        SNAPSHOT,
        TRADE,
        ORDER,
        FACTOR  // Reference to another factor
    }
}
