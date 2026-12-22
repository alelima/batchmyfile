package org.nitrox.batchmyfile.util;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public final class ReflectionUtil {

    private ReflectionUtil() {
    }

    /** @return the fields declared by the class and by all its superclasses */
    public static List<Field> getFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            fields.addAll(List.of(current.getDeclaredFields()));
        }
        return fields;
    }
}
