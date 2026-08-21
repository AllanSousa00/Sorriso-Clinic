package br.com.sorrisoclinic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class Invoice {
    private static int nextNumber = 1;

    private final String number;
    private final String controlKey;
    private final Payment payment;
    private final LocalDate date;
    private boolean canceled;

    public Invoice(Payment payment) {
        this.number = String.format("NF-%06d", nextNumber++);
        this.controlKey = String.format("SORRISO-%d-%06d", LocalDate.now().getYear(), nextNumber - 1);
        this.payment = payment;
        this.date = LocalDate.now();
    }

    public void cancel() { canceled = true; }
    public boolean isCanceled() { return canceled; }
    public String getNumber() { return number; }
    public String getControlKey() { return controlKey; }
    public Payment getPayment() { return payment; }
    public LocalDate getDate() { return date; }

    public String toText() {
        String status = canceled ? "CANCELADA" : payment.getStatus().toString().toUpperCase();
        return "SORRISO CLINIC\n" +
                "CLÍNICA ODONTOLÓGICA - DADOS FICTÍCIOS\n" +
                "NOTA DE SERVIÇO - SIMULAÇÃO\n\n" +
                "Nota: " + number + "    Data: " + date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + "\n" +
                "Chave de controle: " + controlKey + "\n\n" +
                "EMITENTE\nCNPJ fictício: 12.345.678/0001-90\nRua das Acácias, 100 - São Paulo/SP\nTelefone: (11) 3000-0000\n\n" +
                "PACIENTE\nNome: " + payment.getPatientName() + "\nCPF: " + payment.getPatientCpf() + "\n\n" +
                "SERVIÇO\n" + payment.getProcedure() + "\n" +
                "Valor: " + money(payment.getOriginalValue()) + "\n" +
                "Desconto: " + money(payment.getDiscount()) + "\n" +
                "TOTAL: " + money(payment.getFinalValue()) + "\n\n" +
                "Pagamento: " + payment.getMethod() + "\nStatus: " + status + "\nValor pago: " + money(payment.getAmountReceived()) + "\n\n" +
                "Documento acadêmico sem validade fiscal.\nNão é NF-e oficial nem documento emitido por órgão público.\n";
    }

    private String money(BigDecimal value) {
        return java.text.NumberFormat.getCurrencyInstance(java.util.Locale.of("pt", "BR")).format(value);
    }
}
