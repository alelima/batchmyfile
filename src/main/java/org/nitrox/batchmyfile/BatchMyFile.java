package org.nitrox.batchmyfile;

import org.nitrox.batchmyfile.converter.ConvertedFileValue;
import org.nitrox.batchmyfile.converter.FileValueConverter;
import org.nitrox.batchmyfile.file.FilePartType;
import org.nitrox.batchmyfile.file.FileProcessor;
import org.nitrox.batchmyfile.file.StructuredProcessedLine;
import org.nitrox.batchmyfile.layout.Layout;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Entry point: reads a positional file, described by a {@link Layout}, into an annotated object.
 *
 * @param <T> the type of the object that receives the file values
 */
public class BatchMyFile<T extends ConvertedFileValue> {

    private Layout layout;

    private File file;

    private T target;

    public BatchMyFile<T> ofFile(File file) {
        this.file = file;
        return this;
    }

    public BatchMyFile<T> withLayout(Layout layout) {
        this.layout = layout;
        return this;
    }

    public BatchMyFile<T> forThis(T target) {
        this.target = target;
        return this;
    }

    public T process() {
        Objects.requireNonNull(target, "Call forThis(...) before process()");
        Objects.requireNonNull(layout, "Call withLayout(...) before process()");
        Objects.requireNonNull(file, "Call ofFile(...) before process()");

        Map<FilePartType, List<StructuredProcessedLine>> structuredFile = new FileProcessor().process(file, layout);
        return new FileValueConverter().convert(target, layout, structuredFile);
    }
}
