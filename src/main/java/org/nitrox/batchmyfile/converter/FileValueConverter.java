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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Copies the values read from the file into the annotated fields of an object.
 */
public class FileValueConverter {

    /**
     * The lines that give values to one object: its own, which are not part of the items of its lists,
     * and then those of the object that contains it.
     */
    private record Scope(List<StructuredProcessedLine> ownLines, Scope parent) {
    }

    public <T extends ConvertedFileValue> T convert(T target, Layout layout, List<StructuredProcessedLine> lines) {
        Class<? extends FilePartType> filePartEnum =
                FilePartType.enumClassOf(layout.getPartFileDescriptorField().getFilePartType());
        fillObject(target, lines, 0, null, filePartEnum);
        return target;
    }

    /**
     * @param firstItemLine the index of the first line that may be part of an item: the line that starts
     *                      an object is always its own
     */
    private void fillObject(Object target, List<StructuredProcessedLine> lines, int firstItemLine, Scope parent,
                            Class<? extends FilePartType> filePartEnum) {
        List<Field> fields = ReflectionUtil.getFields(target.getClass());

        Map<Field, List<List<StructuredProcessedLine>>> itemsByField = new LinkedHashMap<>();
        Set<StructuredProcessedLine> itemLines = new HashSet<>();
        Set<FilePartType> includedParts = new HashSet<>();
        for (Field field : fields) {
            if (field.isAnnotationPresent(LayoutPart.class)) {
                LayoutPart layoutPart = field.getAnnotation(LayoutPart.class);
                FilePartType itemPart = FilePartType.valueOf(layoutPart.filePartName(), filePartEnum);
                Set<FilePartType> itemIncludes = new HashSet<>();
                for (String includedPart : layoutPart.includes()) {
                    itemIncludes.add(FilePartType.valueOf(includedPart, filePartEnum));
                }
                List<List<StructuredProcessedLine>> items =
                        splitItems(lines.subList(firstItemLine, lines.size()), itemPart, itemIncludes);
                itemsByField.put(field, items);
                items.forEach(itemLines::addAll);
                includedParts.addAll(itemIncludes);
            }
        }

        List<StructuredProcessedLine> ownLines = lines.stream().filter(line -> !itemLines.contains(line)).toList();
        for (StructuredProcessedLine line : ownLines) {
            if (includedParts.contains(line.getFilePartTypeOfLine())) {
                throw new ConversionFromLayoutException("The " + line.getFilePartTypeOfLine() + " in line number "
                        + line.getLineNumber() + " does not follow the line it belongs to", null);
            }
        }

        Scope scope = new Scope(ownLines, parent);
        for (Field field : fields) {
            if (field.isAnnotationPresent(LayoutField.class)) {
                fillField(target, field, findLine(scope, field, filePartEnum));
            }
        }
        itemsByField.forEach((field, items) -> {
            Class<?> itemClass = itemClassOf(field);
            List<Object> values = new ArrayList<>();
            for (List<StructuredProcessedLine> item : items) {
                Object value = newInstance(itemClass);
                fillObject(value, item, 1, scope, filePartEnum);
                values.add(value);
            }
            setValue(target, field, values);
        });
    }

    private List<List<StructuredProcessedLine>> splitItems(List<StructuredProcessedLine> lines, FilePartType itemPart,
                                                           Set<FilePartType> includedParts) {
        List<List<StructuredProcessedLine>> items = new ArrayList<>();
        List<StructuredProcessedLine> currentItem = null;
        for (StructuredProcessedLine line : lines) {
            if (line.getFilePartTypeOfLine().equals(itemPart)) {
                currentItem = new ArrayList<>(List.of(line));
                items.add(currentItem);
            } else if (currentItem != null && includedParts.contains(line.getFilePartTypeOfLine())) {
                currentItem.add(line);
            } else {
                currentItem = null;
            }
        }
        return items;
    }

    private StructuredProcessedLine findLine(Scope scope, Field field, Class<? extends FilePartType> filePartEnum) {
        FilePartType filePart = FilePartType.valueOf(field.getAnnotation(LayoutField.class).partFile(), filePartEnum);
        for (Scope current = scope; current != null; current = current.parent()) {
            List<StructuredProcessedLine> found = current.ownLines().stream()
                    .filter(line -> line.getFilePartTypeOfLine().equals(filePart))
                    .toList();
            if (found.size() > 1) {
                throw new ConversionFromLayoutException("The line number " + found.get(1).getLineNumber()
                        + " is another " + filePart + ", but only one is expected by " + field, null);
            }
            if (!found.isEmpty()) {
                return found.get(0);
            }
        }
        String message = "The file has no " + filePart + " line, needed by " + field;
        if (scope.parent() != null) {
            message += ", for the item that starts in line number " + scope.ownLines().get(0).getLineNumber();
        }
        throw new ConversionFromLayoutException(message, null);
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
