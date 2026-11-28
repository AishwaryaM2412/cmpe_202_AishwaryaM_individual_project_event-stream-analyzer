package com.sjsu.eventstream.classify;

import com.sjsu.eventstream.model.DeviceEvent;
import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.model.Severity;
import com.sjsu.eventstream.parse.LineParser;
import com.sjsu.eventstream.parse.ParsedLine;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DeviceClassifierTest {

    private final DeviceClassifier classifier = new DeviceClassifier();
    private final LineParser parser = new LineParser();

    @Test
    void classifiesLineWithValidSeverityAndDevice() {
        ParsedLine line = parser.parse("ts=1 severity=ERROR device=door-lock-07 msg=\"Latch jammed\"");
        Optional<Record> result = classifier.classify(line);
        assertTrue(result.isPresent());
        DeviceEvent event = (DeviceEvent) result.get();
        assertEquals(Severity.ERROR, event.severity());
        assertEquals("door-lock-07", event.device());
    }

    @Test
    void rejectsLineWithInvalidSeverityValue() {
        ParsedLine line = parser.parse("ts=1 severity=BOGUS device=door-lock-07");
        assertTrue(classifier.classify(line).isEmpty());
    }

    @Test
    void rejectsLineMissingDeviceKey() {
        ParsedLine line = parser.parse("ts=1 severity=INFO");
        assertTrue(classifier.classify(line).isEmpty());
    }
}
