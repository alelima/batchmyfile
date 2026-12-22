package org.nitrox.batchmyfile.builder;

import org.nitrox.batchmyfile.dataType.DataTypeConverter;
import org.nitrox.batchmyfile.file.FilePartType;
import org.nitrox.batchmyfile.layout.Field;

public class LayoutFieldBuilder {

    private LayoutFieldBuilder() {

    }

    public static NameStep newBuilder() {
        return new BuildSteps();
    }

    public static interface NameStep {
        SizeStep name(String name);
    }

    public static interface SizeStep {
        /** The field starts right after the previous one. */
        DataTypeStep size(int size);

        /** The first and the last position of the field in the line, as in layout documents: both count, from 1. */
        DataTypeStep positions(int from, int to);
    }

    public static interface DataTypeStep {
        public FilePartTypeStep dataType(DataTypeConverter dataTypeConverter);
    }

    public static interface FilePartTypeStep {
        public ObligatoryStep filePartType(FilePartType filePartType);
    }

    public static interface ObligatoryStep {
        public BuildStep obligatory(boolean obligatory);
    }

    public static interface BuildStep {
        public Field build();
    }
}
