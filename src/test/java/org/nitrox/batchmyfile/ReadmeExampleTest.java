package org.nitrox.batchmyfile;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.nitrox.batchmyfile.builder.LayoutFieldBuilder;
import org.nitrox.batchmyfile.converter.ConvertedFileValue;
import org.nitrox.batchmyfile.dataType.AlfaNumericDTC;
import org.nitrox.batchmyfile.dataType.DataTypeConverter;
import org.nitrox.batchmyfile.dataType.DateDTC;
import org.nitrox.batchmyfile.dataType.DecimalDTC;
import org.nitrox.batchmyfile.dataType.IntegerDTC;
import org.nitrox.batchmyfile.file.FilePartType;
import org.nitrox.batchmyfile.layout.Field;
import org.nitrox.batchmyfile.layout.Layout;
import org.nitrox.batchmyfile.layout.annotation.LayoutField;
import org.nitrox.batchmyfile.layout.annotation.LayoutPart;
import org.nitrox.batchmyfile.layout.annotation.PartFileDescriptorField;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.nitrox.batchmyfile.layout.DefaultFilePartType.DETAIL;
import static org.nitrox.batchmyfile.layout.DefaultFilePartType.HEADER;
import static org.nitrox.batchmyfile.layout.DefaultFilePartType.PART_DESCRIPTOR;
import static org.nitrox.batchmyfile.layout.DefaultFilePartType.TRAILER;

/** Keeps the example of the README working: change both together. */
class ReadmeExampleTest {

    static class PaymentLayout implements Layout {

        @PartFileDescriptorField
        private final Field recordType = field("recordType", 1, new AlfaNumericDTC(), PART_DESCRIPTOR);

        @Override
        public List<Field> getFields() {
            return List.of(
                    recordType,
                    field("creationDate", 8, new DateDTC("yyyyMMdd"), HEADER),
                    field("fileNumber", 4, new IntegerDTC(), HEADER),
                    field("lineNumber", 4, new IntegerDTC(), DETAIL),
                    field("paymentDate", 8, new DateDTC("yyyyMMdd"), DETAIL),
                    field("amount", 7, new DecimalDTC(2), DETAIL),
                    field("numberOfPayments", 4, new IntegerDTC(), TRAILER));
        }

        private static Field field(String name, int size, DataTypeConverter dataType, FilePartType filePart) {
            return LayoutFieldBuilder.newBuilder()
                    .name(name).size(size).dataType(dataType).filePartType(filePart).obligatory(true)
                    .build();
        }
    }

    static class PaymentFile implements ConvertedFileValue {

        @LayoutField(name = "creationDate", partFile = "HEADER")
        LocalDate creationDate;

        @LayoutPart(filePartName = "DETAIL")
        List<Payment> payments;

        @LayoutField(name = "numberOfPayments", partFile = "TRAILER")
        Integer numberOfPayments;
    }

    static class Payment implements ConvertedFileValue {

        @LayoutField(name = "paymentDate", partFile = "DETAIL")
        LocalDate date;

        @LayoutField(name = "amount", partFile = "DETAIL")
        BigDecimal amount;
    }

    @Test
    void theExampleWorks(@TempDir Path directory) throws IOException {
        Path path = Files.writeString(directory.resolve("payments.txt"), """
                0201709120001
                10001201705230012990
                10002201705230013050
                20002
                """);

        PaymentFile paymentFile = new BatchMyFile<PaymentFile>()
                .forThis(new PaymentFile())
                .withLayout(new PaymentLayout())
                .ofFile(path.toFile())
                .process();

        assertEquals(LocalDate.of(2017, 9, 12), paymentFile.creationDate);
        assertEquals(2, paymentFile.numberOfPayments);
        assertEquals(new BigDecimal("129.90"), paymentFile.payments.get(0).amount);
        assertEquals(new BigDecimal("130.50"), paymentFile.payments.get(1).amount);
    }
}
