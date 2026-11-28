package com.sjsu.eventstream.aggregate;

import com.sjsu.eventstream.model.DeviceEvent;
import com.sjsu.eventstream.model.Severity;
import com.sjsu.eventstream.output.JsonObject;
import com.sjsu.eventstream.output.JsonPrinter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DeviceAggregatorTest {

    private final DeviceAggregator aggregator = new DeviceAggregator();
    private final JsonPrinter printer = new JsonPrinter();

    @Test
    void emptyInputProducesBareEmptyObject() {
        JsonObject result = aggregator.aggregate(List.of());
        assertEquals("{}\n", printer.print(result));
    }

    @Test
    void tiedSeverityCountsBreakTowardTheHigherSeverity() {
        // thermostat-01: one INFO, one WARN -> tied at 1 each -> WARN wins (higher than INFO)
        List<DeviceEvent> events = List.of(
                new DeviceEvent(Severity.INFO, "thermostat-01"),
                new DeviceEvent(Severity.WARN, "thermostat-01"));
        String json = printer.print(aggregator.aggregate(events));
        assertTrue(json.contains("\"most_frequent_severity\": \"WARN\""));
    }

    @Test
    void criticalWinsTiebreakOverErrorWarnAndInfo() {
        List<DeviceEvent> events = List.of(
                new DeviceEvent(Severity.ERROR, "door-lock-07"),
                new DeviceEvent(Severity.CRITICAL, "door-lock-07"));
        String json = printer.print(aggregator.aggregate(events));
        assertTrue(json.contains("\"most_frequent_severity\": \"CRITICAL\""));
    }

    @Test
    void clearMajorityWinsWithoutNeedingATiebreak() {
        List<DeviceEvent> events = List.of(
                new DeviceEvent(Severity.INFO, "thermostat-01"),
                new DeviceEvent(Severity.INFO, "thermostat-01"),
                new DeviceEvent(Severity.INFO, "thermostat-01"),
                new DeviceEvent(Severity.WARN, "thermostat-01"));
        String json = printer.print(aggregator.aggregate(events));
        assertTrue(json.contains("\"total\": 4"));
        assertTrue(json.contains("\"most_frequent_severity\": \"INFO\""));
    }

    @Test
    void bySeverityCountsAggregateAcrossAllDevices() {
        List<DeviceEvent> events = List.of(
                new DeviceEvent(Severity.CRITICAL, "door-lock-07"),
                new DeviceEvent(Severity.ERROR, "door-lock-07"),
                new DeviceEvent(Severity.ERROR, "thermostat-01"));
        String json = printer.print(aggregator.aggregate(events));
        assertTrue(json.contains("\"CRITICAL\": 1"));
        assertTrue(json.contains("\"ERROR\": 2"));
    }
}
