package com.sjsu.eventstream.aggregate;

import java.util.List;

/**
 * Plain descriptive-statistics helpers shared by the aggregators. Kept free
 * of any record-type knowledge so they're trivially unit-testable on their
 * own (see the edge-case tests for even/odd-length medians, population vs.
 * sample std-dev, and nearest-rank percentiles).
 */
public final class Stats {

    private Stats() {
    }

    public static double average(List<Double> values) {
        double sum = 0;
        for (double v : values) sum += v;
        return sum / values.size();
    }

    //Median of a list already sorted ascending. Even-length: average of the two middle values.
    public static double median(List<Double> sorted) {
        int n = sorted.size();
        int mid = n / 2;
        if (n % 2 == 0) {
            return (sorted.get(mid - 1) + sorted.get(mid)) / 2.0;
        }
        return sorted.get(mid);
    }

    //Population standard deviation: divide the sum of squared deviations by N, not N-1.
    public static double populationStdDev(List<Double> values, double mean) {
        double sumSquaredDiffs = 0;
        for (double v : values) {
            double diff = v - mean;
            sumSquaredDiffs += diff * diff;
        }
        return Math.sqrt(sumSquaredDiffs / values.size());
    }

    /**
     * Nearest-rank percentile over a list already sorted ascending.
     * index = ceil(p/100 * N) - 1, 0-indexed.
     */
    public static long percentile(List<Long> sorted, int p) {
        int n = sorted.size();
        int rank = (int) Math.ceil((p / 100.0) * n);
        int index = Math.max(0, Math.min(n - 1, rank - 1));
        return sorted.get(index);
    }
}
