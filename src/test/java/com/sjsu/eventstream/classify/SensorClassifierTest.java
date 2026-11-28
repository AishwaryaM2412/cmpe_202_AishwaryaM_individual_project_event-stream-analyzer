package com.sjsu.eventstream.classify;

import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.model.SensorReading;
import com.sjsu.eventstream.parse.LineParser;
import com.sjsu.eventstream.parse.ParsedLine;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SensorClassifierTest {

    private final SensorClassifier classifier = new SensorClassifier();
    private final LineParser parser = new LineParser();

    @Test
    void classifiesLineWithSensorAndNumericReading() {
        ParsedLine line = parser.parse("ts=1 sensor=temperature_celsius device=thermostat-01 reading=21.5");
        Optional<Record> result = classifier.classify(line);
        assertTrue(result.isPresent());
        SensorReading reading = (SensorReading) result.get();
        assertEquals("temperature_celsius", reading.sensor());
        assertEquals(21.5, reading.reading());
    }

    @Test
    void rejectsLineWithNonNumericReading() {
        ParsedLine line = parser.parse("ts=1 sensor=temperature_celsius reading=abc");
        assertTrue(classifier.classify(line).isEmpty());
    }

    @Test
    void rejectsLineMissingSensorKey() {
        ParsedLine line = parser.parse("ts=1 reading=21.5");
        assertTrue(classifier.classify(line).isEmpty());
    }

    @Test
    void rejectsLineMissingReadingKey() {
        ParsedLine line = parser.parse("ts=1 sensor=temperature_celsius");
        assertTrue(classifier.classify(line).isEmpty());
    }
}
