package br.com.sorrisoclinic;

public enum PaymentStatus {
    PENDING("Pendente"),
    PAID("Pago"),
    CANCELED("Cancelado"),
    PARTIAL("Parcial");

    private final String label;

    PaymentStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
