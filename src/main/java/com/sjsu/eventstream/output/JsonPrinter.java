package com.sjsu.eventstream.output;

import java.util.Iterator;
import java.util.Map;

/** Pretty-prints a {@link JsonValue} tree with 2-space indentation. */
public final class JsonPrinter {

    private static final String INDENT_UNIT = "  ";

    public String print(JsonValue value) {
        StringBuilder sb = new StringBuilder();
        write(value, sb, 0);
        sb.append('\n');
        return sb.toString();
    }

    private void write(JsonValue value, StringBuilder sb, int depth) {
        // Plain instanceof pattern matching (stable since Java 16) rather than a
        // pattern-matching switch, which is only a preview feature before Java 21.
        if (value instanceof JsonObject obj) {
            writeObject(obj, sb, depth);
        } else if (value instanceof JsonArray arr) {
            writeArray(arr, sb, depth);
        } else if (value instanceof JsonNumberLiteral num) {
            sb.append(num.literal());
        } else if (value instanceof JsonStringValue str) {
            writeEscapedString(str.value(), sb);
        }
    }

    private void writeObject(JsonObject obj, StringBuilder sb, int depth) {
        if (obj.isEmpty()) {
            sb.append("{}");
            return;
        }
        sb.append("{\n");
        Iterator<Map.Entry<String, JsonValue>> it = obj.entries().entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, JsonValue> entry = it.next();
            indent(sb, depth + 1);
            writeEscapedString(entry.getKey(), sb);
            sb.append(": ");
            write(entry.getValue(), sb, depth + 1);
            if (it.hasNext()) sb.append(',');
            sb.append('\n');
        }
        indent(sb, depth);
        sb.append('}');
    }

    private void writeArray(JsonArray arr, StringBuilder sb, int depth) {
        if (arr.items().isEmpty()) {
            sb.append("[]");
            return;
        }
        sb.append("[\n");
        Iterator<JsonValue> it = arr.items().iterator();
        while (it.hasNext()) {
            JsonValue item = it.next();
            indent(sb, depth + 1);
            write(item, sb, depth + 1);
            if (it.hasNext()) sb.append(',');
            sb.append('\n');
        }
        indent(sb, depth);
        sb.append(']');
    }

    private void indent(StringBuilder sb, int depth) {
        sb.append(INDENT_UNIT.repeat(depth));
    }

    private void writeEscapedString(String s, StringBuilder sb) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        sb.append('"');
    }
}