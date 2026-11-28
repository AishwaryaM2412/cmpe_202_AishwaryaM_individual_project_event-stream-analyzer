package com.sjsu.eventstream.parse;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LineParserTest {

    private final LineParser parser = new LineParser();

    @Test
    void parsesSimpleUnquotedKeyValuePairs() {
        ParsedLine line = parser.parse("ts=2024-05-10T08:00:00Z sensor=temperature_celsius reading=21.5");
        assertEquals("2024-05-10T08:00:00Z", line.get("ts"));
        assertEquals("temperature_celsius", line.get("sensor"));
        assertEquals("21.5", line.get("reading"));
    }

    @Test
    void parsesQuotedValueContainingSpaces() {
        ParsedLine line = parser.parse("ts=1 severity=INFO device=thermostat-01 msg=\"Heartbeat OK\"");
        assertEquals("Heartbeat OK", line.get("msg"));
        assertEquals("INFO", line.get("severity"));
    }

    @Test
    void ignoresExtraKeysBeyondWhatClassifiersNeed() {
        ParsedLine line = parser.parse("ts=1 severity=ERROR device=door-lock-07 msg=\"Latch jammed\" code=E41");
        assertTrue(line.has("code"));
        assertEquals("E41", line.get("code"));
        // Presence of an extra key must not prevent the required keys from parsing correctly.
        assertEquals("ERROR", line.get("severity"));
    }

    @Test
    void corruptedLineWithNoKeyValuePairsYieldsEmptyFields() {
        ParsedLine line = parser.parse("ts=1 ###CORRUPTED LINE### !!!");
        assertEquals("1", line.get("ts"));
        assertFalse(line.has("sensor"));
        assertFalse(line.has("severity"));
        assertFalse(line.has("user"));
    }

    @Test
    void blankLineYieldsNoFields() {
        ParsedLine line = parser.parse("");
        assertTrue(line.asMap().isEmpty());
    }

    @Test
    void nonNumericReadingIsStillCapturedAsRawStringForClassifierToReject() {
        ParsedLine line = parser.parse("ts=1 sensor=temperature_celsius device=thermostat-01 reading=abc");
        assertTrue(line.has("reading"));
        assertEquals("abc", line.get("reading"));
    }

    @Test
    void handlesMultipleSpacesBetweenTokens() {
        ParsedLine line = parser.parse("ts=1   sensor=temperature_celsius    reading=21.5");
        assertEquals("temperature_celsius", line.get("sensor"));
        assertEquals("21.5", line.get("reading"));
    }
}
