# batchmyfile

[![CI](https://github.com/alelima/batchmyfile/actions/workflows/ci.yml/badge.svg)](https://github.com/alelima/batchmyfile/actions/workflows/ci.yml)

A Java library to assist in batch processing of positional (fixed-width) files.

> [!NOTE]
> This is an old project of mine, written in 2017. It is now being reviewed with the help of AI and updated to
> Java 21. The first commit has the original code.

## The problem

Many systems, banks above all, still integrate by exchanging positional files. A layout document describes the
size and the type of each field. For example, this file:

```
0201709120001
10001201705230012990
10002201705230013050
20002
```

follows this layout:

**Header**: record type = 0

| Position | Name | Data type | Obligatory |
|---|---|---|---|
| 1 - 1 | record type | Alphanumeric | yes |
| 2 - 9 | date of creation | Date | yes |
| 10 - 13 | file number | Numeric | yes |

**Detail**: record type = 1

| Position | Name | Data type | Obligatory |
|---|---|---|---|
| 1 - 1 | record type | Alphanumeric | yes |
| 2 - 5 | line number | Numeric | yes |
| 6 - 13 | date of payment | Date | yes |
| 14 - 20 | amount, 2 decimal places | Currency | yes |

**Trailer**: record type = 2

| Position | Name | Data type | Obligatory |
|---|---|---|---|
| 1 - 1 | record type | Alphanumeric | yes |
| 2 - 5 | number of payments | Numeric | yes |

## The solution

First, write a class that implements `Layout`, with the same fields as the layout document, in the same order:

```java
class PaymentLayout implements Layout {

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
```

`HEADER`, `DETAIL`, `TRAILER` and `PART_DESCRIPTOR` come from `DefaultFilePartType` (record types 0, 1 and 2).
For other record types, write your own enum that implements `FilePartType`.

Second, write the classes that receive the values, guided by annotations:

```java
class PaymentFile implements ConvertedFileValue {

    @LayoutField(name = "creationDate", partFile = "HEADER")
    LocalDate creationDate;

    @LayoutPart(filePartName = "DETAIL")
    List<Payment> payments;

    @LayoutField(name = "numberOfPayments", partFile = "TRAILER")
    Integer numberOfPayments;
}

class Payment implements ConvertedFileValue {

    @LayoutField(name = "paymentDate", partFile = "DETAIL")
    LocalDate date;

    @LayoutField(name = "amount", partFile = "DETAIL")
    BigDecimal amount;
}
```

Then read the file:

```java
PaymentFile paymentFile = new BatchMyFile<PaymentFile>()
        .forThis(new PaymentFile())
        .withLayout(new PaymentLayout())
        .ofFile(new File("payments.txt"))
        .process();
```

This example is a test of the project: [ReadmeExampleTest](src/test/java/org/nitrox/batchmyfile/ReadmeExampleTest.java).

## CNAB 240

Brazilian banks use the CNAB 240 layout, from FEBRABAN. It has the record type in position 8, details split into
segments (position 14), and batches with their own header and trailer:

```
file header             0
  batch header          1
    detail, segment T   3 T   a bank slip...
    detail, segment U   3 U   ...and its payment
  batch trailer         5
file trailer            9
```

Three features cover it. In the layout, give the positions exactly as they are in the manual of the bank. Fields that
you don't need may be left out:

```java
@PartFileDescriptorField
private final Field recordType = LayoutFieldBuilder.newBuilder()
        .name("recordType").positions(8, 8).dataType(new AlfaNumericDTC())
        .filePartType(PART_DESCRIPTOR).obligatory(true).build();
```

Mark the segment with `@SegmentField`, and return it in `getSegment()` of your `FilePartType`:

```java
SEGMENT_T("3", "T"),
SEGMENT_U("3", "U"),
```

In the classes that receive the values, `includes` tells which lines belong to the same item of a list. The items may
have lists too:

```java
@LayoutPart(filePartName = "BATCH_HEADER",
        includes = {"SEGMENT_T", "SEGMENT_U", "SEGMENT_Y", "BATCH_TRAILER"})
List<Batch> batches;

// in Batch
@LayoutPart(filePartName = "SEGMENT_T", includes = {"SEGMENT_U", "SEGMENT_Y"})
List<BankSlip> bankSlips;
```

A bank slip without its segment U is an error: it never takes the segment of another one.

The [cnab240](src/test/java/org/nitrox/batchmyfile/cnab240) test package has a complete example, which reads a
[return file](src/test/resources/cnab240/collection-return.ret) with fictitious data. Its positions come from the
manual of one bank, and others may differ: always check the manual of yours.

## Encoding

Files are read as UTF-8, unless you choose another encoding:

```java
new BatchMyFile<PaymentFile>().withCharset(StandardCharsets.ISO_8859_1)
```

## Data types

| Converter | Java type | In the file |
|---|---|---|
| `AlfaNumericDTC` | `String` | aligned to the left, completed with spaces |
| `IntegerDTC` | `Integer` | unsigned, completed with zeros on the left |
| `DecimalDTC` | `BigDecimal` | unsigned, implicit decimal separator by default |
| `DateDTC` | `LocalDate` | any date pattern; all zeros means no date |
| `HourDTC` | `LocalTime` | `HHmm` by default |

For other types, implement `DataTypeConverter`.

## Errors

A value that does not match the layout is never ignored. The exception tells the field, the position and the line:

```
Invalid value '9999'
Error in field hourPayment in position 10 from line number 7
in line: B2017052399990212
total line size: 17
```

The message has the whole line, so take care with sensitive data before you send it to a log.

## Current limits

- The totals in the trailers are read, but comparing them with the content of the file is up to you.
- It only reads files. The converters can already write a value, but nothing writes a whole file yet.
- Files are loaded entirely in memory.

## Build

It needs Java 21 or later and Maven, and has no runtime dependencies.

```bash
mvn verify
```

## License

[MIT](LICENSE)
