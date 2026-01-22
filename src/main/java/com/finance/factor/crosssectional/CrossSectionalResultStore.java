package com.finance.factor.crosssectional;

import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Store for cross-sectional calculation results
 * Indexed by factor name, timestamp, and symbol
 */
@Slf4j
public class CrossSectionalResultStore {

    // factorName -> timestamp -> symbol -> result
    private final Map<String, Map<LocalDateTime, Map<String, CrossSectionalResult>>> store =
            new ConcurrentHashMap<>();

    /**
     * Store a single result
     */
    public void put(String factorName, LocalDateTime timestamp,
                    String symbol, CrossSectionalResult result) {
        store.computeIfAbsent(factorName, k -> new ConcurrentHashMap<>())
             .computeIfAbsent(timestamp, k -> new ConcurrentHashMap<>())
             .put(symbol, result);
    }

    /**
     * Store all results for a timestamp
     */
    public void putAll(String factorName, LocalDateTime timestamp,
                       Map<String, CrossSectionalResult> results) {
        Map<String, CrossSectionalResult> timestampStore =
                store.computeIfAbsent(factorName, k -> new ConcurrentHashMap<>())
                     .computeIfAbsent(timestamp, k -> new ConcurrentHashMap<>());
        timestampStore.putAll(results);
        log.debug("Stored {} results for factor {} at {}",
                  results.size(), factorName, timestamp);
    }

    /**
     * Get result for a specific symbol
     */
    public CrossSectionalResult get(String factorName, LocalDateTime timestamp, String symbol) {
        return store.getOrDefault(factorName, Collections.emptyMap())
                    .getOrDefault(timestamp, Collections.emptyMap())
                    .get(symbol);
    }

    /**
     * Get all results for a factor at a timestamp
     */
    public Map<String, CrossSectionalResult> getAll(String factorName, LocalDateTime timestamp) {
        Map<String, CrossSectionalResult> results =
                store.getOrDefault(factorName, Collections.emptyMap())
                     .get(timestamp);
        return results == null ? Collections.emptyMap() : Collections.unmodifiableMap(results);
    }

    /**
     * Get the rank for a specific symbol
     */
    public Integer getRank(String factorName, LocalDateTime timestamp, String symbol) {
        CrossSectionalResult result = get(factorName, timestamp, symbol);
        return result == null ? null : result.getRank();
    }

    /**
     * Get the percentile for a specific symbol
     */
    public java.math.BigDecimal getPercentile(String factorName, LocalDateTime timestamp,
                                               String symbol) {
        CrossSectionalResult result = get(factorName, timestamp, symbol);
        return result == null ? null : result.getPercentile();
    }

    /**
     * Check if results exist for a factor at a timestamp
     */
    public boolean hasResults(String factorName, LocalDateTime timestamp) {
        Map<LocalDateTime, Map<String, CrossSectionalResult>> factorStore = store.get(factorName);
        if (factorStore == null) {
            return false;
        }
        Map<String, CrossSectionalResult> results = factorStore.get(timestamp);
        return results != null && !results.isEmpty();
    }

    /**
     * Clear results older than a given timestamp
     */
    public void clearBefore(LocalDateTime before) {
        for (Map<LocalDateTime, Map<String, CrossSectionalResult>> factorStore : store.values()) {
            factorStore.entrySet().removeIf(entry -> entry.getKey().isBefore(before));
        }
        log.debug("Cleared results before {}", before);
    }

    /**
     * Clear all results for a factor
     */
    public void clearFactor(String factorName) {
        store.remove(factorName);
    }

    /**
     * Clear all results
     */
    public void clear() {
        store.clear();
    }
}
