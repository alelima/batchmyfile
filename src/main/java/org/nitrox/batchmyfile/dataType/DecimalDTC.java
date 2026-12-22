package org.nitrox.batchmyfile.dataType;

import org.nitrox.batchmyfile.util.StringUtil;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/**
 * Unsigned decimal with a fixed number of decimal places, as a {@link BigDecimal}.
 * By default the decimal separator is implicit: with 2 places, 1050 is 10.50.
 *
 * @author Alessandro Lima
 */
public class DecimalDTC implements DataTypeConverter {

    private static final int DEFAULT_DECIMAL_PLACES = 2;

    private final int numberOfDecimalPlaces;

    private final boolean useSeparator;

    public DecimalDTC() {
        this(DEFAULT_DECIMAL_PLACES, false);
    }

    public DecimalDTC(int numberOfDecimalPlaces) {
        this(numberOfDecimalPlaces, false);
    }

    public DecimalDTC(boolean useSeparator) {
        this(DEFAULT_DECIMAL_PLACES, useSeparator);
    }

    /** @param useSeparator true if the file has an explicit "." before the decimal places */
    public DecimalDTC(int numberOfDecimalPlaces, boolean useSeparator) {
        this.numberOfDecimalPlaces = numberOfDecimalPlaces;
        this.useSeparator = useSeparator;
    }

    @Override
    public Object toObject(String value) {
        String digits = value;
        if (useSeparator && numberOfDecimalPlaces > 0) {
            int separator = value.length() - numberOfDecimalPlaces - 1;
            if (separator < 0 || value.charAt(separator) != '.') {
                throw new NumberFormatException(
                        "Expected " + numberOfDecimalPlaces + " decimal places after a '.': '" + value + "'");
            }
            digits = value.substring(0, separator) + value.substring(separator + 1);
        }
        StringUtil.requireDigits(digits);
        return new BigDecimal(new BigInteger(digits), numberOfDecimalPlaces);
    }

    /** @throws ArithmeticException if the value has more decimal places than the field */
    @Override
    public String toString(Object value) {
        BigDecimal scaled = ((BigDecimal) value).setScale(numberOfDecimalPlaces, RoundingMode.UNNECESSARY);
        StringUtil.requireDigits(scaled.unscaledValue().toString());
        return useSeparator ? scaled.toPlainString() : scaled.unscaledValue().toString();
    }
}
