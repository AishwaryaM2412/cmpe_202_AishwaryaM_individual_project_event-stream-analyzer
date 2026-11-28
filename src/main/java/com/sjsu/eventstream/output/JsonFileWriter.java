package com.sjsu.eventstream.output;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Default {@link OutputWriter}: pretty-printed JSON with 2-space indentation. */
public final class JsonFileWriter implements OutputWriter {

    private final JsonPrinter printer = new JsonPrinter();

    @Override
    public void write(JsonObject data, Path outputFile) throws IOException {
        String json = printer.print(data);
        Files.writeString(outputFile, json, StandardCharsets.UTF_8);
    }
}
