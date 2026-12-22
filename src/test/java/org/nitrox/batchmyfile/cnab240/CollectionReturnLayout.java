package org.nitrox.batchmyfile.cnab240;

import org.nitrox.batchmyfile.builder.LayoutFieldBuilder;
import org.nitrox.batchmyfile.dataType.AlfaNumericDTC;
import org.nitrox.batchmyfile.dataType.DataTypeConverter;
import org.nitrox.batchmyfile.dataType.DateDTC;
import org.nitrox.batchmyfile.dataType.DecimalDTC;
import org.nitrox.batchmyfile.dataType.HourDTC;
import org.nitrox.batchmyfile.dataType.IntegerDTC;
import org.nitrox.batchmyfile.layout.Field;
import org.nitrox.batchmyfile.layout.Layout;
import org.nitrox.batchmyfile.layout.annotation.PartFileDescriptorField;
import org.nitrox.batchmyfile.layout.annotation.SegmentField;

import java.util.List;

import static org.nitrox.batchmyfile.cnab240.Cnab240Part.BATCH_HEADER;
import static org.nitrox.batchmyfile.cnab240.Cnab240Part.BATCH_TRAILER;
import static org.nitrox.batchmyfile.cnab240.Cnab240Part.FILE_HEADER;
import static org.nitrox.batchmyfile.cnab240.Cnab240Part.FILE_TRAILER;
import static org.nitrox.batchmyfile.cnab240.Cnab240Part.PART_DESCRIPTOR;
import static org.nitrox.batchmyfile.cnab240.Cnab240Part.SEGMENT_T;
import static org.nitrox.batchmyfile.cnab240.Cnab240Part.SEGMENT_U;

/**
 * The return file of bank slips ("retorno de cobrança"), with the main fields of the CNAB 240 layout.
 * Fields that are not listed are ignored. The positions come from the manual of one bank (Safra, May 2026):
 * each bank may have its own differences, so always check its manual.
 */
class CollectionReturnLayout implements Layout {

    private static final DataTypeConverter TEXT = new AlfaNumericDTC();
    private static final DataTypeConverter INTEGER = new IntegerDTC();
    private static final DataTypeConverter AMOUNT = new DecimalDTC(2);
    private static final DataTypeConverter DATE = new DateDTC("ddMMyyyy");

    @PartFileDescriptorField
    private final Field recordType = obligatory("recordType", 8, 8, TEXT, PART_DESCRIPTOR);

    @SegmentField
    private final Field segment = obligatory("segment", 14, 14, TEXT, PART_DESCRIPTOR);

    @Override
    public List<Field> getFields() {
        return List.of(
                recordType,
                segment,

                obligatory("bankCode", 1, 3, TEXT, FILE_HEADER),
                obligatory("companyName", 73, 102, TEXT, FILE_HEADER),
                obligatory("creationDate", 144, 151, DATE, FILE_HEADER),
                obligatory("creationTime", 152, 157, new HourDTC("HHmmss"), FILE_HEADER),
                obligatory("fileNumber", 158, 163, INTEGER, FILE_HEADER),

                obligatory("batchNumber", 4, 7, INTEGER, BATCH_HEADER),
                optional("creditDate", 200, 207, DATE, BATCH_HEADER),

                obligatory("movementCode", 16, 17, TEXT, SEGMENT_T),
                obligatory("bankSlipNumber", 38, 57, TEXT, SEGMENT_T),
                optional("documentNumber", 59, 73, TEXT, SEGMENT_T),
                optional("dueDate", 74, 81, DATE, SEGMENT_T),
                obligatory("amount", 82, 96, AMOUNT, SEGMENT_T),
                optional("payerName", 149, 188, TEXT, SEGMENT_T),
                optional("fee", 199, 213, AMOUNT, SEGMENT_T),

                optional("interest", 18, 32, AMOUNT, SEGMENT_U),
                optional("paidAmount", 78, 92, AMOUNT, SEGMENT_U),
                optional("netAmount", 93, 107, AMOUNT, SEGMENT_U),
                obligatory("occurrenceDate", 138, 145, DATE, SEGMENT_U),
                optional("creditDate", 146, 153, DATE, SEGMENT_U),

                obligatory("numberOfRecords", 18, 23, INTEGER, BATCH_TRAILER),

                obligatory("numberOfBatches", 18, 23, INTEGER, FILE_TRAILER),
                obligatory("numberOfRecords", 24, 29, INTEGER, FILE_TRAILER));
    }

    private static Field obligatory(String name, int from, int to, DataTypeConverter dataType, Cnab240Part filePart) {
        return field(name, from, to, dataType, filePart, true);
    }

    private static Field optional(String name, int from, int to, DataTypeConverter dataType, Cnab240Part filePart) {
        return field(name, from, to, dataType, filePart, false);
    }

    private static Field field(String name, int from, int to, DataTypeConverter dataType, Cnab240Part filePart,
                               boolean obligatory) {
        return LayoutFieldBuilder.newBuilder()
                .name(name).positions(from, to).dataType(dataType).filePartType(filePart).obligatory(obligatory)
                .build();
    }
}
