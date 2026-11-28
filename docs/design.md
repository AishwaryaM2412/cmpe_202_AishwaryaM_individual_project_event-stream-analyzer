---
title: "Event Stream Analyzer -- Design Document (Part I)"
---

# 1. Problem Statement

A smart building produces a constant mix of three kinds of events in one
plain-text log: physical sensor readings (temperature, humidity, and
whatever other sensors get added later), device state/alert events
(severity + which device), and door-access attempts (who, which door,
granted or denied, how long the decision took). Each line is a loose
`key=value` record, and lines are frequently missing fields, corrupted, or
carrying values that don't parse -- the application has to recognize which
of the three categories a line belongs to (if any), silently drop anything
it can't classify, and otherwise never stop processing on bad input.

Once classified, each category needs its own, fairly different, statistical
summary: sensors need per-sensor descriptive statistics (count, min, median,
mean, max, population standard deviation); device events need both a global
count per severity and a per-device "what's its most common severity"
breakdown with a defined tie-break rule; access records need per-door
latency percentiles, a granted/denied tally, and a security flag for users
with repeated denials. Those three summaries are written out as three
separate, independently-formatted JSON files.

The real engineering problem isn't the arithmetic -- it's that the
assignment explicitly asks for a design that keeps adding on to in the
future (a fourth record type, a different input encoding, a different
output encoding) without requiring a rewrite of code that already works and
is already tested. That requirement is what drove every structural decision
below: the moment a step in the pipeline (classify a line, summarize a
record list, write an output) starts asking "what kind of thing is this?",
it's a sign that step should be pulled behind an interface so new kinds can
be added beside the existing ones instead of edited into them.

# 2. Pattern Selection

## 2.1 Chain of Responsibility -- classification

**Where:** `Classifier` (interface) → `SensorClassifier`, `DeviceClassifier`,
`AccessClassifier`, run in sequence by `ClassifierChain`.

Each parsed line is handed to the first classifier in the chain. A
classifier either recognizes its own required keys (and valid values) and
returns a built `Record`, or declines and lets the chain try the next one.
If nothing in the chain recognizes the line, it's dropped -- satisfying
"skip it silently and continue processing" with no special-case code; an
empty result *is* the skip.

**Why this fits better than the obvious alternative.** The naive approach
here is one big function with an if/else-if chain: "if it has `sensor` and
`reading`, do X; else if it has `severity` and `device`, do Y; else if...".
That reads fine for three record types. It reads much worse once a fourth
and fifth type show up, because every new type means editing a function
that already works, with a growing risk of an early branch accidentally
swallowing a line meant for a later one (a more generic `Classifier` must
be ordered after a more specific one if their keys could ever overlap).
Chain of Responsibility turns each branch into its own class with its own
unit tests, and turns "add a record type" into "write a new class and
append it to a list" rather than "find the right spot to insert a new
`else if` in a function nobody wants to touch."

## 2.2 Strategy -- aggregation, input reading, and output writing

**Where:** `Aggregator<T>` (interface) → `SensorAggregator`,
`DeviceAggregator`, `AccessAggregator`; `InputReader` (interface) →
`KeyValueLineReader`; `OutputWriter` (interface) → `JsonFileWriter`.

Each of these three spots is "one interchangeable algorithm per kind of
thing," which is exactly what Strategy is for. `Main` never asks "is this a
sensor aggregator or a device aggregator?" -- it just holds three
`Aggregator<T>` references and calls `.aggregate(records)` on each. The same
goes for reading input (today: key=value text) and writing output (today:
pretty-printed JSON).

**Why this fits better than the obvious alternative.** The alternative is a
single `Aggregator` class with three methods (`aggregateSensors`,
`aggregateDevices`, `aggregateAccess`) and a single `OutputWriter` class
that knows how to serialize all three. That's not wrong, exactly, but it
means every one of those classes grows every time a new record type is
added, and it means a unit test for "does the sensor aggregation handle an
even-length list correctly" is sitting in the same file as device and
access logic it has nothing to do with. Strategy keeps each algorithm in
its own small, independently testable class, and -- critically for the
extensibility section below -- it's the reason a new input or output format
can be added as a brand new class that implements an existing interface,
rather than as a new branch inside an existing one.

# 3. Consequences

## Chain of Responsibility (classification)

**Benefits**
- Adding a record type never requires editing an existing classifier.
- Each classifier is a small, focused, independently-unit-testable class.
- The "skip silently" requirement falls out for free -- it's just "nothing
  in the chain returned a match" -- instead of needing its own code path.

**Drawbacks / trade-offs**
- More classes than a single function would have (one class per record
  type, plus the chain itself) -- for exactly three record types, a single
  function really would be shorter to *read* in one sitting.
- Order matters if two classifiers' required keys could ever overlap; the
  chain's ordering becomes a thing a future maintainer has to understand,
  not just each classifier in isolation.
- A line that's ambiguous between two record types is resolved by "whoever
  is earlier in the list wins," which is implicit unless documented (as it
  is here, in `Main`'s chain construction).

## Strategy (aggregation / input / output)

**Benefits**
- `Main` depends only on three interfaces, never on which concrete sensor,
  device, or access logic is running -- so swapping in a smarter sensor
  aggregator later touches nothing else.
- Each aggregation algorithm is unit-testable in complete isolation from
  parsing, classification, and file I/O.
- New input formats and output formats are additive: implement the
  interface, don't touch the pipeline.

**Drawbacks / trade-offs**
- Indirection: reading `Main` alone doesn't tell you *what* a
  `SensorAggregator` actually computes -- you have to open that class too.
  For a codebase this size that's a minor cost; it would matter more if
  `Main` were the only entry point anyone ever read.
- Slight duplication of structure across the three aggregators (each builds
  a `JsonObject`, groups records into a map, computes stats) that a shared
  abstract base class *could* factor out -- we chose not to, because the
  three record types' aggregations are different enough (flat per-sensor
  stats vs. a two-part severity/device breakdown vs. a three-part
  percentile/count/flag breakdown) that a forced common shape would likely
  cost more in awkward overrides than it would save in shared code.

# 4. Class Diagram

![Class diagram](class_diagram.png)

Both patterns are labeled directly on the diagram: `Main → Classifier` via
`ClassifierChain` is annotated **"Chain of Responsibility"**; `Main`'s three
arrows to `InputReader`, `Aggregator<T>`, and `OutputWriter` are each
annotated **"Strategy."**

# 5. Extensibility

This section works through the three hypothetical changes the assignment
asks about, in terms of exactly which classes are *added* versus *touched*.
In all three cases, **no existing class's core logic changes** -- the one
addition everywhere is a single `switch`/`if` branch in `Main` that routes
a newly-recognized record type to its new aggregator and output file, which
is unavoidable somewhere (something has to know the full list of record
types exists), but is a few lines of routing, not a rewrite of any
existing classifier, aggregator, or writer.

## 5.1 New record type: Network Logs (`bytes_in`, `bytes_out`, `interface`)

- **Add** `NetworkLogRecord` (a new `model` record implementing `Record`).
- **Add** `NetworkLogClassifier implements Classifier` -- checks for
  `bytes_in`, `bytes_out`, and `interface`, with the same "valid numeric
  value or decline" pattern `SensorClassifier` already uses.
- **Add** `NetworkLogAggregator implements Aggregator<NetworkLogRecord>` --
  whatever per-interface stats make sense (e.g. total bytes transferred,
  average throughput).
- **Touch** `Main`: append `new NetworkLogClassifier()` to the
  `ClassifierChain` list, add one more typed list and one more `case` in
  the classification switch, and write `network.json` the same way the
  other three files are written.
- **Nothing in** `SensorClassifier`, `DeviceClassifier`, `AccessClassifier`,
  or any existing `Aggregator` changes at all.

## 5.2 New input format: JSON Lines instead of key=value

- **Add** `JsonLinesReader implements InputReader` -- parses each line as a
  JSON object and produces the same `ParsedLine` type every classifier
  already consumes.
- **Touch** `Main`: swap which `InputReader` implementation gets
  constructed (or make it a CLI flag, e.g. `--format jsonl`).
- **Nothing in** `Classifier`, `Aggregator`, or `OutputWriter` changes,
  because none of them have ever seen a raw line -- they only ever see
  `ParsedLine` and `Record`, which are format-agnostic by design.

## 5.3 New output format: CSV in addition to JSON

- **Add** `CsvFileWriter implements OutputWriter` -- takes the exact same
  `JsonObject` tree the aggregators already build (it's really just "the
  aggregated-result tree," the name reflects where it started) and flattens
  it into CSV rows.
- **Touch** `Main`: construct a `CsvFileWriter` alongside (or instead of)
  the existing `JsonFileWriter` and call `.write(...)` with it too.
- **Nothing in** parsing, classification, or aggregation changes, because
  `OutputWriter` was deliberately kept as the single seam between "data
  the aggregators computed" and "bytes on disk."
