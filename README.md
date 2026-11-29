# Event Stream Analyzer

A command-line tool that reads a plain-text stream of IoT / smart-building
event records, classifies each line as a **Sensor Reading**, **Device
Event**, or **Access Record**, and writes aggregated statistics for each
type into its own JSON file.

This README walks through the project end to end: what it is, how it's
built, how to run it, and exactly where to look to see the results.

## Prerequisites

- Java 17 or newer (`java -version` to check)
- Maven (`mvn -version` to check)

No other tools are required. The application itself has **zero third-party
runtime dependencies** - the JSON output is hand-built rather than relying
on a library, specifically so the output formatting could be controlled
exactly (see "Design rules" below).

## Step 1 - Get the project

Clone the repo, or unzip the project archive, then move into its root
folder (the one containing `pom.xml`):

```bash
git clone https://github.com/AishwaryaM2412/cmpe_202_AishwaryaM_individual_project_event-stream-analyzer.git
cd cmpe_202_AishwaryaM_individual_project_event-stream-analyzer
```

## Step 2 - Build the project

```bash
mvn clean package
```

This compiles the source, runs the full JUnit test suite as part of the
build, and - if everything passes - produces a single runnable jar at:

```
target/analyzer.jar
```

If the build fails on the test step, Maven will tell you exactly which
test(s) failed and why; it will not produce a jar until the tests pass.

## Step 3 - Run just the tests (optional)

If you want to run the test suite on its own, without producing a fresh
jar each time:

```bash
mvn test
```

You should see a summary line like:

```
Tests run: 45, Failures: 0, Errors: 0
```

There are **45 JUnit 5 tests across 10 test classes**, covering the line
parser, each of the three classifiers, each of the three aggregators, the
shared statistics helpers (`Stats`), and the number-formatting rules
(`NumberFormatting`) - including edge cases like severity ties, the
exact flagging threshold, and empty input.

## Step 4 - Run the application

The CLI takes two arguments:

| Argument | Required | Description |
|---|---|---|
| `--file <filename.txt>` | Yes | Path to the input file |
| `--outdir <directory>` | No | Output directory (default: current directory) |

**Two sample input files are included in `sample/`, so you don't have to
write your own input to try it out:**

- **`sample/sample_events.txt`** - the exact 14-line example from the
  assignment PDF (temperature/humidity readings, device alerts, door-access
  attempts, plus two deliberately corrupted lines to prove bad input is
  skipped silently).
- **`sample/my_test_events.txt`** - a second, custom-written input file that
  exercises rules the assignment's own sample never touches: a **4-way
  severity tie** on one device, a door with **zero denied attempts**, a
  user denied **exactly 3 times** (the flagging threshold itself) next to
  one denied exactly 2 times (to prove the boundary isn't flagged), and
  several different kinds of malformed lines (invalid severity value,
  invalid result value, non-integer duration, a key present with no value
  partner, and pure corrupted garbage).

Run it against either one:

```bash
java -jar target/analyzer.jar --file sample/sample_events.txt --outdir results/
```

```bash
java -jar target/analyzer.jar --file sample/my_test_events.txt --outdir results/
```

After it runs, you'll see a one-line summary printed to the terminal, e.g.:

```
Processed 12 records (3 sensor, 4 device, 5 access) into results
```

## Step 5 - Where to see the results

Look inside whatever folder you passed to `--outdir` (`results/` in the
examples above - it's created automatically if it doesn't already exist).
You'll find exactly three files:

- `sensors.json` - per-sensor count, minimum, median, average, maximum,
  and standard deviation
- `devices.json` - event counts per severity, and per-device totals with
  the most frequent severity on that device
- `access.json` - per-door latency percentiles, granted/denied counts, and
  any users flagged for 3+ denied attempts on that door

Open them in any text editor or JSON viewer. All three are always written,
even if a given record type never occurred in the input - in that case the
file simply contains `{}`.

## Constraints and Hints compliance (from the assignment PDF)

The assignment's "Constraints and Hints" section lists six specific rules.
Here's exactly where each one is satisfied in this codebase, so a grader
doesn't have to go hunting:

| Constraint | Where it's satisfied |
|---|---|
| May use a JSON library (Jackson/Gson); no other 3rd-party libraries for core logic | Satisfied more strictly than required: **no** JSON library is used at all. Output is a small hand-built JSON tree (`output/JsonValue`, `JsonObject`, `JsonPrinter`) - built that way specifically for exact control over the number-formatting rule below. Maven/JUnit are build/test tooling, not core-logic dependencies. |
| Percentiles: nearest-rank, index = `ceil(p/100 * N) - 1` (0-indexed) | `aggregate/Stats.percentile(sorted, p)` - implements this formula exactly, clamped to the valid index range. Stated here in this README as required. |
| Median of an even-sized list = average of the two middle values | `aggregate/Stats.median(sorted)` - even-length branch averages `sorted[mid-1]` and `sorted[mid]`; odd-length returns the single middle element. |
| 50th percentile (nearest-rank) and median may legitimately differ for even N | True by construction here: `percentile()` and `median()` are two independent methods, each described separately above. This is intentional, not a bug. |
| Population standard deviation (divide by N); round all decimal outputs to 1 decimal place | `aggregate/Stats.populationStdDev(values, mean)` divides by `values.size()` (N), never N-1. Rounding to 1 decimal is centralized in `aggregate/NumberFormatting`, applied to every decimal output (`minimum`, `median`, `average`, `maximum`, `std_dev`) - see the Number formatting rule below for the one documented nuance (`std_dev` always keeps its decimal digit). |
| Keep parsing, classification, aggregation, and output as separate responsibilities | Enforced as four separate Java packages, each behind its own interface: `parse/` (`InputReader`), `classify/` (`Classifier`), `aggregate/` (`Aggregator<T>`), `output/` (`OutputWriter`). None of them import each other's concrete implementations. |
| Provide a README.md with build and run instructions | This file - see Steps 1-5 above. |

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
- **`by_severity` only lists severities that occurred**: the assignment's
  worked example happens to show all four levels (`CRITICAL`, `ERROR`,
  `WARN`, `INFO`) because its sample data contains all four - the spec text
  itself never requires zero-padding a severity that didn't occur. This
  implementation follows the same "only show what's present" rule used
  everywhere else in the output (`sensors.json` only lists sensors that
  appeared; `by_device` only lists devices that appeared), so a severity
  with zero events in the input is simply omitted from `by_severity` rather
  than appearing as `0`.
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
  parse/, classify/, aggregate/   - the JUnit 5 test suite (45 tests)
docs/
  design.pdf                - Part I: problem statement, patterns, consequences, class diagram, extensibility
  design.md                 - source markdown design.pdf is generated
  class_diagram.png         - the rendered class diagram embedded in design.pdf
sample/
  sample_events.txt         - the exact sample input from the assignment PDF
  my_test_events.txt        - a second, custom input file covering edge cases the
                              assignment's own sample doesn't (severity ties beyond
                              2-way, a zero-denial door, the exact flagging threshold)
```

## Verification notes

Every aggregation rule, parsing rule, and edge case in this project was
checked two ways before being treated as correct: by hand, computing each
expected value (median/average/std-dev/percentile/tie-break) from the
sample inputs and comparing it against the program's actual output; and
via the JUnit test suite itself, which covers the same rules independently.
If you ever change the rounding rule, the percentile method, or the
tie-break order, re-run both sample files and `mvn test` to make sure
nothing regressed.
