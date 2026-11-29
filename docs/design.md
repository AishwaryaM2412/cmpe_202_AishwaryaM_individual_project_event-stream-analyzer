---
title: "Event Stream Analyzer -- Design Document (Part I)"
---

# 1. Problem Statement

A smart building will generate a continuous stream of data including sensor data, device
status/issue and attempted door entries (person attempting, door and accept/reject status
plus the time taken to make a decision). Lines generally have missing, incorrect or
non-interpretable information. Classifying each line into one or none of the 3 above types is
therefore essential. Unclassifiable lines are quietly ignored and processing is never halted
by poor quality information.

Following classification, each data type requires its own, somewhat distinct, analysis.
Sensor data must be analysed individually for each sensor and include statistics such as
total, minimum, median, average and maximum values alongside population standard
deviation. Device issues must be analysed for overall issue severities and also to
determine for each device what its most typical issue is -- with a clear method for breaking
ties. Access data must include the percentile times taken to decide whether to allow or
disallow entry via each door, the total number of accesses accepted or rejected and a
security indicator for people who have been repeatedly disallowed. These analyses are
then outputted to 3 separate, differently structured JSON files.

Whilst performing mathematical analysis is not problematic, the challenge comes in
fulfilling the specification's requirement to ensure that the system can be extended easily in
the future (for example through new data types, input and/or output formats) without
needing to re-code and re-test already functioning and tested code. This was the central
consideration in developing the system architecture. If within the processing pipeline
(classification, analysis and outputting) a stage ever reaches a point at which it must
identify "what kind of thing is this?" then that stage should be encapsulated behind an
interface. New types can then be incorporated alongside current ones, rather than having
to amend existing types.

# 2. Pattern Selection

## 2.1 Chain of Responsibility -- classification

**Where?**

Classifier (interface) → SensorClassifier, DeviceClassifier, AccessClassifier, run in
sequence by ClassifierChain.

Each line is passed to the first classifier. Classifiers may detect which keys (and their
acceptable values) they are able to process and will create an appropriate Record.
Otherwise they pass the line on to the next classifier in the chain. If none of the classifiers
can process a line then it is disposed of; effectively achieving 'silently skip' behaviour
without needing any special handling for this. An empty response is how this is achieved.

**Why is this superior?**

Rather naively this could be a single function, using if/else if statements. For example: if
the line comprises both a sensor and reading then do X; else if it contains severity and a
device then do Y; etc. This is reasonable for 3 record types. However, when a 4th and
then 5th record type is introduced, the function becomes increasingly unwieldy.
Continually changing a working function is undesirable and there is also an increasing
chance that an early else if statement will erroneously capture lines that should be
processed by a later one. Should there ever be potential for key clashes between two
classifiers then the more general classifier must come after the more specific one. Using
Chain of Responsibility allows each conditional to be implemented as a different class,
along with its own test cases. Adding a new record type then translates to creating a
further class and adding it to a list. Compared to the naïve approach of having to
determine where to place a new else if statement within a function that no-one is keen to
amend, this is a much more desirable solution.

## 2.2 Strategy -- aggregation, input reading, and output writing

**Where?**

Aggregator\<T\> (interface) → SensorAggregator, DeviceAggregator, AccessAggregator;
InputReader (interface) → KeyValueLineReader; OutputWriter (interface) →
JsonFileWriter.

Each of these 3 examples is one generic algorithm per type. And that is precisely what
Strategy provides. Rather than asking whether an Aggregator is for sensors or devices,
Main simply has 3 Aggregator variables and invokes .aggregate(records) on each.
Likewise for processing input (currently key=value strings) and producing output (currently
formatted JSON).

**Why does this fit better than the obvious alternative?**

Alternatively there could be one Aggregator class containing three functions (for sensors,
devices and access), along with one OutputWriter which can serialise all of these. Again,
although this is valid, each of the classes will need to evolve as new record types are
introduced. Additionally, tests for sensor specific behaviour such as 'correctly processes a
list of even length' will be defined in the same file as unrelated device and access code.
Using the strategy pattern allows each algorithm to be self contained within its own class
and, importantly for the extensibility discussion below, enables new input or output formats
to be introduced by defining a new class which conforms to an already defined interface.
Rather than adding new sub-classes to existing ones.

# 3. Consequences

## Chain of Responsibility (classification)

**Advantages/Benefits:**

1. New record types can be introduced without altering any classifier.
2. Each classifier is a self-contained class, and is easily unit testable.
3. The 'silent skip' behaviour is automatically achieved by simply defining it as 'no
   match was found in the chain'.

**Disadvantages / trade-offs:**

There are more classes than there would be if this were achieved using just one function
(one class for each record type and then one for the chain). Even for just 3 record types, in
one function this would still be more easily consumed in one go. Also, if two classifiers
share key(s) then the order of these classifiers is significant. As well as understanding
individual classifiers, future maintainers must therefore also comprehend the order of
classifiers within the chain. When a line can match more than one record type, the
classifier that appears first in the list 'wins'. Again, unless stated otherwise (and as is done
here, in the building of Main's chain), this behaviour is not explicitly defined.

## Strategy (aggregation/input/output)

**Advantages/Benefits:**

Main does not rely on any specific sensor, device or data access mechanism so replacing
the SensorAggregator with an enhanced version will not affect anything else. Furthermore,
the aggregation logic can be tested in isolation from the parsing, categorisation and I/O
functionality. And new input/output types can easily be incorporated by simply adding
support for them within the relevant interface(s).

**Disadvantages / trade-offs:**

To understand what a SensorAggregator does you must examine both the Main and
SensorAggregator classes. For code of this scale this is not a great issue but would be if
Main was the only class that people ever looked at. There is also a small amount of
duplication in how the three SensorAggregators function - they all create a JsonObject,
categorise data and perform analysis. This could, in theory, be resolved using a generic
superclass. However, we felt that given the differing nature of the analysis performed by
each SensorAggregator (sensor-specific analysis, and then dual analysis of severity and
device, and finally triple analysis of percentile, count and flag), the expense of overriding a
generic type to accommodate these variations is likely to outweigh the benefits of code
re-use.

# 4. Class Diagram:

![Class diagram](class_diagram.png)

Both patterns are labeled directly on the diagram:
Main → Classifier via ClassifierChain is annotated "Chain of Responsibility";
Main's three arrows to InputReader, Aggregator\<T\>, and
OutputWriter are each annotated "Strategy."

# 5. Extensibility

Below I examine each of the three possible alterations in detail, describing what new or
altered classes are involved. In each instance, none of the original classes' functionality is
changed. Commonly, there must be an extra Main class conditional statement which takes
note of the additional record type and sends it to the new collator and output class.
Although this is necessary as somebody needs to be aware of all the record types that
exist, it does not involve re-engineering any of the classes responsible for classification,
collation or output - just a small amount of conditional sending.

## 5.1 New record type: Network Logs (`bytes_in`, `bytes_out`, `interface`)

- Define a new Record subclass, NetworkLogRecord.
- Also define NetworkLogClassifier which is a Classifier. It will classify data based on
  `bytes_in`, `bytes_out` and `interface`, following the same "valid numeric value or
  decline" rule as used by SensorClassifier.
- Then define NetworkLogAggregator which is an Aggregator. It can aggregate any
  statistics relevant to each interface. For example, overall bytes sent/received and
  average rate.
- In Main, add a new NetworkLogClassifier() to the ClassifierChain. Also create
  another typed list and add another case to the switch statement which classifies. As
  with the other 3 files, generate network.json in the same way.
- None of the current classes - SensorClassifier, DeviceClassifier, AccessClassifier
  and the existing Aggregators need to be altered.

## 5.2 New input format: JSON Lines instead of key=value

- JsonLinesReader is an InputReader that can parse lines into JSON objects. Just
  like existing classifiers, it returns the same ParsedLine type.
- Main: change (or add as a command line argument (such as `--format jsonl`)) the
  InputReader implementation used.
- As Classifier, Aggregator and OutputWriter have never received a raw line, and only
  ever receive ParsedLine and Record types, these are designed to be independent
  of data format. So no changes are required in these classes.

## 5.3 New output format: CSV in addition to JSON

- CsvFileWriter is an OutputWriter type. It accepts the same hierarchical structure of
  JsonObject(s) that the aggregators produce (known as the 'aggregated result tree'
  to recognise its origin) and converts this into flat CSV lines.
- Touch Main: Either (or as an alternative to) using JsonFileWriter, also use
  CsvFileWriter. Again invoke .write(...).
- As before, there is no change to the parsing, categorisation and aggregation
  processes. By design, OutputWriter remains the one interface between the data
  resulting from the aggregators' calculations and the physical data stored on disk.
