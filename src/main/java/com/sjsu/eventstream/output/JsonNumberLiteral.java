package com.sjsu.eventstream.output;

/**
 * A number whose exact printed text has already been decided by the caller
 * (e.g. "40" vs "21.3"). Printed verbatim, unquoted, with no further
 * formatting - see {@link com.sjsu.eventstream.aggregate.NumberFormatting}
 * for where that text comes from.
 */
public final class JsonNumberLiteral implements JsonValue {

    private final String literal;

    public JsonNumberLiteral(String literal) {
        this.literal = literal;
    }

    public static JsonNumberLiteral of(long value) {
        return new JsonNumberLiteral(Long.toString(value));
    }

    public String literal() {
        return literal;
    }
}
