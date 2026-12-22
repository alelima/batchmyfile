package org.nitrox.batchmyfile.file;

/**
 * A part of the file (header, detail, trailer...). Must be implemented by an enum.
 */
public interface FilePartType {

    /** The value that identifies this part in the lines of the file. */
    String getValue();

    /**
     * The segment of the line, for layouts where the record type alone does not identify the part.
     *
     * @return null if this part has no segment
     */
    default String getSegment() {
        return null;
    }

    static <T extends FilePartType> T valueOf(String constantName, Class<T> enumType) {
        for (T filePart : enumType.getEnumConstants()) {
            if (((Enum<?>) filePart).name().equals(constantName)) {
                return filePart;
            }
        }
        throw new IllegalArgumentException("No file part named " + constantName + " in " + enumType.getName());
    }

    /** Works for constants with a body too, whose getClass() is not the enum itself. */
    static Class<? extends FilePartType> enumClassOf(FilePartType filePart) {
        if (filePart instanceof Enum<?> constant) {
            return constant.getDeclaringClass().asSubclass(FilePartType.class);
        }
        throw new IllegalArgumentException("A FilePartType must be an enum: " + filePart.getClass().getName());
    }
}
