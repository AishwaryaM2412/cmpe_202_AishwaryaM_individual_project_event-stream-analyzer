package com.sjsu.eventstream.aggregate;

import com.sjsu.eventstream.model.SensorReading;
import com.sjsu.eventstream.output.JsonObject;
import com.sjsu.eventstream.output.JsonPrinter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SensorAggregatorTest {

    private final SensorAggregator aggregator = new SensorAggregator();
    private final JsonPrinter printer = new JsonPrinter();

    @Test
    void emptyInputProducesBareEmptyObject() {
        JsonObject result = aggregator.aggregate(List.of());
        assertEquals("{}\n", printer.print(result));
    }

    @Test
    void evenCountMedianIsAverageOfTwoMiddleValues() {
        // 40 and 50 -> median/average both 45, min 40, max 50, population std-dev 5.0
        List<SensorReading> readings = List.of(
                new SensorReading("humidity_percent", 40),
                new SensorReading("humidity_percent", 50));
        String json = printer.print(aggregator.aggregate(readings));

        assertTrue(json.contains("\"count\": 2"));
        assertTrue(json.contains("\"minimum\": 40"));
        assertTrue(json.contains("\"median\": 45"));
        assertTrue(json.contains("\"average\": 45"));
        assertTrue(json.contains("\"maximum\": 50"));
        // std_dev always keeps one decimal digit, even when the value is a whole number.
        assertTrue(json.contains("\"std_dev\": 5.0"));
    }

    @Test
    void oddCountMedianIsTheSingleMiddleValue() {
        List<SensorReading> readings = List.of(
                new SensorReading("temperature_celsius", 18.5),
                new SensorReading("temperature_celsius", 21.0),
                new SensorReading("temperature_celsius", 25.0));
        String json = printer.print(aggregator.aggregate(readings));
        assertTrue(json.contains("\"median\": 21"));
    }

    @Test
    void groupsIndependentlyBySensorName() {
        List<SensorReading> readings = List.of(
                new SensorReading("temperature_celsius", 21.5),
                new SensorReading("humidity_percent", 45));
        JsonObject result = aggregator.aggregate(readings);
        assertEquals(2, result.entries().size());
        assertTrue(result.entries().containsKey("temperature_celsius"));
        assertTrue(result.entries().containsKey("humidity_percent"));
    }

    @Test
    void decimalResultsRoundToOneDecimalPlace() {
        // values 1, 2, 2 -> average = 5/3 = 1.666... -> rounds to 1.7
        List<SensorReading> readings = List.of(
                new SensorReading("x", 1),
                new SensorReading("x", 2),
                new SensorReading("x", 2));
        String json = printer.print(aggregator.aggregate(readings));
        assertTrue(json.contains("\"average\": 1.7"));
    }
}
