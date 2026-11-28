package com.sjsu.eventstream.parse;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns one raw line of "key=value key2=\"value with spaces\"" text into a
 * {@link ParsedLine}. This class has exactly one job — tokenizing — and
 * knows nothing about sensors, devices, or access records. That separation
 * is what lets classification rules change without ever touching this file.
 *
 * Any token that doesn't look like a valid key=value pair (no '=', an
 * unterminated quote, etc.) is skipped rather than thrown as an exception:
 * the assignment requires corrupted lines to be silently ignored, not to
 * crash the run.
 */
public final class LineParser {

    /** Parses one line. Never returns null; a totally unparsable line yields an empty ParsedLine. */
    public ParsedLine parse(String line) {
        Map<String, String> fields = new LinkedHashMap<>();
        if (line == null) {
            return new ParsedLine(fields);
        }

        int i = 0;
        int len = line.length();

        while (i < len) {
            // Skip leading whitespace between tokens.
            while (i < len && Character.isWhitespace(line.charAt(i))) {
                i++;
            }
            if (i >= len) break;

            // Read the key: everything up to '=' or the next whitespace.
            int keyStart = i;
            while (i < len && line.charAt(i) != '=' && !Character.isWhitespace(line.charAt(i))) {
                i++;
            }
            String key = line.substring(keyStart, i);

            if (i >= len || line.charAt(i) != '=') {
                // No '=' followed this token (e.g. stray "!!!" or "###CORRUPTED").
                // Not a valid key=value pair - skip to the next whitespace and move on.
                while (i < len && !Character.isWhitespace(line.charAt(i))) {
                    i++;
                }
                continue;
            }

            // Consume the '='.
            i++;

            String value;
            if (i < len && line.charAt(i) == '"') {
                // Quoted value: read until the matching closing quote.
                int valueStart = i + 1;
                int closing = line.indexOf('"', valueStart);
                if (closing == -1) {
                    // Unterminated quote - treat the rest of the line as unparsable and stop.
                    break;
                }
                value = line.substring(valueStart, closing);
                i = closing + 1;
            } else {
                // Unquoted value: read until the next whitespace.
                int valueStart = i;
                while (i < len && !Character.isWhitespace(line.charAt(i))) {
                    i++;
                }
                value = line.substring(valueStart, i);
            }

            if (!key.isEmpty()) {
                fields.put(key, value);
            }
        }

        return new ParsedLine(fields);
    }
}
