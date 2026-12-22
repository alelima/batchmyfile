package org.nitrox.batchmyfile.layout;

import org.nitrox.batchmyfile.dataType.DataTypeConverter;

/**
 * Converts the value of a field, using the converter defined for it in the layout.
 *
 * @author Alessandro Lima
 */
public final class FieldDataTypeConverter {

    private FieldDataTypeConverter() {
    }

    /**
     * @param fieldValue the value taken from the file
     * @param field      the field representation in the layout
     * @return an object converted by the data type converter
     */
    public static Object stringToObject(String fieldValue, Field field) {
        return field.getDataTypeConverter().toObject(fieldValue);
    }

    /**
     * @return the text of the value with exactly the size of the field; spaces for a null value
     * @throws IllegalArgumentException if the value does not fit, or is null in an obligatory field
     */
    public static String objectToString(Object fieldValue, Field field) {
        if (fieldValue == null) {
            if (field.isObligatory()) {
                throw new IllegalArgumentException("The field " + field.getName() + " is obligatory");
            }
            return " ".repeat(field.getSize());
        }
        DataTypeConverter dataTypeConverter = field.getDataTypeConverter();
        String text = dataTypeConverter.toString(fieldValue);
        if (text.length() > field.getSize()) {
            throw new IllegalArgumentException("The value of the field " + field.getName() + " has "
                    + text.length() + " positions, but the field has " + field.getSize());
        }
        return dataTypeConverter.pad(text, field.getSize());
    }
}
