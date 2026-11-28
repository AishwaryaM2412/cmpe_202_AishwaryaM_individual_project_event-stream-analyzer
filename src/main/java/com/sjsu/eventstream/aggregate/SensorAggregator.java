package com.sjsu.eventstream.aggregate;

import com.sjsu.eventstream.model.SensorReading;
import com.sjsu.eventstream.output.JsonNumberLiteral;
import com.sjsu.eventstream.output.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

//Strategy for Sensor Readings: per-sensor count, min, median, average, max, population std-dev.
public final class SensorAggregator implements Aggregator<SensorReading> {

    @Override
    public JsonObject aggregate(List<SensorReading> records) {
        Map<String, List<Double>> bySensor = new LinkedHashMap<>();
        for (SensorReading r : records) {
            bySensor.computeIfAbsent(r.sensor(), k -> new ArrayList<>()).add(r.reading());
        }

        JsonObject root = new JsonObject();
        for (Map.Entry<String, List<Double>> entry : bySensor.entrySet()) {
            List<Double> values = new ArrayList<>(entry.getValue());
            Collections.sort(values);

            double min = values.get(0);
            double max = values.get(values.size() - 1);
            double median = Stats.median(values);
            double average = Stats.average(values);
            double stdDev = Stats.populationStdDev(values, average);

            JsonObject stat = new JsonObject();
            stat.put("count", JsonNumberLiteral.of(values.size()));
            stat.put("minimum", new JsonNumberLiteral(NumberFormatting.roundDropTrailingZero(min)));
            stat.put("median", new JsonNumberLiteral(NumberFormatting.roundDropTrailingZero(median)));
            stat.put("average", new JsonNumberLiteral(NumberFormatting.roundDropTrailingZero(average)));
            stat.put("maximum", new JsonNumberLiteral(NumberFormatting.roundDropTrailingZero(max)));
            stat.put("std_dev", new JsonNumberLiteral(NumberFormatting.roundKeepOneDecimal(stdDev)));

            root.put(entry.getKey(), stat);
        }
        return root;
    }
}
