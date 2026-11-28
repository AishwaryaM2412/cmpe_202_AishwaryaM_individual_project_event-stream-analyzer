package com.sjsu.eventstream.aggregate;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StatsTest {

    @Test
    void medianOfOddLengthListIsSingleMiddleValue() {
        assertEquals(21.0, Stats.median(List.of(18.5, 21.0, 25.0)));
    }

    @Test
    void medianOfEvenLengthListIsAverageOfTwoMiddleValues() {
        assertEquals(45.0, Stats.median(List.of(40.0, 50.0)));
    }

    @Test
    void populationStdDevDividesByNNotNMinusOne() {
        // values 40 and 50: mean 45, squared diffs 25 and 25, sum 50, /N(=2) = 25, sqrt = 5.0
        // (dividing by N-1=1 would instead give sqrt(50) = 7.07..., so this also guards
        // against an accidental sample-std-dev implementation.)
        double stdDev = Stats.populationStdDev(List.of(40.0, 50.0), 45.0);
        assertEquals(5.0, stdDev, 0.0001);
    }

    @Test
    void percentileUsesNearestRankNotInterpolation() {
        List<Long> sorted = List.of(12L, 20L, 45L, 60L);
        // 50th percentile: ceil(0.5*4)-1 = index 1 -> 20 (not the interpolated 32.5)
        assertEquals(20L, Stats.percentile(sorted, 50));
    }
}
