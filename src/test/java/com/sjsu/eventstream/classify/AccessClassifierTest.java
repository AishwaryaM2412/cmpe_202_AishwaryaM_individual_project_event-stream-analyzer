package com.sjsu.eventstream.classify;

import com.sjsu.eventstream.model.AccessRecord;
import com.sjsu.eventstream.model.AccessResult;
import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.parse.LineParser;
import com.sjsu.eventstream.parse.ParsedLine;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AccessClassifierTest {

    private final AccessClassifier classifier = new AccessClassifier();
    private final LineParser parser = new LineParser();

    @Test
    void classifiesLineWithAllFourRequiredKeys() {
        ParsedLine line = parser.parse("ts=1 user=user-42 door=door-A result=DENIED duration_ms=30");
        Optional<Record> result = classifier.classify(line);
        assertTrue(result.isPresent());
        AccessRecord record = (AccessRecord) result.get();
        assertEquals("user-42", record.user());
        assertEquals("door-A", record.door());
        assertEquals(AccessResult.DENIED, record.result());
        assertEquals(30L, record.durationMs());
    }

    @Test
    void rejectsLineWithNonIntegerDuration() {
        ParsedLine line = parser.parse("ts=1 user=user-42 door=door-A result=DENIED duration_ms=notanumber");
        assertTrue(classifier.classify(line).isEmpty());
    }

    @Test
    void rejectsLineMissingUserKey() {
        ParsedLine line = parser.parse("ts=1 door=door-A result=DENIED duration_ms=30");
        assertTrue(classifier.classify(line).isEmpty());
    }

    @Test
    void rejectsLineWithInvalidResultValue() {
        ParsedLine line = parser.parse("ts=1 user=user-42 door=door-A result=MAYBE duration_ms=30");
        assertTrue(classifier.classify(line).isEmpty());
    }
}
