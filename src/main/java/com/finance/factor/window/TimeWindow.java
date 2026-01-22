package com.finance.factor.window;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Time-based window for holding data events
 */
@Data
public class TimeWindow<T> {
    private final LocalDateTime start;
    private final LocalDateTime end;
    private final List<T> events;

    public TimeWindow(LocalDateTime start, LocalDateTime end) {
        this.start = start;
        this.end = end;
        this.events = new ArrayList<>();
    }

    /**
     * Add event to window if it falls within the time range
     */
    public boolean addEvent(T event, LocalDateTime timestamp) {
        if (!timestamp.isBefore(start) && timestamp.isBefore(end)) {
            events.add(event);
            return true;
        }
        return false;
    }

    /**
     * Check if timestamp is within window
     */
    public boolean contains(LocalDateTime timestamp) {
        return !timestamp.isBefore(start) && timestamp.isBefore(end);
    }

    /**
     * Get event count in window
     */
    public int size() {
        return events.size();
    }

    /**
     * Clear all events
     */
    public void clear() {
        events.clear();
    }
}
