package br.com.sorrisoclinic;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Payment {
    private static int nextCode = 1;

    private final String code;
    private final String patientName;
    private final String patientCpf;
    private final String procedure;
    private final BigDecimal originalValue;
    private final BigDecimal discount;
    private final BigDecimal finalValue;
    private final PaymentMethod method;
    private final LocalDate date;
    private final String observation;
    private final String insuranceName;
    private PaymentStatus status;
    private BigDecimal amountReceived = BigDecimal.ZERO;
    private BigDecimal change = BigDecimal.ZERO;
    private int installments = 1;
    private String cardBrand = "";
    private String cardLastFour = "";
    private Invoice invoice;

    public Payment(String patientName, String patientCpf, String procedure,
                   BigDecimal originalValue, BigDecimal discount, PaymentMethod method,
                   String observation, String insuranceName) {
        this.code = String.format("PG-%06d", nextCode++);
        this.patientName = patientName;
        this.patientCpf = patientCpf;
        this.procedure = procedure;
        this.originalValue = originalValue;
        this.discount = discount;
        this.finalValue = originalValue.subtract(discount).max(BigDecimal.ZERO);
        this.method = method;
        this.date = LocalDate.now();
        this.observation = observation;
        this.insuranceName = insuranceName;
        this.status = PaymentStatus.PENDING;
    }

    public void configureCash(BigDecimal received) {
        amountReceived = received.max(BigDecimal.ZERO);
        change = received.subtract(finalValue).max(BigDecimal.ZERO);
        status = received.compareTo(finalValue) >= 0 ? PaymentStatus.PAID : PaymentStatus.PARTIAL;
    }

    public void configureCard(String brand, String lastFour, int installments) {
        cardBrand = brand;
        cardLastFour = lastFour;
        this.installments = installments;
    }

    public void confirm() {
        if (status != PaymentStatus.CANCELED) {
            status = PaymentStatus.PAID;
            amountReceived = finalValue;
        }
    }

    public void cancel() {
        status = PaymentStatus.CANCELED;
    }

    public boolean canIssueDocument() {
        return status == PaymentStatus.PAID;
    }

    public BigDecimal installmentValue() {
        return finalValue.divide(BigDecimal.valueOf(installments), 2, java.math.RoundingMode.HALF_UP);
    }

    public String getCode() { return code; }
    public String getPatientName() { return patientName; }
    public String getPatientCpf() { return patientCpf; }
    public String getProcedure() { return procedure; }
    public BigDecimal getOriginalValue() { return originalValue; }
    public BigDecimal getDiscount() { return discount; }
    public BigDecimal getFinalValue() { return finalValue; }
    public PaymentMethod getMethod() { return method; }
    public LocalDate getDate() { return date; }
    public String getObservation() { return observation; }
    public String getInsuranceName() { return insuranceName; }
    public PaymentStatus getStatus() { return status; }
    public BigDecimal getAmountReceived() { return amountReceived; }
    public BigDecimal getChange() { return change; }
    public int getInstallments() { return installments; }
    public String getCardBrand() { return cardBrand; }
    public String getCardLastFour() { return cardLastFour; }
    public Invoice getInvoice() { return invoice; }
    public void setInvoice(Invoice invoice) { this.invoice = invoice; }
}
