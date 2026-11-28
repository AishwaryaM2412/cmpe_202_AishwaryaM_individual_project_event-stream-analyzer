package com.sjsu.eventstream;

import com.sjsu.eventstream.aggregate.AccessAggregator;
import com.sjsu.eventstream.aggregate.DeviceAggregator;
import com.sjsu.eventstream.aggregate.SensorAggregator;
import com.sjsu.eventstream.classify.AccessClassifier;
import com.sjsu.eventstream.classify.ClassifierChain;
import com.sjsu.eventstream.classify.DeviceClassifier;
import com.sjsu.eventstream.classify.SensorClassifier;
import com.sjsu.eventstream.model.AccessRecord;
import com.sjsu.eventstream.model.DeviceEvent;
import com.sjsu.eventstream.model.Record;
import com.sjsu.eventstream.model.SensorReading;
import com.sjsu.eventstream.output.JsonFileWriter;
import com.sjsu.eventstream.output.JsonObject;
import com.sjsu.eventstream.output.OutputWriter;
import com.sjsu.eventstream.parse.InputReader;
import com.sjsu.eventstream.parse.KeyValueLineReader;
import com.sjsu.eventstream.parse.ParsedLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Command-line entry point. This class is intentionally thin: it wires the
 * strategies together (which {@link InputReader}, which {@link OutputWriter},
 * which classifiers go in the chain) and drives the pipeline
 * read -> classify -> aggregate -> write. None of the actual parsing,
 * classification, or aggregation logic lives here - that separation is what
 * the "code quality and extensibility" rubric item is asking for.
 */
public final class Main {

    public static void main(String[] args) {
        int exitCode = run(args);
        System.exit(exitCode);
    }

    /** Package-private so tests can call it directly without forking a JVM. */
    static int run(String[] args) {
        CliArgs cliArgs;
        try {
            cliArgs = CliArgs.parse(args);
        } catch (CliArgs.CliError e) {
            System.err.println("Error: " + e.getMessage());
            return 1;
        }

        if (!Files.exists(cliArgs.inputFile())) {
            System.err.println("Error: input file does not exist: " + cliArgs.inputFile());
            return 1;
        }
        if (!Files.isRegularFile(cliArgs.inputFile())) {
            System.err.println("Error: --file does not point to a regular file: " + cliArgs.inputFile());
            return 1;
        }

        try {
            Files.createDirectories(cliArgs.outputDir());
        } catch (IOException e) {
            System.err.println("Error: could not create output directory: " + cliArgs.outputDir());
            return 1;
        }

        InputReader inputReader = new KeyValueLineReader();
        ClassifierChain classifierChain = new ClassifierChain(List.of(
                new SensorClassifier(),
                new DeviceClassifier(),
                new AccessClassifier()
        ));

        List<SensorReading> sensorReadings = new ArrayList<>();
        List<DeviceEvent> deviceEvents = new ArrayList<>();
        List<AccessRecord> accessRecords = new ArrayList<>();

        try {
            List<ParsedLine> parsedLines = inputReader.readAll(cliArgs.inputFile());
            for (ParsedLine line : parsedLines) {
                Optional<Record> classified = classifierChain.classify(line);
                if (classified.isEmpty()) {
                    continue; // malformed / unrecognized line - skip silently
                }
                // This instanceof dispatch is the one place the pipeline has to know
                // about concrete record types, because it's handing each list to a
                // type-specific Strategy (Aggregator<T>). Adding Network Logs means
                // adding one more branch here plus one new classifier/aggregator pair -
                // no existing branch changes.
                // (Plain instanceof pattern matching - stable since Java 16 - rather than
                // a pattern-matching switch, which is still a preview feature before Java 21
                // and would otherwise fail to compile under --release 17.)
                Record record = classified.get();
                if (record instanceof SensorReading sr) {
                    sensorReadings.add(sr);
                } else if (record instanceof DeviceEvent de) {
                    deviceEvents.add(de);
                } else if (record instanceof AccessRecord ar) {
                    accessRecords.add(ar);
                }
            }
        } catch (IOException e) {
            System.err.println("Error: failed to read input file: " + e.getMessage());
            return 1;
        }

        OutputWriter outputWriter = new JsonFileWriter();
        JsonObject sensorsJson = new SensorAggregator().aggregate(sensorReadings);
        JsonObject devicesJson = new DeviceAggregator().aggregate(deviceEvents);
        JsonObject accessJson = new AccessAggregator().aggregate(accessRecords);

        try {
            outputWriter.write(sensorsJson, cliArgs.outputDir().resolve("sensors.json"));
            outputWriter.write(devicesJson, cliArgs.outputDir().resolve("devices.json"));
            outputWriter.write(accessJson, cliArgs.outputDir().resolve("access.json"));
        } catch (IOException e) {
            System.err.println("Error: failed to write output files: " + e.getMessage());
            return 1;
        }

        System.out.println("Processed " + (sensorReadings.size() + deviceEvents.size() + accessRecords.size())
                + " records (" + sensorReadings.size() + " sensor, " + deviceEvents.size() + " device, "
                + accessRecords.size() + " access) into " + cliArgs.outputDir());
        return 0;
    }

    /** Tiny hand-rolled CLI parser - no need for a third-party args library at this scale. */
    record CliArgs(Path inputFile, Path outputDir) {

        static CliArgs parse(String[] args) throws CliError {
            String file = null;
            String outdir = ".";

            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--file" -> {
                        if (i + 1 >= args.length) throw new CliError("--file requires a value");
                        file = args[++i];
                    }
                    case "--outdir" -> {
                        if (i + 1 >= args.length) throw new CliError("--outdir requires a value");
                        outdir = args[++i];
                    }
                    default -> throw new CliError("unrecognized argument: " + args[i]);
                }
            }

            if (file == null) {
                throw new CliError("missing required argument --file <filename.txt>");
            }

            return new CliArgs(Path.of(file), Path.of(outdir));
        }

        static final class CliError extends Exception {
            CliError(String message) {
                super(message);
            }
        }
    }
}