package com.sjsu.eventstream.aggregate;

import com.sjsu.eventstream.model.AccessRecord;
import com.sjsu.eventstream.model.AccessResult;
import com.sjsu.eventstream.output.JsonObject;
import com.sjsu.eventstream.output.JsonPrinter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AccessAggregatorTest {

    private final AccessAggregator aggregator = new AccessAggregator();
    private final JsonPrinter printer = new JsonPrinter();

    @Test
    void emptyInputProducesBareEmptyObject() {
        JsonObject result = aggregator.aggregate(List.of());
        assertEquals("{}\n", printer.print(result));
    }

    @Test
    void nearestRankPercentilesMatchTheWorkedExampleFromTheSpec() {
        // door-A sorted durations: 12, 20, 28(ish)... use the exact illustrative set 12,15,...
        // Build a sorted set of 8 values where percentiles are easy to hand-verify:
        // values: 12, 18, 20, 22, 25, 30, 45, 60  (N=8)
        List<AccessRecord> records = List.of(
                new AccessRecord("u1", "door-A", AccessResult.GRANTED, 12),
                new AccessRecord("u2", "door-A", AccessResult.GRANTED, 18),
                new AccessRecord("u3", "door-A", AccessResult.GRANTED, 20),
                new AccessRecord("u4", "door-A", AccessResult.GRANTED, 22),
                new AccessRecord("u5", "door-A", AccessResult.GRANTED, 25),
                new AccessRecord("u6", "door-A", AccessResult.GRANTED, 30),
                new AccessRecord("u7", "door-A", AccessResult.GRANTED, 45),
                new AccessRecord("u8", "door-A", AccessResult.GRANTED, 60));
        String json = printer.print(aggregator.aggregate(records));

        // 50th percentile: ceil(0.5*8)-1 = index 3 -> value 22
        assertTrue(json.contains("\"50_percentile\": 22"));
        // 90th percentile: ceil(0.9*8)-1 = ceil(7.2)-1 = 8-1 = index 7 -> value 60
        assertTrue(json.contains("\"90_percentile\": 60"));
        // 99th percentile: ceil(0.99*8)-1 = ceil(7.92)-1 = 8-1 = index 7 -> value 60
        assertTrue(json.contains("\"99_percentile\": 60"));
        assertTrue(json.contains("\"min\": 12"));
        assertTrue(json.contains("\"max\": 60"));
    }

    @Test
    void grantedAndDeniedAreCountedSeparatelyPerDoor() {
        List<AccessRecord> records = List.of(
                new AccessRecord("u1", "door-A", AccessResult.GRANTED, 18),
                new AccessRecord("u2", "door-A", AccessResult.DENIED, 30));
        String json = printer.print(aggregator.aggregate(records));
        assertTrue(json.contains("\"GRANTED\": 1"));
        assertTrue(json.contains("\"DENIED\": 1"));
    }

    @Test
    void userWithThreeOrMoreDeniedAttemptsIsFlagged() {
        List<AccessRecord> records = List.of(
                new AccessRecord("user-42", "door-A", AccessResult.DENIED, 30),
                new AccessRecord("user-42", "door-A", AccessResult.DENIED, 28),
                new AccessRecord("user-42", "door-A", AccessResult.DENIED, 35),
                new AccessRecord("user-08", "door-A", AccessResult.GRANTED, 18));
        String json = printer.print(aggregator.aggregate(records));
        assertTrue(json.contains("\"flagged_users\": [\n      \"user-42\"\n    ]"));
    }

    @Test
    void userWithOnlyTwoDeniedAttemptsIsNotFlagged() {
        List<AccessRecord> records = List.of(
                new AccessRecord("user-17", "door-B", AccessResult.DENIED, 30),
                new AccessRecord("user-17", "door-B", AccessResult.DENIED, 28));
        JsonObject result = aggregator.aggregate(records);
        String json = printer.print(result);
        assertTrue(json.contains("\"flagged_users\": []"));
    }

    @Test
    void doorsAreAggregatedIndependently() {
        List<AccessRecord> records = List.of(
                new AccessRecord("u1", "door-A", AccessResult.GRANTED, 18),
                new AccessRecord("u2", "door-B", AccessResult.GRANTED, 12));
        JsonObject result = aggregator.aggregate(records);
        assertEquals(2, result.entries().size());
        assertTrue(result.entries().containsKey("door-A"));
        assertTrue(result.entries().containsKey("door-B"));
    }
}
