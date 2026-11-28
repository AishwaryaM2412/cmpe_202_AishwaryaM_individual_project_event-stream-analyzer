package com.sjsu.eventstream.parse;

import java.util.Collections;
import java.util.Map;

/**
 * A line of input reduced to its key/value fields, regardless of which wire
 * format (key=value text, JSON Lines, ...) it came from. Everything
 * downstream of parsing — classification and aggregation — works only with
 * this type, which is what lets a brand new {@link InputReader}
 * implementation plug in without touching classifiers or aggregators.
 */
public final class ParsedLine {

    private final Map<String, String> fields;

    public ParsedLine(Map<String, String> fields) {
        this.fields = Collections.unmodifiableMap(fields);
    }

    public boolean has(String key) {
        return fields.containsKey(key);
    }

    public String get(String key) {
        return fields.get(key);
    }

    public Map<String, String> asMap() {
        return fields;
    }

    @Override
    public String toString() {
        return "ParsedLine" + fields;
    }
}
