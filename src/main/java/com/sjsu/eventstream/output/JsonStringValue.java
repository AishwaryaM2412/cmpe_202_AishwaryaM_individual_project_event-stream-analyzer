package com.sjsu.eventstream.output;

public final class JsonStringValue implements JsonValue {

    private final String value;

    public JsonStringValue(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
