package com.sjsu.eventstream.output;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Strategy interface for writing one aggregated result to disk. Main only
 * knows about this interface. Adding a new output format - CSV alongside
 * JSON, say - means writing one new class that implements this interface
 * and is handed the same {@link JsonObject} tree the aggregators already
 * build; nothing about parsing, classification, or aggregation changes.
 */
public interface OutputWriter {
    void write(JsonObject data, Path outputFile) throws IOException;
}
