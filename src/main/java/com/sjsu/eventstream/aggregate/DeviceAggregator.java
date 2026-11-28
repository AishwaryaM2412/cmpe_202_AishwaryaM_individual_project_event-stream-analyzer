package com.sjsu.eventstream.aggregate;

import com.sjsu.eventstream.model.DeviceEvent;
import com.sjsu.eventstream.model.Severity;
import com.sjsu.eventstream.output.JsonNumberLiteral;
import com.sjsu.eventstream.output.JsonObject;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Strategy for Device Events: a global count per severity, plus a per-device
 * total and "most frequent severity" (ties broken in favor of the higher
 * severity: CRITICAL > ERROR > WARN > INFO).
 */
public final class DeviceAggregator implements Aggregator<DeviceEvent> {

    @Override
    public JsonObject aggregate(java.util.List<DeviceEvent> records) {
        if (records.isEmpty()) {
            // The assignment asks for a bare {} when a record type has zero
            // occurrences, not an empty-but-shaped skeleton with empty
            // by_severity/by_device objects inside it.
            return new JsonObject();
        }

        Map<Severity, Integer> bySeverity = new EnumMap<>(Severity.class);
        Map<String, Map<Severity, Integer>> perDeviceSeverityCounts = new LinkedHashMap<>();

        for (DeviceEvent event : records) {
            bySeverity.merge(event.severity(), 1, Integer::sum);
            perDeviceSeverityCounts
                    .computeIfAbsent(event.device(), d -> new EnumMap<>(Severity.class))
                    .merge(event.severity(), 1, Integer::sum);
        }

        JsonObject bySeverityJson = new JsonObject();
        for (Map.Entry<Severity, Integer> entry : bySeverity.entrySet()) {
            bySeverityJson.put(entry.getKey().name(), JsonNumberLiteral.of(entry.getValue()));
        }

        JsonObject byDeviceJson = new JsonObject();
        for (Map.Entry<String, Map<Severity, Integer>> deviceEntry : perDeviceSeverityCounts.entrySet()) {
            Map<Severity, Integer> counts = deviceEntry.getValue();

            int total = counts.values().stream().mapToInt(Integer::intValue).sum();
            Severity mostFrequent = mostFrequentSeverity(counts);

            JsonObject deviceStats = new JsonObject();
            deviceStats.put("total", JsonNumberLiteral.of(total));
            deviceStats.put("most_frequent_severity", mostFrequent.name());

            byDeviceJson.put(deviceEntry.getKey(), deviceStats);
        }

        JsonObject root = new JsonObject();
        root.put("by_severity", bySeverityJson);
        root.put("by_device", byDeviceJson);
        return root;
    }

    //Highest count wins; ties go to the higher severity (CRITICAL > ERROR > WARN > INFO).
    private Severity mostFrequentSeverity(Map<Severity, Integer> counts) {
        Severity best = null;
        int bestCount = -1;
        for (Map.Entry<Severity, Integer> entry : counts.entrySet()) {
            Severity severity = entry.getKey();
            int count = entry.getValue();
            if (count > bestCount || (count == bestCount && severity.ordinal() > best.ordinal())) {
                best = severity;
                bestCount = count;
            }
        }
        return best;
    }
}
