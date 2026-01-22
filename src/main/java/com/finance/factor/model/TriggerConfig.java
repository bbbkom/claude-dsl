package com.finance.factor.model;

import lombok.Builder;
import lombok.Data;

import java.time.Duration;

/**
 * Trigger configuration for window calculation
 */
@Data
@Builder
public class TriggerConfig {
    private TriggerType type;
    private Duration interval;
    private Integer eventCount;

    public enum TriggerType {
        TIME_BASED,      // Trigger at regular time intervals
        EVENT_BASED,     // Trigger on each event
        COUNT_BASED,     // Trigger after N events
        HYBRID           // Combination of time and event
    }
}
