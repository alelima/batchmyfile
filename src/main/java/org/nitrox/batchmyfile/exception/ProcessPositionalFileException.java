package org.nitrox.batchmyfile.exception;

/**
 * A line of the file does not match the layout.
 */
public class ProcessPositionalFileException extends RuntimeException {

    private final String fieldName;

    private final long lineNumber;

    private final int position;

    /**
     * @param position where the field starts in the line, counting from 1 as layout documents do
     */
    public ProcessPositionalFileException(String message, Throwable cause, String fieldName,
                                          long lineNumber, int position, String line) {
        super("""
                %s
                Error in field %s in position %d from line number %d
                in line: %s
                total line size: %d""".formatted(message, fieldName, position, lineNumber, line, line.length()), cause);
        this.fieldName = fieldName;
        this.lineNumber = lineNumber;
        this.position = position;
    }

    public String getFieldName() {
        return fieldName;
    }

    public long getLineNumber() {
        return lineNumber;
    }

    public int getPosition() {
        return position;
    }
}
