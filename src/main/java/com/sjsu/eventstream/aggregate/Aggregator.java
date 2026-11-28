package com.sjsu.eventstream.aggregate;

import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.output.JsonObject;

import java.util.List;

/**
 * Strategy interface: one aggregation algorithm per record type. Main (or a
 * future orchestrator) depends only on this interface, never on a concrete
 * aggregator, so a brand-new record type's aggregation rules are added by
 * writing one new class, with zero changes to the classes that already
 * exist.
 * @param <T> the record type this strategy knows how to summarize
 */
public interface Aggregator<T extends Record> {
    JsonObject aggregate(List<T> records);
}
