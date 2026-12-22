package org.nitrox.batchmyfile.file;

import org.nitrox.batchmyfile.layout.Field;
import org.nitrox.batchmyfile.layout.Layout;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FileProcessor {

    /**
     * Reads every line of the file and groups them by file part, in file order.
     * Blank lines are skipped, but still counted in the line numbers reported by errors.
     *
     * @throws UncheckedIOException if the file cannot be read
     */
    public Map<FilePartType, List<StructuredProcessedLine>> process(File file, Layout layout) {
        Field partFileDescriptorField = layout.getPartFileDescriptorField();
        Map<FilePartType, List<StructuredProcessedLine>> linesByFilePart = new HashMap<>();

        try (BufferedReader reader = Files.newBufferedReader(file.toPath())) {
            long lineNumber = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                StructuredProcessedLine processedLine =
                        new FileLineProcessor(line, lineNumber).process(partFileDescriptorField, layout);
                linesByFilePart
                        .computeIfAbsent(processedLine.getFilePartTypeOfLine(), filePart -> new ArrayList<>())
                        .add(processedLine);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read the file " + file, exception);
        }
        return linesByFilePart;
    }
}
