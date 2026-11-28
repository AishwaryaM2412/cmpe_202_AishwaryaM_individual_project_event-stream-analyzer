package com.sjsu.eventstream.output;

import java.util.LinkedHashMap;
import java.util.Map;

/** An ordered JSON object. Insertion order is preserved for stable, readable output. */
public final class JsonObject implements JsonValue {

    private final Map<String, JsonValue> fields = new LinkedHashMap<>();

    public JsonObject put(String key, JsonValue value) {
        fields.put(key, value);
        return this;
    }

    public JsonObject put(String key, String value) {
        return put(key, new JsonStringValue(value));
    }

    public Map<String, JsonValue> entries() {
        return fields;
    }

    public boolean isEmpty() {
        return fields.isEmpty();
    }
}
