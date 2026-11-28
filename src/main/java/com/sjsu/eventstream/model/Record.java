package com.sjsu.eventstream.model;

/**
 * Marker interface for every classified event in the stream.
 *
 * Keeping this as an empty marker (rather than a fat base class) is
 * deliberate: it lets the Chain of Responsibility classifiers and the
 * Strategy aggregators each depend only on the concrete record type they
 * care about, instead of a shared superclass that would start accumulating
 * unrelated fields as new record types are added.
 */
public interface Record {
}
