package com.sjsu.eventstream.classify;

import com.sjsu.eventstream.model.DeviceEvent;
import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.model.Severity;
import com.sjsu.eventstream.parse.ParsedLine;

import java.util.Optional;

/** Matches lines with a valid {@code severity} key and a {@code device} key. */
public final class DeviceClassifier implements Classifier {

    @Override
    public Optional<Record> classify(ParsedLine line) {
        if (!line.has("severity") || !line.has("device")) {
            return Optional.empty();
        }
        Severity severity = Severity.fromString(line.get("severity"));
        String device = line.get("device");
        if (severity == null || device.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new DeviceEvent(severity, device));
    }
}
