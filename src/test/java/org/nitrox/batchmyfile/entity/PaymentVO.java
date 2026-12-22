package org.nitrox.batchmyfile.entity;

import org.nitrox.batchmyfile.converter.ConvertedFileValue;
import org.nitrox.batchmyfile.layout.annotation.LayoutField;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.LocalDate;

public class PaymentVO implements ConvertedFileValue {

    @LayoutField(name = "datePayment", partFile = "DETAIL")
    private LocalDate dateOfPayment;

    @LayoutField(name = "hourPayment", partFile = "DETAIL")
    private LocalTime hourOfPayment;

    @LayoutField(name = "valuePayment", partFile = "DETAIL")
    private BigDecimal valueOfPayment;

    public LocalDate getDateOfPayment() {
        return dateOfPayment;
    }

    public void setDateOfPayment(LocalDate dateOfPayment) {
        this.dateOfPayment = dateOfPayment;
    }

    public LocalTime getHourOfPayment() {
        return hourOfPayment;
    }

    public void setHourOfPayment(LocalTime hourOfPayment) {
        this.hourOfPayment = hourOfPayment;
    }

    public BigDecimal getValueOfPayment() {
        return valueOfPayment;
    }

    public void setValueOfPayment(BigDecimal valueOfPayment) {
        this.valueOfPayment = valueOfPayment;
    }
}
