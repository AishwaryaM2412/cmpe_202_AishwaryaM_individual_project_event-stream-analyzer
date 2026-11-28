package com.sjsu.eventstream.output;

import java.util.ArrayList;
import java.util.List;

public final class JsonArray implements JsonValue {

    private final List<JsonValue> items = new ArrayList<>();

    public JsonArray add(JsonValue value) {
        items.add(value);
        return this;
    }

    public JsonArray addString(String value) {
        return add(new JsonStringValue(value));
    }

    public List<JsonValue> items() {
        return items;
    }
}
