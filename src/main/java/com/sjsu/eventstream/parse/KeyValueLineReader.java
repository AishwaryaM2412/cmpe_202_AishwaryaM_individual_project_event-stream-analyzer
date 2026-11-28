package com.sjsu.eventstream.parse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Default {@link InputReader} for the "ts=... sensor=... reading=..." text
 * format described in the assignment. Blank lines are skipped before they
 * ever reach {@link LineParser}.
 */
public final class KeyValueLineReader implements InputReader {

    private final LineParser lineParser = new LineParser();

    @Override
    public List<ParsedLine> readAll(Path file) throws IOException {
        List<String> rawLines = Files.readAllLines(file);
        List<ParsedLine> parsed = new ArrayList<>();
        for (String raw : rawLines) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            parsed.add(lineParser.parse(raw));
        }
        return parsed;
    }
}
