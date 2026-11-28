package com.sjsu.eventstream.classify;

import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.parse.ParsedLine;

import java.util.Optional;

/**
 * One link in the classification Chain of Responsibility. Each classifier
 * inspects a {@link ParsedLine} and either builds the one record type it
 * knows about, or declines by returning {@link Optional#empty()} so the
 * chain can try the next classifier.
 *
 * Adding a new record type (e.g. Network Logs) never means editing an
 * existing classifier's if/else logic - it means writing one new class
 * that implements this interface and appending it to the chain.
 */
public interface Classifier {
    Optional<Record> classify(ParsedLine line);
}
