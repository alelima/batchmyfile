package org.nitrox.batchmyfile;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.nitrox.batchmyfile.entity.BankDayPaymentsVO;
import org.nitrox.batchmyfile.entity.BankPaymentTestLayout;
import org.nitrox.batchmyfile.exception.ProcessPositionalFileException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BatchMyFileTest {

    @TempDir
    private Path directory;

    private BankDayPaymentsVO process(String content) throws IOException {
        Path file = Files.writeString(directory.resolve("payments.txt"), content);
        return process(file);
    }

    private BankDayPaymentsVO process(Path file) {
        return new BatchMyFile<BankDayPaymentsVO>()
                .forThis(new BankDayPaymentsVO())
                .withLayout(new BankPaymentTestLayout())
                .ofFile(file.toFile())
                .process();
    }

    @Test
    void readsAWholeFile() throws IOException {
        BankDayPaymentsVO bankDay = process("""
                A2017052300001
                B2017052314350212
                B2017052409000999
                C0002
                """);

        assertEquals(LocalDate.of(2017, 5, 23), bankDay.getSentDate());
        assertEquals(1, bankDay.getNumberOfFile());
        assertEquals(2, bankDay.getNumberOfPayments());
        assertEquals(2, bankDay.getPayments().size());
        assertEquals(LocalDate.of(2017, 5, 24), bankDay.getPayments().get(1).getDateOfPayment());
        assertEquals(LocalTime.of(9, 0), bankDay.getPayments().get(1).getHourOfPayment());
        assertEquals(new BigDecimal("9.99"), bankDay.getPayments().get(1).getValueOfPayment());
    }

    @Test
    void blankLinesAreSkippedButCounted() throws IOException {
        assertEquals(0, process("A2017052300001\nC0000\n\n").getNumberOfPayments());

        var exception = assertThrows(ProcessPositionalFileException.class,
                () -> process("A2017052300001\n\nX\n"));
        assertEquals(3, exception.getLineNumber());
    }

    @Test
    void aMissingFileIsAnError() {
        assertThrows(UncheckedIOException.class, () -> process(directory.resolve("missing.txt")));
    }

    @Test
    void anIncompleteConfigurationIsAnError() {
        assertThrows(NullPointerException.class, () -> new BatchMyFile<BankDayPaymentsVO>().process());
    }
}
