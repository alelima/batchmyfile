package org.nitrox.batchmyfile.file;

import org.nitrox.batchmyfile.exception.ProcessPositionalFileException;
import org.nitrox.batchmyfile.layout.Field;
import org.nitrox.batchmyfile.layout.FieldDataTypeConverter;
import org.nitrox.batchmyfile.layout.Layout;
import org.nitrox.batchmyfile.util.StringUtil;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Splits one line into its fields. The part file descriptor is always the first field of the line.
 */
public class FileLineProcessor {

    private final String line;

    private final long lineNumber;

    public FileLineProcessor(String line, long lineNumber) {
        this.line = line;
        this.lineNumber = lineNumber;
    }

    public StructuredProcessedLine process(Field partFileDescriptorField, Layout layout) {
        FilePartType filePartType = readFilePartType(partFileDescriptorField);

        Map<String, Object> fieldValues = new LinkedHashMap<>();
        int start = partFileDescriptorField.getSize();
        for (Field field : layout.getFieldsByFilePartType(filePartType)) {
            fieldValues.put(field.getName(), readField(field, start));
            start += field.getSize();
        }
        return new StructuredProcessedLine(filePartType, fieldValues);
    }

    private FilePartType readFilePartType(Field partFileDescriptorField) {
        String descriptorValue = String.valueOf(readField(partFileDescriptorField, 0));
        FilePartType filePartType = FilePartType.getFilePartTypeByValue(
                descriptorValue, FilePartType.enumClassOf(partFileDescriptorField.getFilePartType()));
        if (filePartType == null) {
            throw error("Unknown file part '" + descriptorValue + "'", null, partFileDescriptorField, 0);
        }
        return filePartType;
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
