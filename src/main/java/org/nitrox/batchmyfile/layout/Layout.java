package org.nitrox.batchmyfile.layout;

import java.lang.annotation.Annotation;
import java.util.List;
import java.util.stream.Collectors;
import org.nitrox.batchmyfile.file.FilePartType;
import org.nitrox.batchmyfile.layout.annotation.PartFileDescriptorField;
import org.nitrox.batchmyfile.layout.annotation.SegmentField;
import org.nitrox.batchmyfile.util.ReflectionUtil;

/**
 * Layout is the class representation of a real positional file layout.
 * All fields in a positional file layout should be represented by a field in this
 * class.
 */
@FunctionalInterface
public interface Layout {

    /**
     * This method should return all fields of the Layout.
     * @return List of all fields in Layout
     */
    public List<Field> getFields();

    /**
     * Return the Part File Descriptor field of Layout, this Part File returned is
     * the field with PartFileDescriptorField annotation.
     * @return field representing the value of part of file.
     */
    public default Field getPartFileDescriptorField() {
        Field descriptorField = getAnnotatedField(PartFileDescriptorField.class);
        if (descriptorField == null) {
            throw new IllegalStateException(
                    getClass().getName() + " needs a field annotated with @PartFileDescriptorField");
        }
        return descriptorField;
    }

    /**
     * @return the field annotated with SegmentField, or null if the layout has no segments
     */
    public default Field getSegmentField() {
        return getAnnotatedField(SegmentField.class);
    }

    private Field getAnnotatedField(Class<? extends Annotation> annotation) {
        for (java.lang.reflect.Field field : ReflectionUtil.getFields(this.getClass())) {
            if (field.isAnnotationPresent(annotation)) {
                try {
                    field.setAccessible(true);
                    Field annotatedField = (Field) field.get(this);
                    annotatedField.setPartFileDescriptor(true);
                    return annotatedField;
                } catch (IllegalAccessException exception) {
                    throw new IllegalStateException("Could not read " + field, exception);
                }
            }
        }
        return null;
    }

    /**
     * Return all fields in the same part file (ex: all fields of header)
     * @param filePartType the part file for desired fields
     * @return list of fields which are part of the same part file.
     */
    public default List<Field> getFieldsByFilePartType(FilePartType filePartType) {
        List<Field> fieldsByFilePart = getFields().stream().filter(field
                -> field.getFilePartType().equals(filePartType) && !field.isPartFileDescriptor())
                .collect(Collectors.toList());
        return fieldsByFilePart;
    }
}
