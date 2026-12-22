package org.nitrox.batchmyfile.cnab240;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.nitrox.batchmyfile.BatchMyFile;
import org.nitrox.batchmyfile.exception.ConversionFromLayoutException;
import org.nitrox.batchmyfile.exception.ProcessPositionalFileException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Reading a CNAB 240 return file, with fictitious data")
class CollectionReturnTest {

    private static final Path EXAMPLE = Path.of("src/test/resources/cnab240/collection-return.ret");

    /** Indexes of the lines in the example. */
    private static final int FIRST_SEGMENT_T = 2;
    private static final int FIRST_SEGMENT_U = 3;
    private static final int FIRST_BATCH_TRAILER = 7;

    @TempDir
    private Path directory;

    private final List<String> lines = new ArrayList<>(Files.readAllLines(EXAMPLE, StandardCharsets.ISO_8859_1));

    CollectionReturnTest() throws IOException {
    }

    private static CollectionReturnFile read(Path path, Charset charset) {
        return new BatchMyFile<CollectionReturnFile>()
                .forThis(new CollectionReturnFile())
                .withLayout(new CollectionReturnLayout())
                .withCharset(charset)
                .ofFile(path.toFile())
                .process();
    }

    private CollectionReturnFile readChangedLines() throws IOException {
        Path changed = Files.write(directory.resolve("changed.ret"), lines, StandardCharsets.ISO_8859_1);
        return read(changed, StandardCharsets.ISO_8859_1);
    }

    @Test
    void everyLineOfTheExampleHas240Positions() {
        assertTrue(lines.stream().allMatch(line -> line.length() == 240));
    }

    @Test
    void readsTheFileHeaderAndTrailer() {
        CollectionReturnFile file = read(EXAMPLE, StandardCharsets.ISO_8859_1);

        assertEquals("LOJA FICTÍCIA LTDA", file.companyName);
        assertEquals(LocalDate.of(2026, 12, 15), file.creationDate);
        assertEquals(LocalTime.of(8, 30), file.creationTime);
        assertEquals(file.batches.size(), file.numberOfBatches);
        assertEquals(lines.size(), file.numberOfRecords);
    }

    @Test
    void eachBatchHasItsOwnBankSlipsAndTrailer() {
        List<CollectionReturnFile.Batch> batches = read(EXAMPLE, StandardCharsets.ISO_8859_1).batches;

        assertEquals(List.of(1, 2), batches.stream().map(batch -> batch.number).toList());
        assertEquals(List.of(7, 4), batches.stream().map(batch -> batch.numberOfRecords).toList());
        assertEquals(List.of("00000000001", "00000000002"),
                batches.get(0).bankSlips.stream().map(bankSlip -> bankSlip.number).toList());
        assertEquals(List.of("00000000003"),
                batches.get(1).bankSlips.stream().map(bankSlip -> bankSlip.number).toList());
    }

    @Test
    void eachBankSlipJoinsItsSegments() {
        var batches = read(EXAMPLE, StandardCharsets.ISO_8859_1).batches;

        var paid = batches.get(0).bankSlips.get(0);
        assertEquals("06", paid.movementCode);
        assertEquals("JOSÉ DA SILVA", paid.payerName);
        assertEquals(LocalDate.of(2026, 12, 10), paid.dueDate);
        assertEquals(new BigDecimal("150.00"), paid.amount);
        assertEquals(new BigDecimal("151.55"), paid.paidAmount);
        assertEquals(LocalDate.of(2026, 12, 16), paid.creditDate);

        assertEquals(new BigDecimal("1234567.89"), batches.get(0).bankSlips.get(1).paidAmount);

        var registered = batches.get(1).bankSlips.get(0);
        assertEquals("02", registered.movementCode);
        assertEquals(new BigDecimal("0.00"), registered.paidAmount);
        assertNull(registered.creditDate);
    }

    @Test
    void aBankSlipNeverTakesTheSegmentOfAnother() {
        lines.remove(FIRST_SEGMENT_U);
        var exception = assertThrows(ConversionFromLayoutException.class, this::readChangedLines);
        assertTrue(exception.getMessage().contains("no SEGMENT_U line"), exception.getMessage());
        assertTrue(exception.getMessage().contains("starts in line number 3"), exception.getMessage());
    }

    @Test
    void aSegmentWithoutItsFirstLineIsAnError() {
        lines.remove(FIRST_SEGMENT_T);
        var exception = assertThrows(ConversionFromLayoutException.class, this::readChangedLines);
        assertTrue(exception.getMessage().contains("SEGMENT_U in line number 3"), exception.getMessage());
    }

    @Test
    void aRepeatedSegmentIsAnError() {
        lines.add(FIRST_SEGMENT_U, lines.get(FIRST_SEGMENT_U));
        var exception = assertThrows(ConversionFromLayoutException.class, this::readChangedLines);
        assertTrue(exception.getMessage().contains("line number 5 is another SEGMENT_U"), exception.getMessage());
    }

    @Test
    void aBatchWithoutTrailerIsAnError() {
        lines.remove(FIRST_BATCH_TRAILER);
        var exception = assertThrows(ConversionFromLayoutException.class, this::readChangedLines);
        assertTrue(exception.getMessage().contains("no BATCH_TRAILER line"), exception.getMessage());
    }

    @Test
    void anUnknownSegmentIsAnError() {
        String segmentU = lines.get(FIRST_SEGMENT_U);
        lines.set(FIRST_SEGMENT_U, segmentU.substring(0, 13) + "Z" + segmentU.substring(14));
        var exception = assertThrows(ProcessPositionalFileException.class, this::readChangedLines);
        assertEquals(4, exception.getLineNumber());
        assertEquals(14, exception.getPosition());
        assertTrue(exception.getMessage().contains("Unknown segment 'Z'"), exception.getMessage());
    }

    @Test
    void theWrongCharsetIsAnError() {
        var exception = assertThrows(UncheckedIOException.class, () -> read(EXAMPLE, StandardCharsets.UTF_8));
        assertTrue(exception.getMessage().endsWith("as UTF-8"), exception.getMessage());
    }
}
