package org.nitrox.batchmyfile.converter;

import org.nitrox.batchmyfile.exception.ConversionFromLayoutException;
import org.nitrox.batchmyfile.file.FilePartType;
import org.nitrox.batchmyfile.file.StructuredProcessedLine;
import org.nitrox.batchmyfile.layout.Layout;
import org.nitrox.batchmyfile.layout.annotation.LayoutField;
import org.nitrox.batchmyfile.layout.annotation.LayoutPart;
import org.nitrox.batchmyfile.util.ReflectionUtil;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Copies the values read from the file into the annotated fields of an object.
 */
public class FileValueConverter {

    public <T extends ConvertedFileValue> T convert(T target, Layout layout,
                                                    Map<FilePartType, List<StructuredProcessedLine>> structuredFile) {
        Class<? extends FilePartType> filePartEnum =
                FilePartType.enumClassOf(layout.getPartFileDescriptorField().getFilePartType());

        for (Field field : ReflectionUtil.getFields(target.getClass())) {
            if (field.isAnnotationPresent(LayoutField.class)) {
                FilePartType filePart = filePartOf(field, filePartEnum);
                fillField(target, field, firstLine(structuredFile, filePart, field));
            } else if (field.isAnnotationPresent(LayoutPart.class)) {
                String filePartName = field.getAnnotation(LayoutPart.class).filePartName();
                FilePartType filePart = FilePartType.valueOf(filePartName, filePartEnum);
                setValue(target, field, convertItems(field, filePart, filePartEnum, structuredFile));
            }
        }
        return target;
    }

    private List<Object> convertItems(Field listField, FilePartType itemPart,
                                      Class<? extends FilePartType> filePartEnum,
                                      Map<FilePartType, List<StructuredProcessedLine>> structuredFile) {
        Class<?> itemClass = itemClassOf(listField);
        List<Object> items = new ArrayList<>();
        for (StructuredProcessedLine line : structuredFile.getOrDefault(itemPart, List.of())) {
            Object item = newInstance(itemClass);
            for (Field field : ReflectionUtil.getFields(itemClass)) {
                if (field.isAnnotationPresent(LayoutPart.class)) {
                    throw new ConversionFromLayoutException("Nested lists are not supported: " + field, null);
                }
                if (field.isAnnotationPresent(LayoutField.class)) {
                    FilePartType filePart = filePartOf(field, filePartEnum);
                    fillField(item, field,
                            filePart.equals(itemPart) ? line : firstLine(structuredFile, filePart, field));
                }
            }
            items.add(item);
        }
        return items;
    }

    private FilePartType filePartOf(Field field, Class<? extends FilePartType> filePartEnum) {
        return FilePartType.valueOf(field.getAnnotation(LayoutField.class).partFile(), filePartEnum);
    }

    private StructuredProcessedLine firstLine(Map<FilePartType, List<StructuredProcessedLine>> structuredFile,
                                              FilePartType filePart, Field field) {
        List<StructuredProcessedLine> lines = structuredFile.getOrDefault(filePart, List.of());
        if (lines.isEmpty()) {
            throw new ConversionFromLayoutException(
                    "The file has no " + filePart + " line, needed by " + field, null);
        }
        return lines.get(0);
    }

    private Class<?> itemClassOf(Field listField) {
        if (listField.getType().equals(List.class)
                && listField.getGenericType() instanceof ParameterizedType listType
                && listType.getActualTypeArguments()[0] instanceof Class<?> itemClass) {
            return itemClass;
        }
        throw new ConversionFromLayoutException("@LayoutPart needs a List of a concrete class: " + listField, null);
    }

    private Object newInstance(Class<?> itemClass) {
        try {
            var constructor = itemClass.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new ConversionFromLayoutException(
                    itemClass.getName() + " needs a constructor without arguments", exception);
        }
    }

    private void fillField(Object target, Field field, StructuredProcessedLine line) {
        String layoutFieldName = field.getAnnotation(LayoutField.class).name();
        if (!line.getLine().containsKey(layoutFieldName)) {
            throw new ConversionFromLayoutException("The layout has no field named " + layoutFieldName + " in "
                    + line.getFilePartTypeOfLine() + ", verify the LayoutField annotation of " + field, null);
        }
        setValue(target, field, line.getLine().get(layoutFieldName));
    }

    private void setValue(Object target, Field field, Object value) {
        try {
            field.setAccessible(true);
            field.set(target, value);
        } catch (IllegalAccessException | IllegalArgumentException | NullPointerException exception) {
            String layoutType = value == null ? "null" : value.getClass().getName();
            throw new ConversionFromLayoutException("The layout gives a value of type " + layoutType
                    + " but the type of the field is " + field.getType().getName() + ": " + field, exception);
        }
    }
}
