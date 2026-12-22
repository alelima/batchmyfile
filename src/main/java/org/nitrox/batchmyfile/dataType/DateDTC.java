package org.nitrox.batchmyfile.dataType;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;

/**
 * Date, as a {@link LocalDate}. A field filled with zeros is a date that was not informed.
 * Two-digit years ("yy") are read as 2000 to 2099.
 *
 * @author Alessandro Lima
 */
public class DateDTC implements DataTypeConverter {

    private static final String DEFAULT_PATTERN = "yyyyMMdd";

    private final DateTimeFormatter formatter;

    public DateDTC() {
        this(DEFAULT_PATTERN);
    }

    public DateDTC(String datePattern) {
        DateTimeFormatterBuilder builder = new DateTimeFormatterBuilder().appendPattern(datePattern);
        if (datePattern.contains("y")) {
            // "y" is the year of the era: strict parsing refuses it when the era is unknown.
            builder.parseDefaulting(ChronoField.ERA, 1);
        }
        // Strict: refuses dates such as February 30th instead of adjusting them.
        this.formatter = builder.toFormatter().withResolverStyle(ResolverStyle.STRICT);
    }

    @Override
    public Object toObject(String value) {
        return value.matches("0+") ? null : LocalDate.parse(value, formatter);
    }

    @Override
    public String toString(Object value) {
        return ((LocalDate) value).format(formatter);
    }
}
