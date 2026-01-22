package com.finance.factor.crosssectional;

import com.finance.factor.data.Snapshot;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Collects snapshots from multiple symbols within time windows
 * for cross-sectional analysis
 */
@Slf4j
public class SnapshotCollector {

    private final Duration windowSize;
    private final Duration triggerInterval;

    // windowKey -> (symbol -> snapshot)
    private final Map<WindowKey, Map<String, Snapshot>> windowBuffer = new ConcurrentHashMap<>();

    // Track last trigger time for each group
    private final Map<String, LocalDateTime> lastTriggerTime = new ConcurrentHashMap<>();

    // Callback when window is ready for calculation
    private BiConsumer<String, WindowData> onWindowReady;

    public SnapshotCollector(Duration windowSize, Duration triggerInterval) {
        this.windowSize = windowSize;
        this.triggerInterval = triggerInterval;
    }

    /**
     * Set callback for when a window is ready for calculation
     */
    public void setOnWindowReady(BiConsumer<String, WindowData> callback) {
        this.onWindowReady = callback;
    }

    /**
     * Collect a snapshot
     */
    public void collect(Snapshot snapshot, String groupName) {
        WindowKey windowKey = getWindowKey(snapshot.getTimestamp(), groupName);

        // Store snapshot in buffer
        windowBuffer.computeIfAbsent(windowKey, k -> new ConcurrentHashMap<>())
                    .put(snapshot.getSymbol(), snapshot);

        log.debug("Collected snapshot for {} in window {}",
                  snapshot.getSymbol(), windowKey);

        // Check if we should trigger calculation
        checkAndTrigger(groupName, snapshot.getTimestamp());
    }

    /**
     * Force trigger calculation for a group at given timestamp
     */
    public void forceTrigger(String groupName, LocalDateTime timestamp) {
        WindowKey windowKey = getWindowKey(timestamp, groupName);
        Map<String, Snapshot> snapshots = windowBuffer.get(windowKey);

        if (snapshots != null && !snapshots.isEmpty() && onWindowReady != null) {
            WindowData windowData = new WindowData(
                    windowKey.getWindowStart(),
                    windowKey.getWindowEnd(),
                    new HashMap<>(snapshots)
            );
            onWindowReady.accept(groupName, windowData);
            lastTriggerTime.put(groupName, timestamp);
            log.info("Force triggered calculation for group {} at {}", groupName, timestamp);
        }
    }

    /**
     * Check if calculation should be triggered based on time interval
     */
    private void checkAndTrigger(String groupName, LocalDateTime currentTime) {
        LocalDateTime lastTrigger = lastTriggerTime.get(groupName);

        if (lastTrigger == null ||
            Duration.between(lastTrigger, currentTime).compareTo(triggerInterval) >= 0) {

            WindowKey windowKey = getWindowKey(currentTime, groupName);
            Map<String, Snapshot> snapshots = windowBuffer.get(windowKey);

            if (snapshots != null && !snapshots.isEmpty() && onWindowReady != null) {
                // Check if we have enough symbols (at least 2 for ranking)
                if (snapshots.size() >= 2) {
                    WindowData windowData = new WindowData(
                            windowKey.getWindowStart(),
                            windowKey.getWindowEnd(),
                            new HashMap<>(snapshots)
                    );
                    onWindowReady.accept(groupName, windowData);
                    lastTriggerTime.put(groupName, currentTime);
                    log.info("Triggered calculation for group {} with {} symbols",
                             groupName, snapshots.size());
                }
            }
        }
    }

    /**
     * Get window key for a timestamp
     */
    private WindowKey getWindowKey(LocalDateTime timestamp, String groupName) {
        long epochSecond = timestamp.toEpochSecond(java.time.ZoneOffset.UTC);
        long windowSeconds = windowSize.getSeconds();
        long windowIndex = epochSecond / windowSeconds;

        LocalDateTime windowStart = LocalDateTime.ofEpochSecond(
                windowIndex * windowSeconds, 0, java.time.ZoneOffset.UTC);
        LocalDateTime windowEnd = windowStart.plus(windowSize);

        return new WindowKey(groupName, windowStart, windowEnd);
    }

    /**
     * Get current snapshots for a group and timestamp
     */
    public Map<String, Snapshot> getSnapshots(String groupName, LocalDateTime timestamp) {
        WindowKey windowKey = getWindowKey(timestamp, groupName);
        Map<String, Snapshot> snapshots = windowBuffer.get(windowKey);
        return snapshots == null ? Collections.emptyMap() : new HashMap<>(snapshots);
    }

    /**
     * Clear old windows to prevent memory leak
     */
    public void clearOldWindows(LocalDateTime before) {
        windowBuffer.entrySet().removeIf(entry ->
                entry.getKey().getWindowEnd().isBefore(before));
        log.debug("Cleared windows before {}", before);
    }

    /**
     * Clear all buffers
     */
    public void clear() {
        windowBuffer.clear();
        lastTriggerTime.clear();
    }

    /**
     * Window key for buffering snapshots
     */
    @Data
    public static class WindowKey {
        private final String groupName;
        private final LocalDateTime windowStart;
        private final LocalDateTime windowEnd;
    }

    /**
     * Data for a complete window ready for calculation
     */
    @Data
    public static class WindowData {
        private final LocalDateTime windowStart;
        private final LocalDateTime windowEnd;
        private final Map<String, Snapshot> snapshots;

        public int getSymbolCount() {
            return snapshots.size();
        }

        public Set<String> getSymbols() {
            return snapshots.keySet();
        }
    }
}
