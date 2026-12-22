package org.nitrox.batchmyfile.dataType;

import org.nitrox.batchmyfile.util.StringUtil;

/**
 * Text, aligned to the left and completed with spaces.
 *
 * @author Alessandro Lima
 */
public class AlfaNumericDTC implements DataTypeConverter {

    @Override
    public Object toObject(String value) {
        return value.stripTrailing();
    }

    @Override
    public String toString(Object value) {
        return (String) value;
    }

    @Override
    public String pad(String text, int size) {
        return StringUtil.padRight(text, size);
    }
}
