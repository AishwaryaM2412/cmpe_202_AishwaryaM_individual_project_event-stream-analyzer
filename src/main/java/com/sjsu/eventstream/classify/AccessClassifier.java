package com.sjsu.eventstream.classify;

import com.sjsu.eventstream.model.AccessRecord;
import com.sjsu.eventstream.model.AccessResult;
import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.parse.ParsedLine;

import java.util.Optional;

//Matches lines with all four of: user, door, result (GRANTED/DENIED), duration_ms (integer).
public final class AccessClassifier implements Classifier {

    @Override
    public Optional<Record> classify(ParsedLine line) {
        if (!line.has("user") || !line.has("door") || !line.has("result") || !line.has("duration_ms")) {
            return Optional.empty();
        }
        String user = line.get("user");
        String door = line.get("door");
        AccessResult result = AccessResult.fromString(line.get("result"));
        Long durationMs = parseLong(line.get("duration_ms"));

        if (user.isEmpty() || door.isEmpty() || result == null || durationMs == null) {
            return Optional.empty();
        }
        return Optional.of(new AccessRecord(user, door, result, durationMs));
    }

    private Long parseLong(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }
}
