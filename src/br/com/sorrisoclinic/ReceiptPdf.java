package br.com.sorrisoclinic;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ReceiptPdf {
    private static final Charset PDF_CHARSET = Charset.forName("windows-1252");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(Locale.of("pt", "BR"));
    private static final String NAVY = "0.07 0.23 0.26";
    private static final String BLUE = "0.12 0.36 0.40";
    private static final String LIGHT_BLUE = "0.91 0.96 0.96";
    private static final String SOFT_GRAY = "0.96 0.97 0.97";
    private static final String GREEN = "0.16 0.47 0.34";

    private ReceiptPdf() { }

    public static void write(File file, Payment payment) throws IOException {
        String content = pageContent(payment);
        List<byte[]> objects = new ArrayList<>();
        objects.add(bytes("<< /Type /Catalog /Pages 2 0 R >>"));
        objects.add(bytes("<< /Type /Pages /Kids [3 0 R] /Count 1 >>"));
        objects.add(bytes("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>"));
        objects.add(bytes("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
        objects.add(bytes("<< /Length " + content.getBytes(PDF_CHARSET).length + " >>\nstream\n" + content + "\nendstream"));

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        write(pdf, "%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);
        for (int index = 0; index < objects.size(); index++) {
            offsets.add(pdf.size());
            write(pdf, (index + 1) + " 0 obj\n");
            pdf.write(objects.get(index));
            write(pdf, "\nendobj\n");
        }
        int xref = pdf.size();
        write(pdf, "xref\n0 " + (objects.size() + 1) + "\n0000000000 65535 f \n");
        for (int index = 1; index < offsets.size(); index++) write(pdf, String.format("%010d 00000 n \n", offsets.get(index)));
        write(pdf, "trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");
        java.nio.file.Files.write(file.toPath(), pdf.toByteArray());
    }

    private static String pageContent(Payment payment) {
        StringBuilder pdf = new StringBuilder();
        rect(pdf, 0, 0, 595, 842, "1 1 1", true);
        rect(pdf, 0, 742, 595, 100, NAVY, true);
        circle(pdf, 78, 790, 25, "1 1 1", true);
        text(pdf, "S", 70, 782, 24, BLUE);
        text(pdf, "SORRISO CLINIC", 120, 804, 22, "1 1 1");
        text(pdf, "Clínica Odontológica", 122, 785, 11, "0.78 0.90 0.90");
        text(pdf, "RECIBO DE PAGAMENTO", 350, 795, 13, "1 1 1");
        text(pdf, "Documento acadêmico - sem validade fiscal", 350, 777, 8, "0.78 0.90 0.90");

        text(pdf, "RECIBO Nº " + payment.getCode(), 55, 710, 11, NAVY);
        text(pdf, "Emitido em: " + payment.getDate().format(DATE_FORMAT), 390, 710, 9, "0.35 0.42 0.43");

        section(pdf, "PACIENTE", 55, 672);
        text(pdf, "Nome", 70, 645, 8, "0.35 0.42 0.43");
        text(pdf, payment.getPatientName(), 70, 628, 12, NAVY);
        text(pdf, "CPF", 350, 645, 8, "0.35 0.42 0.43");
        text(pdf, maskCpf(payment.getPatientCpf()), 350, 628, 12, NAVY);

        section(pdf, "DETALHES DO ATENDIMENTO", 55, 582);
        rect(pdf, 55, 500, 485, 58, LIGHT_BLUE, true);
        text(pdf, "Procedimento", 72, 540, 8, "0.35 0.42 0.43");
        text(pdf, payment.getProcedure(), 72, 522, 12, NAVY);
        text(pdf, "Data do atendimento", 365, 540, 8, "0.35 0.42 0.43");
        text(pdf, payment.getDate().format(DATE_FORMAT), 365, 522, 11, NAVY);

        section(pdf, "RESUMO FINANCEIRO", 55, 462);
        rect(pdf, 55, 337, 485, 105, SOFT_GRAY, true);
        moneyLine(pdf, "Valor do procedimento", payment.getOriginalValue(), 415);
        moneyLine(pdf, "Desconto", payment.getDiscount(), 387);
        line(pdf, 72, 370, 523, 370, "0.78 0.82 0.82", 1);
        text(pdf, "TOTAL PAGO", 72, 348, 12, NAVY);
        text(pdf, money(payment.getFinalValue()), 400, 348, 16, GREEN);

        section(pdf, "PAGAMENTO", 55, 301);
        text(pdf, "Forma", 70, 275, 8, "0.35 0.42 0.43");
        text(pdf, payment.getMethod().toString(), 70, 258, 11, NAVY);
        text(pdf, "Data do pagamento", 280, 275, 8, "0.35 0.42 0.43");
        text(pdf, payment.getDate().format(DATE_FORMAT), 280, 258, 11, NAVY);
        pill(pdf, 440, 250, payment.getStatus().toString().toUpperCase());
        String detail = paymentDetail(payment);
        text(pdf, detail, 70, 226, 9, "0.35 0.42 0.43");

        rect(pdf, 55, 145, 485, 54, LIGHT_BLUE, true);
        text(pdf, "Declaramos o recebimento do valor de " + money(payment.getFinalValue()), 72, 177, 9, NAVY);
        text(pdf, "referente ao procedimento de " + payment.getProcedure() + " realizado para " + payment.getPatientName() + ".", 72, 158, 8, NAVY);

        line(pdf, 185, 88, 410, 88, NAVY, 1);
        text(pdf, "Sorriso Clinic", 267, 70, 10, NAVY);
        text(pdf, "Responsável pelo recebimento", 235, 55, 8, "0.35 0.42 0.43");
        line(pdf, 55, 35, 540, 35, "0.78 0.82 0.82", 0.7f);
        text(pdf, "Sorriso Clinic - Sistema acadêmico de gerenciamento odontológico", 55, 22, 7, "0.35 0.42 0.43");
        text(pdf, "Este documento é uma simulação acadêmica e não possui validade fiscal ou legal.", 55, 11, 7, "0.35 0.42 0.43");
        return pdf.toString();
    }

    private static String paymentDetail(Payment payment) {
        return switch (payment.getMethod()) {
            case PIX -> "PIX - Código da transação: PIX-" + payment.getCode().replace("PG-", "");
            case CREDIT_CARD, DEBIT_CARD -> payment.getMethod() + " - Final: **** " + safe(payment.getCardLastFour()) + " - " + payment.getInstallments() + "x de " + money(payment.installmentValue());
            case CASH -> "Dinheiro - Valor recebido: " + money(payment.getAmountReceived()) + " - Troco: " + money(payment.getChange());
            case BOLETO -> "Boleto - Código: BOL-" + payment.getCode().replace("PG-", "");
            case INSURANCE -> "Convênio" + (payment.getInsuranceName().isBlank() ? "" : ": " + payment.getInsuranceName());
        };
    }

    private static String maskCpf(String cpf) {
        if (cpf == null || cpf.isBlank()) return "Não informado";
        String digits = cpf.replaceAll("\\D", "");
        if (digits.length() != 11) return cpf;
        return "***.***.***-" + digits.substring(9);
    }

    private static String safe(String value) { return value == null || value.isBlank() ? "não informado" : value; }
    private static String money(BigDecimal value) { return CURRENCY.format(value); }
    private static void section(StringBuilder pdf, String title, float x, float y) { text(pdf, title, x, y, 9, BLUE); line(pdf, x, y - 8, 540, y - 8, "0.78 0.85 0.85", 0.8f); }
    private static void moneyLine(StringBuilder pdf, String label, BigDecimal value, float y) { text(pdf, label, 72, y, 9, "0.35 0.42 0.43"); text(pdf, money(value), 400, y, 9, NAVY); }
    private static void pill(StringBuilder pdf, float x, float y, String value) { rect(pdf, x, y, 82, 22, "0.87 0.96 0.91", true); text(pdf, value, x + 15, y + 7, 8, GREEN); }
    private static void rect(StringBuilder pdf, float x, float y, float width, float height, String color, boolean fill) { pdf.append(color).append(fill ? " rg\n" : " RG\n").append(x).append(' ').append(y).append(' ').append(width).append(' ').append(height).append(" re ").append(fill ? "f" : "S").append('\n'); }
    private static void circle(StringBuilder pdf, float x, float y, float radius, String color, boolean fill) { pdf.append(color).append(fill ? " rg\n" : " RG\n"); pdf.append(x - radius).append(' ').append(y - radius).append(' ').append(radius * 2).append(' ').append(radius * 2).append(" re ").append(fill ? "f" : "S").append('\n'); }
    private static void line(StringBuilder pdf, float x1, float y1, float x2, float y2, String color, float width) { pdf.append(color).append(" RG\n").append(width).append(" w\n").append(x1).append(' ').append(y1).append(" m ").append(x2).append(' ').append(y2).append(" l S\n"); }
    private static void text(StringBuilder pdf, String value, float x, float y, float size, String color) { pdf.append("BT\n/F1 ").append(size).append(" Tf\n").append(color).append(" rg\n").append(x).append(' ').append(y).append(" Td\n(").append(escape(value)).append(") Tj\nET\n"); }
    private static String escape(String value) { return value.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)"); }
    private static byte[] bytes(String value) { return value.getBytes(PDF_CHARSET); }
    private static void write(ByteArrayOutputStream output, String value) { output.writeBytes(bytes(value)); }
}
