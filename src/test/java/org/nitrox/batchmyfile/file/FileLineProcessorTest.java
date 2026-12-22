package org.nitrox.batchmyfile.file;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.nitrox.batchmyfile.builder.LayoutFieldBuilder;
import org.nitrox.batchmyfile.dataType.AlfaNumericDTC;
import org.nitrox.batchmyfile.entity.BankPaymentTestLayout;
import org.nitrox.batchmyfile.exception.ProcessPositionalFileException;
import org.nitrox.batchmyfile.layout.Field;
import org.nitrox.batchmyfile.layout.Layout;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testing the file line processor")
class FileLineProcessorTest {

    private enum ThreeCharacterPart implements FilePartType {
        HEADER("000"), PART_DESCRIPTOR("-1");

        private final String value;

        ThreeCharacterPart(String value) {
            this.value = value;
        }

        @Override
        public String getValue() {
            return value;
        }
    }

    private final Layout layout = new BankPaymentTestLayout();

    private Map<String, Object> process(String line) {
        return new FileLineProcessor(line, 7).process(layout.getPartFileDescriptorField(), null, layout).getLine();
    }

    @Test
    void readsEveryFieldOfTheLine() {
        assertEquals(Map.of(
                "datePayment", LocalDate.of(2017, 5, 23),
                "hourPayment", LocalTime.of(14, 35),
                "valuePayment", new BigDecimal("2.12")), process("B2017052314350212"));
    }

    @Test
    void anOptionalFieldMayBeBlankOrMissing() {
        assertNull(process("B201705231435    ").get("valuePayment"));
        assertNull(process("B201705231435").get("valuePayment"));
    }

    @Test
    void anOptionalFieldWithAnInvalidValueIsAnError() {
        var exception = assertThrows(ProcessPositionalFileException.class, () -> process("B201705231435XXXX"));
        assertEquals("valuePayment", exception.getFieldName());
    }

    @Test
    void anObligatoryFieldCannotBeBlank() {
        var exception = assertThrows(ProcessPositionalFileException.class, () -> process("B20170523    0212"));
        assertEquals("hourPayment", exception.getFieldName());
    }

    @Test
    void theErrorTellsWhereTheProblemIs() {
        var exception = assertThrows(ProcessPositionalFileException.class, () -> process("B2017052399990212"));
        assertEquals("hourPayment", exception.getFieldName());
        assertEquals(7, exception.getLineNumber());
        assertEquals(10, exception.getPosition());
        assertTrue(exception.getMessage().contains("B2017052399990212"));
    }

    @Test
    void anUnknownFilePartIsAnError() {
        var exception = assertThrows(ProcessPositionalFileException.class, () -> process("X2017"));
        assertTrue(exception.getMessage().contains("Unknown file part 'X'"));
    }

    @Test
    void theFilePartDescriptorMayHaveMoreThanOneCharacter() {
        Field descriptor = new Field(3, "descriptor", new AlfaNumericDTC(), ThreeCharacterPart.PART_DESCRIPTOR, true);
        Field name = new Field(4, "name", new AlfaNumericDTC(), ThreeCharacterPart.HEADER, true);

        StructuredProcessedLine line = new FileLineProcessor("000ABCD", 1).process(descriptor, null, () -> List.of(name));

        assertEquals(ThreeCharacterPart.HEADER, line.getFilePartTypeOfLine());
        assertEquals("ABCD", line.getLine().get("name"));
    }

    @Test
    void fieldsMayHavePositionsAndLeaveGaps() {
        Field descriptor = new Field(5, 3, "descriptor", new AlfaNumericDTC(), ThreeCharacterPart.PART_DESCRIPTOR, true);
        Field before = new Field(1, 2, "before", new AlfaNumericDTC(), ThreeCharacterPart.HEADER, true);
        Field after = new Field(10, 2, "after", new AlfaNumericDTC(), ThreeCharacterPart.HEADER, true);
        Field following = new Field(1, "following", new AlfaNumericDTC(), ThreeCharacterPart.HEADER, true);

        StructuredProcessedLine line = new FileLineProcessor("AB..000..CDE", 1)
                .process(descriptor, null, () -> List.of(before, after, following));

        assertEquals(Map.of("before", "AB", "after", "CD", "following", "E"), line.getLine());
    }

    @Test
    void invalidPositionsAreRefused() {
        var builder = LayoutFieldBuilder.newBuilder().name("field");
        assertThrows(IllegalArgumentException.class, () -> builder.positions(0, 3));
        assertThrows(IllegalArgumentException.class, () -> builder.positions(5, 4));
    }

    @Test
    void theLayoutNeedsAFilePartDescriptor() {
        Layout withoutDescriptor = List::of;
        assertThrows(IllegalStateException.class, withoutDescriptor::getPartFileDescriptorField);
    }
}
