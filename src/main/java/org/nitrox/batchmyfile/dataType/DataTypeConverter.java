package org.nitrox.batchmyfile.dataType;

import org.nitrox.batchmyfile.util.StringUtil;

/**
 * Converts one data type to and from its text in the file.
 *
 * @author Alessandro Lima
 */
public interface DataTypeConverter {

    /** @param value the text of the field, with all its positions and never blank */
    Object toObject(String value);

    /** @param value the value to write, never null */
    String toString(Object value);

    /** Completes the text up to the size of the field: zeros on the left, unless overridden. */
    default String pad(String text, int size) {
        return StringUtil.insertZeros(text, size);
    }
}
