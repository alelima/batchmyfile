package org.nitrox.batchmyfile.file;

import org.nitrox.batchmyfile.exception.ProcessPositionalFileException;
import org.nitrox.batchmyfile.layout.Field;
import org.nitrox.batchmyfile.layout.FieldDataTypeConverter;
import org.nitrox.batchmyfile.layout.Layout;
import org.nitrox.batchmyfile.util.StringUtil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Splits one line into its fields. A field without a start position follows the previous one,
 * and the first of them follows the part file descriptor.
 */
public class FileLineProcessor {

    private final String line;

    private final long lineNumber;

    public FileLineProcessor(String line, long lineNumber) {
        this.line = line;
        this.lineNumber = lineNumber;
    }

    public StructuredProcessedLine process(Field partFileDescriptorField, Field segmentField, Layout layout) {
        FilePartType filePartType = readFilePartType(partFileDescriptorField, segmentField);

        Map<String, Object> fieldValues = new LinkedHashMap<>();
        int next = startOf(partFileDescriptorField, 0) + partFileDescriptorField.getSize();
        for (Field field : layout.getFieldsByFilePartType(filePartType)) {
            int start = startOf(field, next);
            fieldValues.put(field.getName(), readField(field, start));
            next = start + field.getSize();
        }
        return new StructuredProcessedLine(lineNumber, filePartType, fieldValues);
    }

    private FilePartType readFilePartType(Field partFileDescriptorField, Field segmentField) {
        int descriptorStart = startOf(partFileDescriptorField, 0);
        String descriptorValue = String.valueOf(readField(partFileDescriptorField, descriptorStart));
        List<FilePartType> candidates = Stream
                .of(FilePartType.enumClassOf(partFileDescriptorField.getFilePartType()).getEnumConstants())
                .filter(filePart -> filePart.getValue().equals(descriptorValue))
                .map(FilePartType.class::cast)
                .toList();

        if (candidates.isEmpty()) {
            throw error("Unknown file part '" + descriptorValue + "'", null, partFileDescriptorField, descriptorStart);
        }
        if (candidates.stream().allMatch(filePart -> filePart.getSegment() == null)) {
            return candidates.get(0);
        }
        if (segmentField == null) {
            throw new IllegalStateException("The file part '" + descriptorValue
                    + "' has segments, but the layout has no field annotated with @SegmentField");
        }

        int segmentStart = startOf(segmentField, 0);
        String segment = String.valueOf(readField(segmentField, segmentStart));
        return candidates.stream()
                .filter(filePart -> segment.equals(filePart.getSegment()))
                .findFirst()
                .orElseThrow(() -> error("Unknown segment '" + segment + "' of the file part '" + descriptorValue + "'",
                        null, segmentField, segmentStart));
    }

    /** @return the index in the line, counting from 0 */
    private static int startOf(Field field, int next) {
        return field.getStartPosition() > 0 ? field.getStartPosition() - 1 : next;
    }

    private Object readField(Field field, int start) {
        String text = textAt(start, field.getSize());
        Object value;
        try {
            value = text.isBlank() ? null : FieldDataTypeConverter.stringToObject(text, field);
        } catch (RuntimeException exception) {
            throw error("Invalid value '" + text + "'", exception, field, start);
        }
        if (value == null && field.isObligatory()) {
            throw error("Obligatory field without a value", null, field, start);
        }
        return value;
    }

    /** Lines may come without their trailing spaces, so the missing positions are read as spaces. */
    private String textAt(int start, int size) {
        String available = line.substring(Math.min(start, line.length()), Math.min(start + size, line.length()));
        return StringUtil.padRight(available, size);
    }

    private ProcessPositionalFileException error(String message, Throwable cause, Field field, int start) {
        return new ProcessPositionalFileException(message, cause, field.getName(), lineNumber, start + 1, line);
    }
}
