package com.sjsu.eventstream.output;

/**
 * A tiny, self-contained JSON tree model (object / array / number / string).
 *
 * We don't reach for a full JSON library's generic "write any Java object"
 * serializer here, because the assignment has a surprisingly fussy numeric
 * formatting rule: "40" and "45.0" are both valid doubles, but the spec
 * wants them printed differently depending on whether the value happens to
 * be a whole number. Generic libraries make that kind of per-value decision
 * awkward. Pre-formatting each number into a {@link JsonNumberLiteral}
 * ourselves (see {@link com.sjsu.eventstream.aggregate.NumberFormatting})
 * and keeping a dumb tree + printer underneath keeps that formatting logic
 * in one obvious place instead of fighting a library's defaults.
 */
public sealed interface JsonValue permits JsonObject, JsonArray, JsonNumberLiteral, JsonStringValue {
}
