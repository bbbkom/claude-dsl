package com.finance.factor.window;

import com.finance.factor.model.WindowConfig;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages time windows for factor calculations
 */
@Slf4j
public class WindowManager {
    private final Map<String, List<TimeWindow<?>>> windows;
    private final Map<String, WindowConfig> configs;

    public WindowManager() {
        this.windows = new ConcurrentHashMap<>();
        this.configs = new ConcurrentHashMap<>();
    }

    /**
     * Register a window configuration for a factor
     */
    public void registerWindow(String factorName, WindowConfig config) {
        configs.put(factorName, config);
        windows.put(factorName, new ArrayList<>());
        log.info("Registered window for factor: {}", factorName);
    }

    /**
     * Get or create windows for a given timestamp
     */
    public <T> List<TimeWindow<T>> getWindows(String factorName, LocalDateTime timestamp) {
        WindowConfig config = configs.get(factorName);
        if (config == null) {
            return Collections.emptyList();
        }

        List<TimeWindow<?>> factorWindows = windows.get(factorName);
        List<TimeWindow<T>> result = new ArrayList<>();

        switch (config.getType()) {
            case TUMBLING:
                result.add(getTumblingWindow(factorName, timestamp, config));
                break;
            case SLIDING:
                result.addAll(getSlidingWindows(factorName, timestamp, config));
                break;
            case SESSION:
                result.add(getSessionWindow(factorName, timestamp, config));
                break;
            case TICK_COUNT:
                // Tick-based windows are handled differently
                break;
        }

        return result;
    }

    /**
     * Get tumbling window for timestamp
     */
    @SuppressWarnings("unchecked")
    private <T> TimeWindow<T> getTumblingWindow(String factorName, LocalDateTime timestamp, WindowConfig config) {
        Duration size = config.getSize();
        long windowIndex = timestamp.toEpochSecond(java.time.ZoneOffset.UTC) / size.getSeconds();
        LocalDateTime start = LocalDateTime.ofEpochSecond(
            windowIndex * size.getSeconds(), 0, java.time.ZoneOffset.UTC);
        LocalDateTime end = start.plus(size);

        List<TimeWindow<?>> factorWindows = windows.get(factorName);
        for (TimeWindow<?> window : factorWindows) {
            if (window.getStart().equals(start)) {
                return (TimeWindow<T>) window;
            }
        }

        TimeWindow<T> newWindow = new TimeWindow<>(start, end);
        factorWindows.add(newWindow);
        return newWindow;
    }

    /**
     * Get sliding windows for timestamp
     */
    @SuppressWarnings("unchecked")
    private <T> List<TimeWindow<T>> getSlidingWindows(String factorName, LocalDateTime timestamp, WindowConfig config) {
        List<TimeWindow<T>> result = new ArrayList<>();
        Duration size = config.getSize();
        Duration slide = config.getSlide();

        LocalDateTime end = timestamp;
        LocalDateTime start = end.minus(size);

        List<TimeWindow<?>> factorWindows = windows.get(factorName);

        // Find or create sliding window
        boolean found = false;
        for (TimeWindow<?> window : factorWindows) {
            if (window.contains(timestamp)) {
                result.add((TimeWindow<T>) window);
                found = true;
            }
        }

        if (!found) {
            TimeWindow<T> newWindow = new TimeWindow<>(start, end);
            factorWindows.add(newWindow);
            result.add(newWindow);
        }

        return result;
    }

    /**
     * Get session window for timestamp
     */
    @SuppressWarnings("unchecked")
    private <T> TimeWindow<T> getSessionWindow(String factorName, LocalDateTime timestamp, WindowConfig config) {
        // Simplified session window - would need gap duration in real implementation
        return getTumblingWindow(factorName, timestamp, config);
    }

    /**
     * Clean up old windows
     */
    public void cleanupOldWindows(String factorName, LocalDateTime cutoffTime) {
        List<TimeWindow<?>> factorWindows = windows.get(factorName);
        if (factorWindows != null) {
            factorWindows.removeIf(window -> window.getEnd().isBefore(cutoffTime));
        }
    }
}
