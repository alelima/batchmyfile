package org.nitrox.batchmyfile.cnab240;

import org.nitrox.batchmyfile.file.FilePartType;

/** The record type, in position 8, and the segment of the details, in position 14. */
enum Cnab240Part implements FilePartType {
    FILE_HEADER("0", null),
    BATCH_HEADER("1", null),
    SEGMENT_T("3", "T"),
    SEGMENT_U("3", "U"),
    SEGMENT_Y("3", "Y"),
    BATCH_TRAILER("5", null),
    FILE_TRAILER("9", null),
    PART_DESCRIPTOR("-1", null);

    private final String value;

    private final String segment;

    Cnab240Part(String value, String segment) {
        this.value = value;
        this.segment = segment;
    }

    @Override
    public String getValue() {
        return value;
    }

    @Override
    public String getSegment() {
        return segment;
    }
}
