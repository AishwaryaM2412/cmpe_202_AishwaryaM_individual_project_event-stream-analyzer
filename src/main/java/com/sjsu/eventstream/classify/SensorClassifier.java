package com.sjsu.eventstream.classify;

import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.model.SensorReading;
import com.sjsu.eventstream.parse.ParsedLine;

import java.util.Optional;

/** Matches lines with both a {@code sensor} key and a numeric {@code reading} key. */
public final class SensorClassifier implements Classifier {

    @Override
    public Optional<Record> classify(ParsedLine line) {
        if (!line.has("sensor") || !line.has("reading")) {
            return Optional.empty();
        }
        String sensor = line.get("sensor");
        Double reading = parseDouble(line.get("reading"));
        if (sensor.isEmpty() || reading == null) {
            return Optional.empty();
        }
        return Optional.of(new SensorReading(sensor, reading));
    }

    private Double parseDouble(String raw) {
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }
}
