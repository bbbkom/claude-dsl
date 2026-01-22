package com.finance.factor.model;

import lombok.Builder;
import lombok.Data;

import java.time.Duration;

/**
 * Time window configuration for factor calculation
 */
@Data
@Builder
public class WindowConfig {
    private WindowType type;
    private Duration size;
    private Duration slide;
    private TriggerConfig trigger;

    // For tick-based windows
    private Integer tickCount;

    public enum WindowType {
        TUMBLING,      // Non-overlapping fixed window
        SLIDING,       // Overlapping sliding window
        SESSION,       // Session-based window
        TICK_COUNT     // Based on number of ticks
    }
}
