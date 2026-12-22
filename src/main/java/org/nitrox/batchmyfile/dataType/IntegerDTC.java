package org.nitrox.batchmyfile.dataType;

import org.nitrox.batchmyfile.util.StringUtil;

/**
 * Unsigned integer, completed with zeros on the left.
 *
 * @author Alessandro Lima
 */
public class IntegerDTC implements DataTypeConverter {

    @Override
    public Object toObject(String value) {
        StringUtil.requireDigits(value);
        return Integer.valueOf(value);
    }

    @Override
    public String toString(Object value) {
        String text = ((Integer) value).toString();
        StringUtil.requireDigits(text);
        return text;
    }
}
