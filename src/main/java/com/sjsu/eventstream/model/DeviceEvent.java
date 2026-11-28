package com.sjsu.eventstream.model;

/** A device state change or alert, e.g. severity=ERROR device=door-lock-07 */
public record DeviceEvent(Severity severity, String device) implements Record {
}
