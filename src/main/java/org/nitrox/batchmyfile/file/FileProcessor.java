package org.nitrox.batchmyfile.file;

import org.nitrox.batchmyfile.layout.Field;
import org.nitrox.batchmyfile.layout.Layout;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class FileProcessor {

    /**
     * Reads every line of the file, in order.
     * Blank lines are skipped, but still counted in the line numbers reported by errors.
     *
     * @throws UncheckedIOException if the file cannot be read
     */
    public List<StructuredProcessedLine> process(File file, Layout layout, Charset charset) {
        Field partFileDescriptorField = layout.getPartFileDescriptorField();
        Field segmentField = layout.getSegmentField();
        List<StructuredProcessedLine> lines = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(file.toPath(), charset)) {
            long lineNumber = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                lines.add(new FileLineProcessor(line, lineNumber)
                        .process(partFileDescriptorField, segmentField, layout));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read the file " + file + " as " + charset, exception);
        }
        return lines;
    }
}
