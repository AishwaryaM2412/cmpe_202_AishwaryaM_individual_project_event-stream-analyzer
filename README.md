# Event Stream Analyzer

A command-line tool that reads a plain-text stream of IoT / smart-building
event records, classifies each line as a **Sensor Reading**, **Device
Event**, or **Access Record**, and writes aggregated statistics for each
type into its own JSON file.

## Build

Requires Java 17+ and Maven.

```bash
mvn clean package
```

This produces a single runnable jar at `target/analyzer.jar` (all
dependencies bundled in - there are none beyond JUnit, which is test-only).

## Run

```bash
java -jar target/analyzer.jar --file events.txt --outdir results/
```

| Argument | Required | Description |
|---|---|---|
| `--file <filename.txt>` | Yes | Path to the input file |
| `--outdir <directory>` | No | Output directory (default: current directory) |

A missing `--file`, or a `--file` that doesn't exist, prints a clear error
to stderr and exits with a non-zero status.

Three files are always written, even if a record type never occurred in the
input (in which case the file is a bare `{}`):

- `sensors.json`
- `devices.json`
- `access.json`

## Run the tests

```bash
mvn test
```

There are 45 JUnit 5 tests across 10 test classes, covering the parser,
each classifier, each aggregator, the shared statistics helpers, and the
number-formatting rules, including the edge cases called out below.

> **A note on how these tests were verified.** The sandbox this project was
> built in cannot reach Maven Central (only a short allow-list of package
> registries is reachable from it), so `mvn test` could not actually be
> executed there. Every piece of aggregation/parsing logic was instead
> hand-verified with a throwaway harness run directly against the compiled
> `.java` sources (no JUnit involved) - the exact sample input from the
> assignment was run end-to-end and the resulting `sensors.json`,
> `devices.json`, and `access.json` were checked by hand against the rules
> in the spec, along with the empty-input case, missing-file case, and
> quoted-value parsing. The JUnit test files mirror that already-verified
> logic one-to-one. They should pass cleanly the first time you run
> `mvn test` on a machine with normal internet access - but since this is a
> graded assignment, **please actually run them yourself** rather than
> taking that on faith.

## Design rules this implementation follows exactly

- **Median** (even-length list): average of the two middle values.
- **Standard deviation**: population std-dev, divide by N (not N-1).
- **Percentiles** (`50_percentile`, `90_percentile`, `99_percentile`):
  nearest-rank method. For a sorted list of N values, the p-th percentile is
  the value at index `ceil(p/100 * N) - 1` (0-indexed). This is why the
  50th percentile and the median can disagree on an even-length list -
  that's intentional, not a bug.
- **Number formatting**: `minimum`, `median`, `average`, and `maximum` are
  rounded to 1 decimal place, but print with no decimal point at all when
  the rounded result is a whole number (`40`, not `40.0`). `std_dev` is the
  one exception: it always keeps exactly one decimal digit, even when that
  digit is `0` (`5.0`, not `5`) - this matches the worked example in the
  assignment PDF (`"std_dev": 5.0` for an exactly-5 population std-dev)
  rather than the more general wording a paragraph above it, which would
  otherwise suggest `std_dev` should also drop a trailing `.0`. If your
  grader reads that line differently, it's a one-line change in
  `NumberFormatting.roundKeepOneDecimal`.
- **Severity tie-break** (`most_frequent_severity`): when two or more
  severities on a device are tied for the highest count, the higher
  severity wins. Order, highest to lowest: `CRITICAL > ERROR > WARN > INFO`.
- **Malformed/corrupted lines**: skipped silently, processing continues.
- **Empty record type**: still writes the output file, containing `{}`.

## Design patterns used (see `docs/design.pdf` for the full write-up)

1. **Chain of Responsibility** - `Classifier` / `ClassifierChain`. Each
   classifier either builds the one record type it recognizes or declines,
   letting the next classifier try.
2. **Strategy** - `Aggregator<T>` (one implementation per record type),
   `InputReader` (one implementation per input format), and `OutputWriter`
   (one implementation per output format). The pipeline in `Main` only ever
   talks to these interfaces.

Both patterns exist specifically to satisfy the "add a new record type /
input format / output format without touching existing classes" requirement
- see the Extensibility section of the design doc for exactly which new
classes each hypothetical change would require.

## Project layout

```
src/main/java/com/sjsu/eventstream/
  Main.java                 - CLI entry point and pipeline wiring
  model/                    - Record, SensorReading, DeviceEvent, AccessRecord, enums
  parse/                    - LineParser, ParsedLine, InputReader, KeyValueLineReader
  classify/                 - Classifier, ClassifierChain, and the 3 concrete classifiers
  aggregate/                - Aggregator<T>, Stats, NumberFormatting, and the 3 concrete aggregators
  output/                   - JsonValue tree, JsonPrinter, OutputWriter, JsonFileWriter
src/test/java/com/sjsu/eventstream/
  parse/, classify/, aggregate/   - the JUnit 5 test suite
docs/
  design.pdf                - Part I: problem statement, patterns, consequences, class diagram, extensibility
sample/
  sample_events.txt         - the exact sample input from the assignment PDF
```
