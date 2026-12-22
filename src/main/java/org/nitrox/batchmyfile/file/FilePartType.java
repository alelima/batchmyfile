package org.nitrox.batchmyfile.file;

/**
 * A part of the file (header, detail, trailer...). Must be implemented by an enum.
 */
public interface FilePartType {

    /** The value that identifies this part in the lines of the file. */
    String getValue();

    /** @return the part identified by this value, or null if there is none */
    static <T extends FilePartType> T getFilePartTypeByValue(String typeValue, Class<T> enumType) {
        for (T filePart : enumType.getEnumConstants()) {
            if (filePart.getValue().equals(typeValue)) {
                return filePart;
            }
        }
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
