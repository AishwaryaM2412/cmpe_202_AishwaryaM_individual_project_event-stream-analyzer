package com.sjsu.eventstream.classify;

import com.sjsu.eventstream.model.AccessRecord;
import com.sjsu.eventstream.model.DeviceEvent;
import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.model.SensorReading;
import com.sjsu.eventstream.parse.LineParser;
import com.sjsu.eventstream.parse.ParsedLine;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ClassifierChainTest {

    private final ClassifierChain chain = new ClassifierChain(List.of(
            new SensorClassifier(), new DeviceClassifier(), new AccessClassifier()));
    private final LineParser parser = new LineParser();

    @Test
    void routesSensorLineToSensorReading() {
        ParsedLine line = parser.parse("ts=1 sensor=temperature_celsius reading=21.5");
        assertInstanceOf(SensorReading.class, chain.classify(line).orElseThrow());
    }

    @Test
    void routesDeviceLineToDeviceEvent() {
        ParsedLine line = parser.parse("ts=1 severity=WARN device=thermostat-01");
        assertInstanceOf(DeviceEvent.class, chain.classify(line).orElseThrow());
    }

    @Test
    void routesAccessLineToAccessRecord() {
        ParsedLine line = parser.parse("ts=1 user=user-08 door=door-A result=GRANTED duration_ms=18");
        assertInstanceOf(AccessRecord.class, chain.classify(line).orElseThrow());
    }

    @Test
    void unrecognizedOrCorruptedLineIsSkippedByTheWholeChain() {
        ParsedLine line = parser.parse("ts=1 ###CORRUPTED LINE### !!!");
        Optional<Record> result = chain.classify(line);
        assertTrue(result.isEmpty());
    }
}
