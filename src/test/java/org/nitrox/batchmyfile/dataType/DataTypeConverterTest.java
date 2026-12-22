package org.nitrox.batchmyfile.dataType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.nitrox.batchmyfile.layout.DefaultFilePartType;
import org.nitrox.batchmyfile.layout.Field;
import org.nitrox.batchmyfile.layout.FieldDataTypeConverter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Testing the data type converters")
class DataTypeConverterTest {

    private static Field field(int size, DataTypeConverter converter, boolean obligatory) {
        return new Field(size, "field", converter, DefaultFilePartType.DETAIL, obligatory);
    }

    private static void assertWritesAndReadsBack(String text, Object value, DataTypeConverter converter) {
        Field field = field(text.length(), converter, true);
        assertEquals(text, FieldDataTypeConverter.objectToString(value, field));
        assertEquals(value, FieldDataTypeConverter.stringToObject(text, field));
    }

    @Test
    void everyTypeIsReadAsItWasWritten() {
        assertWritesAndReadsBack("JOAO      ", "JOAO", new AlfaNumericDTC());
        assertWritesAndReadsBack("00042", 42, new IntegerDTC());
        assertWritesAndReadsBack("00001050", new BigDecimal("10.50"), new DecimalDTC());
        assertWritesAndReadsBack("00000005", new BigDecimal("0.05"), new DecimalDTC());
        assertWritesAndReadsBack("00010.50", new BigDecimal("10.50"), new DecimalDTC(true));
        assertWritesAndReadsBack("00001050", new BigDecimal("1050"), new DecimalDTC(0));
        assertWritesAndReadsBack("20170523", LocalDate.of(2017, 5, 23), new DateDTC());
        assertWritesAndReadsBack("23052017", LocalDate.of(2017, 5, 23), new DateDTC("ddMMyyyy"));
        assertWritesAndReadsBack("230517", LocalDate.of(2017, 5, 23), new DateDTC("ddMMyy"));
        assertWritesAndReadsBack("1435", LocalTime.of(14, 35), new HourDTC());
    }

    @Test
    void largeAmountsKeepTheirPrecision() {
        assertWritesAndReadsBack("12345678901234567", new BigDecimal("123456789012345.67"), new DecimalDTC());
    }

    @Test
    void theDecimalPlacesAreCompletedButNeverRounded() {
        Field amount = field(8, new DecimalDTC(), true);
        assertEquals("00001050", FieldDataTypeConverter.objectToString(new BigDecimal("10.5"), amount));
        assertThrows(ArithmeticException.class,
                () -> FieldDataTypeConverter.objectToString(new BigDecimal("10.505"), amount));
    }

    @Test
    void invalidNumbersAreRefused() {
        assertThrows(NumberFormatException.class, () -> new IntegerDTC().toObject("+123"));
        assertThrows(NumberFormatException.class, () -> new IntegerDTC().toString(-5));
        assertThrows(NumberFormatException.class, () -> new DecimalDTC().toObject("-123"));
        assertThrows(NumberFormatException.class, () -> new DecimalDTC().toString(new BigDecimal("-1.00")));
        assertThrows(NumberFormatException.class, () -> new DecimalDTC(true).toObject("00001050"));
    }

    @Test
    void datesAreStrictAndZerosMeanNoDate() {
        assertNull(new DateDTC().toObject("00000000"));
        assertThrows(RuntimeException.class, () -> new DateDTC().toObject("20170230"));
    }

    @Test
    void anAbsentValueIsWrittenAsSpacesOnlyInOptionalFields() {
        assertEquals("    ", FieldDataTypeConverter.objectToString(null, field(4, new IntegerDTC(), false)));
        assertThrows(IllegalArgumentException.class,
                () -> FieldDataTypeConverter.objectToString(null, field(4, new IntegerDTC(), true)));
    }

    @Test
    void anEmptyTextIsWrittenAsSpaces() {
        assertEquals("    ", FieldDataTypeConverter.objectToString("", field(4, new AlfaNumericDTC(), true)));
    }

    @Test
    void aValueLargerThanTheFieldIsRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> FieldDataTypeConverter.objectToString("TOO LONG", field(4, new AlfaNumericDTC(), true)));
    }
}
