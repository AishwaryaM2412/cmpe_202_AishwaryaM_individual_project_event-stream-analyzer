package com.sjsu.eventstream.classify;

import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.parse.ParsedLine;

import java.util.List;
import java.util.Optional;

/**
 * Runs a {@link ParsedLine} past each {@link Classifier} in order and
 * returns the first match. If none of the classifiers recognize the line
 * (missing keys, invalid values, or genuinely corrupted input), the line is
 * dropped - which is exactly the "skip silently and continue" behavior the
 * assignment asks for, with no special-case code required here.
 */
public final class ClassifierChain {

    private final List<Classifier> classifiers;

    public ClassifierChain(List<Classifier> classifiers) {
        this.classifiers = List.copyOf(classifiers);
    }

    public Optional<Record> classify(ParsedLine line) {
        for (Classifier classifier : classifiers) {
            Optional<Record> result = classifier.classify(line);
            if (result.isPresent()) {
                return result;
            }
        }
        return Optional.empty();
    }
}
