package com.finance.factor.crosssectional;

import com.finance.factor.crosssectional.function.PercentileFunction;
import com.finance.factor.crosssectional.function.RankFunction;
import com.finance.factor.crosssectional.function.ZScoreFunction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for aggregate functions
 */
class RankFunctionTest {

    @Test
    void testDescendingRank() {
        RankFunction rank = RankFunction.descending();

        Map<String, BigDecimal> values = new HashMap<>();
        values.put("A", new BigDecimal("100"));
        values.put("B", new BigDecimal("200"));
        values.put("C", new BigDecimal("150"));
        values.put("D", new BigDecimal("50"));

        Map<String, BigDecimal> result = rank.apply(values);

        // Descending: B(200) > C(150) > A(100) > D(50)
        assertEquals(new BigDecimal("1"), result.get("B"));  // highest
        assertEquals(new BigDecimal("2"), result.get("C"));
        assertEquals(new BigDecimal("3"), result.get("A"));
        assertEquals(new BigDecimal("4"), result.get("D"));  // lowest
    }

    @Test
    void testAscendingRank() {
        RankFunction rank = RankFunction.ascending();

        Map<String, BigDecimal> values = new HashMap<>();
        values.put("A", new BigDecimal("100"));
        values.put("B", new BigDecimal("200"));
        values.put("C", new BigDecimal("150"));
        values.put("D", new BigDecimal("50"));

        Map<String, BigDecimal> result = rank.apply(values);

        // Ascending: D(50) < A(100) < C(150) < B(200)
        assertEquals(new BigDecimal("1"), result.get("D"));  // lowest
        assertEquals(new BigDecimal("2"), result.get("A"));
        assertEquals(new BigDecimal("3"), result.get("C"));
        assertEquals(new BigDecimal("4"), result.get("B"));  // highest
    }

    @Test
    void testNormalizedRank() {
        RankFunction rank = RankFunction.normalized();

        Map<String, BigDecimal> values = new HashMap<>();
        values.put("A", new BigDecimal("100"));
        values.put("B", new BigDecimal("200"));
        values.put("C", new BigDecimal("150"));
        values.put("D", new BigDecimal("50"));

        Map<String, BigDecimal> result = rank.apply(values);

        // Normalized: rank 1 -> 0.0, rank 4 -> 1.0
        // B is rank 1 -> (1-1)/(4-1) = 0
        assertEquals(0, result.get("B").compareTo(new BigDecimal("0.0000")));
        // D is rank 4 -> (4-1)/(4-1) = 1
        assertEquals(0, result.get("D").compareTo(new BigDecimal("1.0000")));
        // C is rank 2 -> (2-1)/(4-1) = 0.3333
        assertEquals(0, result.get("C").compareTo(new BigDecimal("0.3333")));
    }

    @Test
    void testTiedRanks() {
        RankFunction rank = RankFunction.descending();

        Map<String, BigDecimal> values = new HashMap<>();
        values.put("A", new BigDecimal("100"));
        values.put("B", new BigDecimal("100"));  // tied with A
        values.put("C", new BigDecimal("50"));

        Map<String, BigDecimal> result = rank.apply(values);

        // A and B should have the same rank
        assertEquals(result.get("A"), result.get("B"));
        assertEquals(new BigDecimal("1"), result.get("A"));
        // C should be rank 3 (not 2, since two entries share rank 1)
        assertEquals(new BigDecimal("3"), result.get("C"));
    }

    @Test
    void testEmptyInput() {
        RankFunction rank = RankFunction.descending();
        Map<String, BigDecimal> result = rank.apply(new HashMap<>());
        assertTrue(result.isEmpty());
    }

    @Test
    void testNullValues() {
        RankFunction rank = RankFunction.descending();

        Map<String, BigDecimal> values = new HashMap<>();
        values.put("A", new BigDecimal("100"));
        values.put("B", null);
        values.put("C", new BigDecimal("50"));

        Map<String, BigDecimal> result = rank.apply(values);

        // B should be filtered out
        assertEquals(2, result.size());
        assertFalse(result.containsKey("B"));
        assertEquals(new BigDecimal("1"), result.get("A"));
        assertEquals(new BigDecimal("2"), result.get("C"));
    }

    @Test
    void testZScore() {
        ZScoreFunction zscore = new ZScoreFunction();

        Map<String, BigDecimal> values = new HashMap<>();
        values.put("A", new BigDecimal("10"));
        values.put("B", new BigDecimal("20"));
        values.put("C", new BigDecimal("30"));

        Map<String, BigDecimal> result = zscore.apply(values);

        // Mean = 20, values are evenly distributed
        // A: (10-20)/stddev
        // B: (20-20)/stddev = 0
        // C: (30-20)/stddev

        assertEquals(3, result.size());
        // B should be exactly 0 (at the mean)
        assertEquals(0, result.get("B").compareTo(BigDecimal.ZERO));
        // A should be negative (below mean)
        assertTrue(result.get("A").compareTo(BigDecimal.ZERO) < 0);
        // C should be positive (above mean)
        assertTrue(result.get("C").compareTo(BigDecimal.ZERO) > 0);
        // A and C should be symmetric
        assertEquals(0, result.get("A").abs().compareTo(result.get("C").abs()));
    }

    @Test
    void testPercentile() {
        PercentileFunction percentile = PercentileFunction.descending();

        Map<String, BigDecimal> values = new HashMap<>();
        values.put("A", new BigDecimal("100"));
        values.put("B", new BigDecimal("200"));
        values.put("C", new BigDecimal("150"));
        values.put("D", new BigDecimal("50"));

        Map<String, BigDecimal> result = percentile.apply(values);

        // Descending: B(200) > C(150) > A(100) > D(50)
        // B is rank 1 -> percentile = (4-1)/(4-1) = 1.0
        assertEquals(0, result.get("B").compareTo(new BigDecimal("1.0000")));
        // D is rank 4 -> percentile = (4-4)/(4-1) = 0.0
        assertEquals(0, result.get("D").compareTo(new BigDecimal("0.0000")));
        // C is rank 2 -> percentile = (4-2)/(4-1) = 0.6667
        assertEquals(0, result.get("C").compareTo(new BigDecimal("0.6667")));
    }
}
