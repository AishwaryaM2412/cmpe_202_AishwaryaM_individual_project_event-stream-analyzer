package com.sjsu.eventstream.parse;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Strategy interface for turning a whole input file into {@link ParsedLine}s.
 * The pipeline (Main) only ever talks to this interface, never to a concrete
 * reader. Supporting a new wire format - JSON Lines instead of key=value,
 * say - means writing one new class that implements this interface; nothing
 * else in the application changes.
 */
public interface InputReader {
    List<ParsedLine> readAll(Path file) throws IOException;
}
