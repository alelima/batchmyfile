package org.nitrox.batchmyfile.converter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.nitrox.batchmyfile.entity.BankDayPaymentsVO;
import org.nitrox.batchmyfile.entity.BankPaymentTestLayout;
import org.nitrox.batchmyfile.entity.MyFilePartDescriptor;
import org.nitrox.batchmyfile.entity.PaymentVO;
import org.nitrox.batchmyfile.exception.ConversionFromLayoutException;
import org.nitrox.batchmyfile.file.FilePartType;
import org.nitrox.batchmyfile.file.StructuredProcessedLine;
import org.nitrox.batchmyfile.layout.annotation.LayoutField;
import org.nitrox.batchmyfile.layout.annotation.LayoutPart;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testing the converter")
class FileValueConverterTest {

    static class WrongType implements ConvertedFileValue {
        @LayoutField(name = "numberLines", partFile = "TRAILER")
        private LocalDate numberLines;
    }

    static class WrongName implements ConvertedFileValue {
        @LayoutField(name = "typo", partFile = "TRAILER")
        private Integer numberLines;
    }

    static class PaymentWithFileDate implements ConvertedFileValue {
        @LayoutField(name = "dateCreation", partFile = "HEADER")
        private LocalDate fileDate;

        @LayoutField(name = "valuePayment", partFile = "DETAIL")
        private BigDecimal value;
    }

    static class PaymentsWithFileDate implements ConvertedFileValue {
        @LayoutPart(filePartName = "DETAIL")
        private List<PaymentWithFileDate> payments;
    }

    static class NestedLists implements ConvertedFileValue {
        @LayoutPart(filePartName = "DETAIL")
        private List<PaymentsWithFileDate> groups;
    }

    private final Map<FilePartType, List<StructuredProcessedLine>> structuredFile = new HashMap<>();

    FileValueConverterTest() {
        addLine(MyFilePartDescriptor.HEADER, Map.of("dateCreation", LocalDate.of(2017, 5, 23), "fileSequential", 5));
        addPayment("124.54");
        addPayment("240.78");
        addPayment("45.67");
        addLine(MyFilePartDescriptor.TRAILER, Map.of("numberLines", 3));
    }

    private void addPayment(String value) {
        addLine(MyFilePartDescriptor.DETAIL, Map.of(
                "datePayment", LocalDate.of(2017, 5, 23),
                "hourPayment", LocalTime.of(12, 30),
                "valuePayment", new BigDecimal(value)));
    }

    private void addLine(FilePartType filePart, Map<String, Object> values) {
        structuredFile.computeIfAbsent(filePart, key -> new ArrayList<>())
                .add(new StructuredProcessedLine(filePart, values));
    }

    private <T extends ConvertedFileValue> T convert(T target) {
        return new FileValueConverter().convert(target, new BankPaymentTestLayout(), structuredFile);
    }

    @Test
    void fillsTheObjectAndItsList() {
        BankDayPaymentsVO bankDay = convert(new BankDayPaymentsVO());

        assertEquals(LocalDate.of(2017, 5, 23), bankDay.getSentDate());
        assertEquals(5, bankDay.getNumberOfFile());
        assertEquals(3, bankDay.getNumberOfPayments());
        assertEquals(List.of(new BigDecimal("124.54"), new BigDecimal("240.78"), new BigDecimal("45.67")),
                bankDay.getPayments().stream().map(PaymentVO::getValueOfPayment).toList());
    }

    @Test
    void theSameFileCanBeConvertedTwice() {
        convert(new BankDayPaymentsVO());
        assertEquals(3, convert(new BankDayPaymentsVO()).getPayments().size());
    }

    @Test
    void theItemsOfTheListCanUseTheHeader() {
        for (PaymentWithFileDate payment : convert(new PaymentsWithFileDate()).payments) {
            assertEquals(LocalDate.of(2017, 5, 23), payment.fileDate);
        }
    }

    @Test
    void aFileWithoutDetailsGivesAnEmptyList() {
        structuredFile.remove(MyFilePartDescriptor.DETAIL);
        assertEquals(List.of(), convert(new BankDayPaymentsVO()).getPayments());
    }

    @Test
    void aFileWithoutTrailerIsAnError() {
        structuredFile.remove(MyFilePartDescriptor.TRAILER);
        assertFails(new BankDayPaymentsVO(), "no TRAILER line");
    }

    @Test
    void wrongMappingsAreErrors() {
        assertFails(new WrongType(), "java.lang.Integer");
        assertFails(new WrongName(), "no field named typo");
        assertFails(new NestedLists(), "Nested lists");
    }

    private void assertFails(ConvertedFileValue target, String expectedMessage) {
        var exception = assertThrows(ConversionFromLayoutException.class, () -> convert(target));
        assertTrue(exception.getMessage().contains(expectedMessage), exception.getMessage());
    }
}
