package br.com.sorrisoclinic;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class PresentationPdf {
    private static final Charset PDF_CHARSET = Charset.forName("windows-1252");
    private static final int LINES_PER_PAGE = 31;
    private static final String NAVY = "0.07 0.23 0.26";
    private static final String BLUE = "0.12 0.36 0.40";
    private static final String PALE = "0.91 0.96 0.96";
    private static final String ORANGE = "0.78 0.33 0.18";

    private PresentationPdf() { }

    public static void main(String[] args) throws IOException {
        write(new File("APRESENTADORA_1_SORRISO_CLINIC.pdf"), presenterOne());
        write(new File("APRESENTADORA_2_SORRISO_CLINIC.pdf"), presenterTwo());
        System.out.println("Guias das duas apresentadoras criados.");
    }

    public static void write(File file, Guide guide) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("COVER|" + guide.title);
        lines.add("COVER|Guia de apresentação do Sorriso Clinic");
        lines.add("COVER|Java 21 + JavaFX");
        lines.add("COVER|Material para estudar do zero e apresentar com segurança");
        lines.add("PAGE");
        lines.addAll(guide.lines);
        List<List<String>> pages = split(lines);
        List<byte[]> objects = new ArrayList<>();
        objects.add(bytes("<< /Type /Catalog /Pages 2 0 R >>"));
        StringBuilder kids = new StringBuilder();
        int firstPage = 3;
        for (int i = 0; i < pages.size(); i++) kids.append(firstPage + i * 2).append(" 0 R ");
        objects.add(bytes("<< /Type /Pages /Kids [" + kids + "] /Count " + pages.size() + " >>"));
        for (List<String> page : pages) {
            int pageObject = objects.size() + 1;
            int contentObject = pageObject + 1;
            objects.add(bytes("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 " + (3 + pages.size() * 2) + " 0 R >> >> /Contents " + contentObject + " 0 R >>"));
            String content = pageContent(page);
            objects.add(bytes("<< /Length " + content.getBytes(PDF_CHARSET).length + " >>\nstream\n" + content + "\nendstream"));
        }
        objects.add(bytes("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        write(pdf, "%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>(); offsets.add(0);
        for (int i = 0; i < objects.size(); i++) { offsets.add(pdf.size()); write(pdf, (i + 1) + " 0 obj\n"); pdf.write(objects.get(i)); write(pdf, "\nendobj\n"); }
        int xref = pdf.size();
        write(pdf, "xref\n0 " + (objects.size() + 1) + "\n0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) write(pdf, String.format("%010d 00000 n \n", offsets.get(i)));
        write(pdf, "trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");
        Files.write(file.toPath(), pdf.toByteArray());
    }

    private static List<List<String>> split(List<String> all) {
        List<List<String>> pages = new ArrayList<>();
        List<String> page = new ArrayList<>();
        for (String line : all) {
            if (line.equals("PAGE") || page.size() >= LINES_PER_PAGE) { if (!page.isEmpty()) pages.add(page); page = new ArrayList<>(); if (line.equals("PAGE")) continue; }
            page.addAll(wrap(line));
        }
        if (!page.isEmpty()) pages.add(page);
        return pages;
    }

    private static List<String> wrap(String line) {
        if (line.length() <= 92) return List.of(line);
        List<String> result = new ArrayList<>();
        String rest = line;
        while (rest.length() > 92) { int cut = rest.lastIndexOf(' ', 92); if (cut < 35) cut = 92; result.add(rest.substring(0, cut)); rest = rest.substring(cut + 1); }
        result.add(rest);
        return result;
    }

    private static String pageContent(List<String> lines) {
        boolean cover = lines.get(0).startsWith("COVER|");
        StringBuilder pdf = new StringBuilder();
        rect(pdf, 0, 0, 595, 842, "1 1 1", true);
        if (cover) {
            rect(pdf, 0, 0, 595, 842, NAVY, true);
            rect(pdf, 0, 580, 595, 262, BLUE, true);
            text(pdf, "S", 72, 720, 72, "1 1 1");
            text(pdf, "SORRISO CLINIC", 170, 700, 27, "1 1 1");
            text(pdf, "GUIA DE APRESENTAÇÃO", 170, 660, 16, "0.82 0.94 0.94");
            text(pdf, strip(lines.get(0)), 72, 500, 22, "1 1 1");
            text(pdf, strip(lines.get(1)), 72, 465, 13, "0.82 0.94 0.94");
            text(pdf, strip(lines.get(2)), 72, 430, 12, "1 1 1");
            text(pdf, strip(lines.get(3)), 72, 350, 11, "0.82 0.94 0.94");
            text(pdf, "Leia, pratique e demonstre o sistema com calma.", 72, 90, 10, "0.82 0.94 0.94");
            return pdf.append("q\n").append("Q\n").toString();
        }
        rect(pdf, 0, 792, 595, 50, NAVY, true);
        text(pdf, "SORRISO CLINIC", 42, 812, 13, "1 1 1");
        text(pdf, "GUIA DE APRESENTAÇÃO", 390, 812, 8, "0.82 0.94 0.94");
        float y = 765;
        for (String raw : lines) {
            String line = strip(raw);
            if (line.isBlank()) { y -= 10; continue; }
            if (line.startsWith("# ")) { rect(pdf, 38, y - 8, 519, 28, BLUE, true); text(pdf, line.substring(2), 50, y, 13, "1 1 1"); y -= 40; continue; }
            if (line.startsWith("## ")) { text(pdf, line.substring(3), 42, y, 12, NAVY); line(pdf, 42, y - 7, 553, y - 7, "0.78 0.85 0.85", 0.8f); y -= 25; continue; }
            if (line.startsWith("🎤 ")) { boxLine(pdf, line.substring(2), y, ORANGE); y -= 36; continue; }
            if (line.startsWith("💡 ")) { boxLine(pdf, line.substring(2), y, PALE); y -= 36; continue; }
            if (line.startsWith("⚠️ ")) { boxLine(pdf, line.substring(3), y, "0.98 0.92 0.82"); y -= 36; continue; }
            if (line.startsWith("🖱️ ")) { boxLine(pdf, line.substring(3), y, "0.94 0.94 0.98"); y -= 36; continue; }
            if (line.startsWith("Q: ")) { text(pdf, line.substring(3), 52, y, 9, BLUE); y -= 15; continue; }
            text(pdf, line, 48, y, line.startsWith("- ") || line.matches("[0-9]+\\..*") ? 9 : 10, "0.18 0.25 0.26");
            y -= 18;
            if (y < 55) break;
        }
        line(pdf, 42, 35, 553, 35, "0.78 0.85 0.85", 0.7f);
        text(pdf, "Sorriso Clinic • material acadêmico", 42, 21, 7, "0.35 0.42 0.43");
        return pdf.toString();
    }

    private static void boxLine(StringBuilder pdf, String value, float y, String color) { rect(pdf, 42, y - 22, 511, 30, color, true); text(pdf, value, 54, y - 3, 9, NAVY); }
    private static String strip(String line) { int separator = line.indexOf('|'); return separator >= 0 ? line.substring(separator + 1) : line; }
    private static void rect(StringBuilder pdf, float x, float y, float w, float h, String color, boolean fill) { pdf.append(color).append(fill ? " rg\n" : " RG\n").append(x).append(' ').append(y).append(' ').append(w).append(' ').append(h).append(" re ").append(fill ? "f" : "S").append('\n'); }
    private static void line(StringBuilder pdf, float x1, float y1, float x2, float y2, String color, float width) { pdf.append(color).append(" RG\n").append(width).append(" w\n").append(x1).append(' ').append(y1).append(" m ").append(x2).append(' ').append(y2).append(" l S\n"); }
    private static void text(StringBuilder pdf, String value, float x, float y, float size, String color) { pdf.append("BT\n/F1 ").append(size).append(" Tf\n").append(color).append(" rg\n").append(x).append(' ').append(y).append(" Td\n(").append(escape(value)).append(") Tj\nET\n"); }
    private static String escape(String value) { return value.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)"); }
    private static byte[] bytes(String value) { return value.getBytes(PDF_CHARSET); }
    private static void write(ByteArrayOutputStream output, String value) { output.writeBytes(bytes(value)); }

    private record Guide(String title, List<String> lines) { }

    private static Guide presenterOne() {
        return new Guide("APRESENTADORA 1", List.of(
                "# 1. Sua missão",
                "Você apresenta a ideia do sistema, Java, JavaFX, dashboard, pacientes e agenda.",
                "A sua parte mostra como a clínica organiza o atendimento antes da cobrança.",
                "🎤 O QUE FALAR: O Sorriso Clinic é um sistema acadêmico de gerenciamento de clínica odontológica.",
                "🖱️ O QUE MOSTRAR: Abra o programa pelo rodar.cmd e deixe a tela Visão geral aberta.",
                "",
                "# 2. Programação do zero",
                "## Java",
                "Java é a linguagem usada para escrever as regras do programa. É o texto que diz o que acontece.",
                "## Classe e objeto",
                "Analogia: uma classe é a planta de uma casa; o objeto é a casa construída usando aquela planta.",
                "Neste projeto, Main é uma classe. Cada Patient é um objeto com nome, CPF, telefone e status.",
                "## Método",
                "Um método é como um botão da máquina: ele executa uma tarefa. showPatients() mostra a tela de pacientes.",
                "## Variável",
                "Uma variável é uma caixinha com etiqueta. String name guarda um texto chamado name.",
                "## Lista",
                "Uma ObservableList é uma pasta de fichas que conversa com a interface e alimenta as tabelas.",
                "",
                "# 3. JavaFX e telas",
                "JavaFX é a biblioteca que cria a interface gráfica. Ela fornece botões, campos, tabelas e janelas.",
                "Stage é a janela do programa. Scene é o cenário dentro da janela. O shell é o layout principal.",
                "Button é um botão. Label é um texto. TextField é um campo de digitação. TableView é uma tabela visual.",
                "Um evento é uma ação do usuário. button.setOnAction(...) diz o que fazer quando o botão é clicado.",
                "CSS cuida da aparência. app.css define cores, espaçamentos, cartões e botões.",
                "🎤 O QUE FALAR: Java controla o funcionamento; CSS cuida do acabamento visual.",
                "",
                "# 4. Entrada e menu",
                "O programa começa no método start(Stage stage). Ele cria shell, cabeçalho, menu lateral e Scene.",
                "createSidebar() cria o menu. navButton() evita repetir a criação de cada botão de navegação.",
                "Não existe login nesta versão. Não diga que existe uma tela de login.",
                "🖱️ O QUE MOSTRAR: Clique em Visão geral, Pacientes e Agenda para mostrar a navegação.",
                "",
                "# 5. Dashboard",
                "showDashboard() calcula os indicadores e monta os cartões da tela inicial.",
                "Os cartões mostram consultas, receita prevista, receita recebida e valores em aberto.",
                "A lista appointments contém consultas da sessão. A lista payments alimenta os valores financeiros.",
                "🎤 O QUE FALAR: O dashboard é um resumo para a equipe entender rapidamente o dia da clínica.",
                "🖱️ O QUE MOSTRAR: Aponte os quatro cartões e depois a agenda de hoje.",
                "",
                "# 6. Pacientes",
                "showPatients() cria a busca e a TableView. A tabela tem nome, CPF, telefone, nascimento e status.",
                "patientColumn() é um pequeno helper que cria colunas sem repetir o mesmo código cinco vezes.",
                "A FilteredList filtra por nome, CPF ou telefone enquanto a pessoa digita.",
                "showPatientDialog(null) abre um novo cadastro. O diálogo verifica se o nome foi preenchido.",
                "Com duplo clique numa linha, showPatientDialog(row.getItem()) abre a edição daquele paciente.",
                "🎤 O QUE FALAR: A lista funciona como uma pasta de fichas e a tabela mostra essas fichas na tela.",
                "🖱️ O QUE MOSTRAR: Abra Pacientes, pesquise Ana, clique em Novo paciente e depois cancele.",
                "",
                "# 7. Agenda",
                "showAgenda() cria o DatePicker e mostra as consultas numa lista.",
                "showAppointmentDialog() exige paciente, procedimento e horário no formato HH:mm.",
                "LocalTime.parse() verifica se o horário é válido. Se não for, aparece uma mensagem amigável.",
                "A consulta guarda horário, paciente, procedimento, profissional e status.",
                "Nesta versão não existe um cadastro separado de dentistas; o profissional da consulta é um texto inicial.",
                "🎤 O QUE FALAR: A agenda conecta o paciente ao atendimento antes de chegar na parte financeira.",
                "🖱️ O QUE MOSTRAR: Abra Agenda, clique Nova consulta e mostre os campos, sem precisar salvar.",
                "",
                "# 8. Trechos para entender",
                "## if (name.getText().isBlank())",
                "Significa: se o nome estiver vazio, o programa mostra erro e não cria o paciente.",
                "## table.setItems(filtered)",
                "Coloca a lista filtrada dentro da TableView. Quando a busca muda, a tabela acompanha.",
                "## button.setOnAction(event -> action.run())",
                "Quando alguém clica, o método escolhido é executado. É como uma campainha que chama uma ação.",
                "",
                "# 9. Roteiro oral",
                "🎤 Fale: Aqui começa a parte de organização da clínica. Primeiro o sistema mostra um resumo do dia.",
                "🎤 Fale: Depois podemos cadastrar pacientes, pesquisar seus dados e editar um cadastro com duplo clique.",
                "🎤 Fale: A agenda registra o horário e o procedimento, preparando o caminho para a cobrança.",
                "",
                "# 10. Perguntas do professor",
                "Q: Por que JavaFX? A: Porque ele permite criar uma interface gráfica em Java sem usar navegador.",
                "Q: O que é TableView? A: É o componente que mostra dados em linhas e colunas, como uma planilha.",
                "Q: O que é ObservableList? A: É uma lista que trabalha melhor com componentes visuais do JavaFX.",
                "Q: Onde ficam os pacientes? A: Na ObservableList patients, em memória durante a execução.",
                "Q: O que acontece ao fechar o programa? A: Os dados desta versão são perdidos, pois não há banco ou JSON.",
                "Q: Como a pesquisa funciona? A: A FilteredList recebe um predicado baseado no texto digitado.",
                "Q: O que é Stage? A: A janela principal do programa.",
                "Q: O que é Scene? A: O conteúdo visual montado dentro da janela.",
                "Q: O que é CSS? A: O arquivo que define aparência, cores e espaçamentos.",
                "Q: Existe login? A: Não nesta versão; o programa abre direto no dashboard.",
                "Q: Existe cadastro de dentista? A: Não separado; o profissional aparece como dado da consulta.",
                "Q: O que é um método? A: Um bloco que executa uma tarefa com nome próprio.",
                "Q: O que é um objeto? A: Uma instância concreta criada a partir de uma classe.",
                "Q: Como validar horário? A: LocalTime.parse verifica o formato HH:mm.",
                "Q: O que acontece sem paciente? A: O diálogo de agenda mostra erro e não salva.",
                "Q: O que acontece sem nome? A: O cadastro não é criado e aparece uma mensagem.",
                "Q: Por que usar helpers? A: Para não repetir criação de botões, campos e colunas.",
                "Q: Existe banco? A: Não, os dados ficam em listas enquanto o programa está aberto.",
                "Q: O menu troca várias janelas? A: Ele limpa pageBody e monta o conteúdo da tela escolhida.",
                "Q: Por que não Swing? A: JavaFX foi escolhido para ter uma interface mais atual e CSS integrado.",
                "",
                "# 11. Mapa mental e cola final",
                "PACIENTE -> cadastro -> busca -> edição -> TableView",
                "AGENDA -> paciente -> horário -> procedimento -> status",
                "Main.start() -> sidebar -> dashboard -> pacientes -> agenda",
                "Antes de apresentar: abrir rodar.cmd, mostrar dashboard, pacientes e agenda.",
                "Lembrete: não inventar login, banco de dados ou cadastro de dentistas.",
                "",
                "# AGORA PASSE PARA A APRESENTADORA 2",
                "🎤 Frase de transição: Agora que mostramos como o atendimento é organizado, ela vai explicar como o sistema registra o valor, o pagamento e os documentos.",
                "",
                "# Glossário rápido",
                "Java: linguagem usada no código.",
                "JavaFX: biblioteca da interface gráfica.",
                "Classe: planta que define dados e ações.",
                "Objeto: ficha concreta criada a partir de uma classe.",
                "Método: tarefa com um nome.",
                "Variável: caixinha que guarda uma informação.",
                "Stage: janela.",
                "Scene: cenário dentro da janela.",
                "TableView: tabela visual.",
                "ObservableList: lista ligada à interface.",
                "Listener: código que percebe uma mudança, como texto digitado.",
                "CSS: aparência da aplicação."
        ));
    }

    private static Guide presenterTwo() {
        return new Guide("APRESENTADORA 2", List.of(
                "# 1. Sua missão",
                "Você apresenta procedimentos financeiros, pagamentos, nota simulada e recibo PDF.",
                "Também explica como as classes Payment, Invoice e ReceiptPdf dividem o trabalho.",
                "🎤 O QUE FALAR: A minha parte mostra como uma consulta pode virar cobrança e documento acadêmico.",
                "🖱️ O QUE MOSTRAR: Abra Financeiro e use um pagamento já existente para demonstrar.",
                "",
                "# 2. Como entender o código",
                "Payment é a classe que representa uma cobrança. Cada objeto Payment é uma ficha financeira.",
                "PaymentMethod é um enum: uma lista fechada de opções, como PIX, cartão, boleto, dinheiro e convênio.",
                "PaymentStatus registra Pendente, Parcial, Pago ou Cancelado.",
                "BigDecimal é usado nos valores porque dinheiro precisa de precisão e arredondamento controlado.",
                "Analogia: BigDecimal é como uma calculadora de caixa que não transforma R$ 0,10 em um número estranho.",
                "Invoice é a nota simulada ligada ao Payment. Um pagamento pode ter no máximo uma nota.",
                "ReceiptPdf é o gerador do arquivo PDF. Ele desenha cabeçalho, caixas, textos e rodapé.",
                "",
                "# 3. Financeiro",
                "showFinance() monta filtros, busca, TableView e botões de ação.",
                "A tabela tem paciente, procedimento, valor, pagamento, status, data e ações.",
                "FilteredList filtra por status e por paciente/procedimento sem criar outra lista manual.",
                "O dashboard usa a mesma lista payments. Por isso confirmar um pagamento altera os indicadores.",
                "🎤 O QUE FALAR: O financeiro não é uma tela solta; ele usa o mesmo pagamento que aparece no dashboard.",
                "🖱️ O QUE MOSTRAR: Clique Financeiro, filtre Pagos e depois volte para Todos.",
                "",
                "# 4. Nova cobrança",
                "showPaymentDialog() cria o formulário de paciente, procedimento, valor, desconto e forma.",
                "updatePaymentFields() mostra apenas os campos necessários para a forma selecionada.",
                "buildPayment() valida paciente, procedimento, forma e valores antes de criar o objeto Payment.",
                "parseMoney() aceita formatos como 100,50 e transforma o texto em BigDecimal.",
                "Desconto não pode ser negativo nem maior que o valor original. O total nunca fica abaixo de zero.",
                "🎤 O QUE FALAR: Primeiro validamos os dados; só depois criamos a cobrança e colocamos na lista.",
                "🖱️ O QUE MOSTRAR: Abra Nova cobrança, escolha um paciente e mostre a mudança dos campos.",
                "",
                "# 5. PIX, cartão, dinheiro e boleto",
                "PIX: updatePaymentFields mostra uma chave e um código fictícios. Não existe transferência real.",
                "Cartão: configureCard guarda apenas bandeira, últimos quatro dígitos e parcelas. Número completo não é pedido.",
                "Dinheiro: configureCash calcula valor recebido, troco e status Parcial ou Pago.",
                "Boleto: aparece um código demonstrativo e a confirmação é manual. Não existe banco conectado.",
                "Convênio: o percentual coberto é calculado como desconto e sobra a parte do paciente.",
                "⚠️ CUIDADO: Nunca diga que o PIX, cartão ou boleto são reais. São simulações acadêmicas.",
                "",
                "# 6. Status e regras",
                "confirm() transforma a cobrança em Pago e define amountReceived como o total.",
                "cancel() transforma o status em Cancelado.",
                "canIssueDocument() só retorna true quando o status é Pago.",
                "Um pagamento Pendente ou Cancelado não pode emitir nota.",
                "Ao cancelar um pagamento que já tem nota, a nota continua existindo e fica marcada como CANCELADA.",
                "🎤 O QUE FALAR: O sistema evita emitir documento de um pagamento que ainda não foi confirmado.",
                "",
                "# 7. Nota simulada",
                "issueInvoice() verifica o pagamento, evita duplicidade e cria Invoice quando permitido.",
                "showDocumentPreview() mostra o texto da nota e permite salvar o TXT ou gerar o recibo.",
                "Invoice cria números como NF-000001 e controle como SORRISO-2026-000001.",
                "A nota contém emitente fictício, paciente, serviço, valores, pagamento e aviso sem validade fiscal.",
                "🎤 O QUE FALAR: É uma demonstração de documento, não é NF-e e não conversa com prefeitura ou Receita.",
                "🖱️ O QUE MOSTRAR: Em um pagamento Pago, clique Nota e mostre o número sequencial.",
                "",
                "# 8. Recibo PDF redesenhado",
                "saveReceipt() abre o FileChooser com o nome RECIBO-PG-000001.pdf.",
                "ReceiptPdf.write() cria um PDF real usando objetos PDF e a fonte Helvetica com WinAnsiEncoding.",
                "O layout possui cabeçalho azul, logo com a letra S, número, data, paciente, CPF mascarado e atendimento.",
                "Também possui caixa financeira, total verde, selo de status, detalhes do pagamento, declaração, assinatura e rodapé.",
                "Acentos como Clínica, Pagamento, Código e Simulação são escritos com Windows-1252 para não quebrar.",
                "Depois de salvar, openReceiptDialog() oferece Abrir recibo usando o aplicativo padrão do sistema.",
                "🎤 O QUE FALAR: O PDF é gerado de verdade, não é screenshot nem HTML renomeado.",
                "🖱️ O QUE MOSTRAR: Clique Gerar recibo, escolha o caminho e clique Abrir recibo.",
                "",
                "# 9. Diferença entre nota e recibo",
                "Recibo: confirma que um valor foi recebido e tem dados do pagamento.",
                "Nota simulada: demonstra como um documento de serviço poderia ser registrado.",
                "Os dois são acadêmicos e não têm validade fiscal, assinatura digital ou integração externa.",
                "",
                "# 10. Trechos para entender",
                "## if (!payment.canIssueDocument())",
                "Se o pagamento não puder gerar documento, mostra erro e usa return para parar o método.",
                "## payment.configureCash(received)",
                "Envia o valor recebido para Payment. A classe calcula se ficou Pago ou Parcial e calcula troco.",
                "## payment.getFinalValue()",
                "Pega o valor original menos o desconto. O getter é uma porta simples para consultar um dado privado.",
                "## ReceiptPdf.write(file, payment)",
                "Envia o arquivo escolhido e o pagamento para o gerador montar o PDF com dados reais da cobrança.",
                "",
                "# 11. Perguntas do professor",
                "Q: O PIX é real? A: Não. Ele mostra código e chave fictícios para simular o fluxo.",
                "Q: O cartão armazena número completo? A: Não. Apenas bandeira e quatro últimos dígitos fictícios.",
                "Q: Como calcula troco? A: Valor recebido menos total, sem permitir troco negativo.",
                "Q: E se receber menos? A: O pagamento fica Parcial e não pode emitir nota.",
                "Q: Por que BigDecimal? A: Para trabalhar com dinheiro sem os erros comuns de double.",
                "Q: O que é Payment? A: A classe que representa uma cobrança.",
                "Q: O que é enum? A: Uma lista fixa de opções, usada para formas e status.",
                "Q: O que é Invoice? A: O objeto que representa a nota acadêmica simulada.",
                "Q: Pode emitir duas notas? A: Não. O pagamento guarda a nota existente e ela é reaberta.",
                "Q: Nota cancelada é apagada? A: Não. Continua registrada com status CANCELADA.",
                "Q: A nota é fiscal? A: Não. Não existe integração fiscal e o próprio documento avisa isso.",
                "Q: Como o PDF é criado? A: ReceiptPdf escreve a estrutura PDF, textos, cores e caixas.",
                "Q: É imagem em PDF? A: Não. É um arquivo PDF real com conteúdo textual e vetorial simples.",
                "Q: Onde salva o recibo? A: No local escolhido no FileChooser.",
                "Q: O que acontece se cancelar? A: A cobrança vira Cancelado e a nota existente é marcada cancelada.",
                "Q: Como funciona convênio? A: Percentual coberto é convertido em desconto e mostra a parte restante.",
                "Q: Existe banco de dados? A: Não, os dados ficam em memória durante a sessão.",
                "Q: Por que usar classes separadas? A: Para Payment, Invoice e PDF não ficarem todos misturados no Main.",
                "Q: O que é FileChooser? A: A janela que permite escolher nome e local do arquivo.",
                "Q: O que é status Pago? A: A regra que libera emissão de nota e recibo.",
                "",
                "# 12. Perguntas surpresa",
                "Q: E se digitar valor negativo? A: buildPayment rejeita valores inválidos e mostra uma mensagem.",
                "Q: E se não selecionar paciente? A: A cobrança não é criada.",
                "Q: E se fechar o programa? A: Como não há persistência, os dados da sessão são perdidos.",
                "Q: O PDF tem validade? A: Não, o rodapé informa que é uma simulação acadêmica.",
                "Q: Há login? A: Não nesta versão. O programa começa no dashboard.",
                "",
                "# 13. Cola de cinco minutos",
                "1. Financeiro -> mostrar tabela e filtros.",
                "2. Nova cobrança -> paciente, procedimento, valor e forma.",
                "3. Confirmar -> status Pago e receita recebida.",
                "4. Nota -> documento TXT simulado, sem validade.",
                "5. Gerar recibo -> PDF visual, Abrir recibo.",
                "6. Repetir: pagamento real não existe; documentos são acadêmicos.",
                "",
                "# 14. Glossário rápido",
                "BigDecimal: tipo usado para valores monetários.",
                "Payment: cobrança com valor, desconto, forma e status.",
                "Invoice: nota de serviço simulada.",
                "PDF: formato de documento que mantém layout e impressão.",
                "FileChooser: janela para escolher onde salvar.",
                "FilteredList: lista que mostra apenas itens que combinam com o filtro.",
                "Getter: método que consulta um dado do objeto.",
                "Enum: lista fixa de opções.",
                "Validação: verificação antes de aceitar os dados.",
                "Recibo: confirmação de recebimento, não é nota fiscal."
        ));
    }
}
