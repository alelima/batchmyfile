package org.nitrox.batchmyfile.layout.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a List that has one item for each line of a file part.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface LayoutPart {

    /** The part of the line that starts an item. */
    String filePartName();

    /**
     * The parts of the lines that belong to the same item when they come right after its first line.
     * The item may have lists too, made of these lines.
     */
    String[] includes() default {};
}
