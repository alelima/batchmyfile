package org.nitrox.batchmyfile;

import org.nitrox.batchmyfile.converter.ConvertedFileValue;
import org.nitrox.batchmyfile.converter.FileValueConverter;
import org.nitrox.batchmyfile.file.FileProcessor;
import org.nitrox.batchmyfile.file.StructuredProcessedLine;
import org.nitrox.batchmyfile.layout.Layout;

import java.io.File;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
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

    private Charset charset = StandardCharsets.UTF_8;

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

    /** The text encoding of the file: UTF-8 if not informed. Old systems often use ISO-8859-1. */
    public BatchMyFile<T> withCharset(Charset charset) {
        this.charset = Objects.requireNonNull(charset);
        return this;
    }

    public T process() {
        Objects.requireNonNull(target, "Call forThis(...) before process()");
        Objects.requireNonNull(layout, "Call withLayout(...) before process()");
        Objects.requireNonNull(file, "Call ofFile(...) before process()");

        List<StructuredProcessedLine> lines = new FileProcessor().process(file, layout, charset);
        return new FileValueConverter().convert(target, layout, lines);
    }
}
