package org.nitrox.batchmyfile.file;

import java.util.Map;

public class StructuredProcessedLine {

    private long lineNumber;

    private FilePartType filePartTypeOfLine;

    private Map<String, Object> line;

    public StructuredProcessedLine(long lineNumber, FilePartType filePartTypeOfLine, Map<String, Object> line) {
        this.lineNumber = lineNumber;
        this.filePartTypeOfLine = filePartTypeOfLine;
        this.line = line;
    }

    public long getLineNumber() {
        return lineNumber;
    }

    public FilePartType getFilePartTypeOfLine() {
        return filePartTypeOfLine;
    }

    public Map<String, Object> getLine() {
        return line;
    }
}
