package com.sjsu.eventstream.model;

/** A single physical measurement, e.g. sensor=temperature_celsius reading=21.5 */
public record SensorReading(String sensor, double reading) implements Record {
}
