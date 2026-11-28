package com.sjsu.eventstream.aggregate;

import com.sjsu.eventstream.model.AccessRecord;
import com.sjsu.eventstream.model.AccessResult;
import com.sjsu.eventstream.output.JsonArray;
import com.sjsu.eventstream.output.JsonNumberLiteral;
import com.sjsu.eventstream.output.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Strategy for Access Records: per-door latency percentiles, granted/denied
 * counts, and a security flag for users with 3+ denied attempts on that door.
 */
public final class AccessAggregator implements Aggregator<AccessRecord> {

    private static final int MIN_DENIED_TO_FLAG = 3;

    @Override
    public JsonObject aggregate(List<AccessRecord> records) {
        Map<String, List<Long>> durationsByDoor = new LinkedHashMap<>();
        Map<String, Integer> grantedByDoor = new LinkedHashMap<>();
        Map<String, Integer> deniedByDoor = new LinkedHashMap<>();
        Map<String, Map<String, Integer>> deniedByDoorAndUser = new LinkedHashMap<>();

        for (AccessRecord record : records) {
            String door = record.door();
            durationsByDoor.computeIfAbsent(door, d -> new ArrayList<>()).add(record.durationMs());

            if (record.result() == AccessResult.GRANTED) {
                grantedByDoor.merge(door, 1, Integer::sum);
            } else {
                deniedByDoor.merge(door, 1, Integer::sum);
                deniedByDoorAndUser
                        .computeIfAbsent(door, d -> new LinkedHashMap<>())
                        .merge(record.user(), 1, Integer::sum);
            }
        }

        JsonObject root = new JsonObject();
        for (Map.Entry<String, List<Long>> entry : durationsByDoor.entrySet()) {
            String door = entry.getKey();
            List<Long> durations = new ArrayList<>(entry.getValue());
            Collections.sort(durations);

            JsonObject decisionTimes = new JsonObject();
            decisionTimes.put("min", JsonNumberLiteral.of(durations.get(0)));
            decisionTimes.put("50_percentile", JsonNumberLiteral.of(Stats.percentile(durations, 50)));
            decisionTimes.put("90_percentile", JsonNumberLiteral.of(Stats.percentile(durations, 90)));
            decisionTimes.put("99_percentile", JsonNumberLiteral.of(Stats.percentile(durations, 99)));
            decisionTimes.put("max", JsonNumberLiteral.of(durations.get(durations.size() - 1)));

            JsonObject results = new JsonObject();
            results.put("GRANTED", JsonNumberLiteral.of(grantedByDoor.getOrDefault(door, 0)));
            results.put("DENIED", JsonNumberLiteral.of(deniedByDoor.getOrDefault(door, 0)));

            JsonArray flaggedUsers = new JsonArray();
            Map<String, Integer> deniedUsers = deniedByDoorAndUser.getOrDefault(door, Map.of());
            // TreeSet for alphabetical, deterministic ordering in the output.
            for (String user : new TreeSet<>(deniedUsers.keySet())) {
                if (deniedUsers.get(user) >= MIN_DENIED_TO_FLAG) {
                    flaggedUsers.addString(user);
                }
            }

            JsonObject doorStats = new JsonObject();
            doorStats.put("decision_times", decisionTimes);
            doorStats.put("results", results);
            doorStats.put("flagged_users", flaggedUsers);

            root.put(door, doorStats);
        }
        return root;
    }
}
