package br.com.sorrisoclinic;

public enum PaymentMethod {
    PIX("PIX"),
    CREDIT_CARD("Cartão de crédito"),
    DEBIT_CARD("Cartão de débito"),
    BOLETO("Boleto"),
    CASH("Dinheiro"),
    INSURANCE("Convênio");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
