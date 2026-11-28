package com.sjsu.eventstream.model;

//A badge/credential attempt, e.g. user=user-42 door=door-A result=DENIED duration_ms=30
public record AccessRecord(String user, String door, AccessResult result, long durationMs) implements Record {
}
