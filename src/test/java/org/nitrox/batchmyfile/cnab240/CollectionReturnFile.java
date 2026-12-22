package org.nitrox.batchmyfile.cnab240;

import org.nitrox.batchmyfile.converter.ConvertedFileValue;
import org.nitrox.batchmyfile.layout.annotation.LayoutField;
import org.nitrox.batchmyfile.layout.annotation.LayoutPart;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

class CollectionReturnFile implements ConvertedFileValue {

    @LayoutField(name = "companyName", partFile = "FILE_HEADER")
    String companyName;

    @LayoutField(name = "creationDate", partFile = "FILE_HEADER")
    LocalDate creationDate;

    @LayoutField(name = "creationTime", partFile = "FILE_HEADER")
    LocalTime creationTime;

    @LayoutPart(filePartName = "BATCH_HEADER",
            includes = {"SEGMENT_T", "SEGMENT_U", "SEGMENT_Y", "BATCH_TRAILER"})
    List<Batch> batches;

    @LayoutField(name = "numberOfBatches", partFile = "FILE_TRAILER")
    Integer numberOfBatches;

    @LayoutField(name = "numberOfRecords", partFile = "FILE_TRAILER")
    Integer numberOfRecords;

    static class Batch {

        @LayoutField(name = "batchNumber", partFile = "BATCH_HEADER")
        Integer number;

        @LayoutPart(filePartName = "SEGMENT_T", includes = {"SEGMENT_U", "SEGMENT_Y"})
        List<BankSlip> bankSlips;

        @LayoutField(name = "numberOfRecords", partFile = "BATCH_TRAILER")
        Integer numberOfRecords;
    }

    /** One bank slip takes two lines: segments T and U. */
    static class BankSlip {

        @LayoutField(name = "movementCode", partFile = "SEGMENT_T")
        String movementCode;

        @LayoutField(name = "bankSlipNumber", partFile = "SEGMENT_T")
        String number;

        @LayoutField(name = "payerName", partFile = "SEGMENT_T")
        String payerName;

        @LayoutField(name = "dueDate", partFile = "SEGMENT_T")
        LocalDate dueDate;

        @LayoutField(name = "amount", partFile = "SEGMENT_T")
        BigDecimal amount;

        @LayoutField(name = "paidAmount", partFile = "SEGMENT_U")
        BigDecimal paidAmount;

        @LayoutField(name = "creditDate", partFile = "SEGMENT_U")
        LocalDate creditDate;
    }
}
