package br.com.sorrisoclinic;

import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.awt.Desktop;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public class Main extends Application {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(Locale.of("pt", "BR"));

    private final ObservableList<Patient> patients = FXCollections.observableArrayList(
            new Patient("Ana Beatriz Souza", "123.456.789-00", "(11) 99845-2210", "ana.souza@email.com", "03/04/1992", "Ativo"),
            new Patient("Carlos Eduardo Lima", "234.567.890-11", "(11) 99122-7834", "carlos.lima@email.com", "18/09/1985", "Ativo"),
            new Patient("Marina Costa Alves", "345.678.901-22", "(11) 98711-4502", "marina.alves@email.com", "27/01/1978", "Em tratamento"),
            new Patient("Rafael Mendes", "456.789.012-33", "(11) 98410-9921", "rafael.mendes@email.com", "12/11/1990", "Ativo")
    );
    private final ObservableList<Appointment> appointments = FXCollections.observableArrayList(
            new Appointment("09:00", "Ana Beatriz Souza", "Avaliação clínica", "Dra. Camila Rocha", "Confirmada"),
            new Appointment("10:30", "Carlos Eduardo Lima", "Restauração", "Dr. Pedro Nunes", "Confirmada"),
            new Appointment("14:00", "Marina Costa Alves", "Limpeza e prevenção", "Dra. Camila Rocha", "Aguardando"),
            new Appointment("16:30", "Rafael Mendes", "Clareamento", "Dr. Pedro Nunes", "Confirmada")
    );
    private final ObservableList<Payment> payments = FXCollections.observableArrayList();
    private final ObservableList<Invoice> invoices = FXCollections.observableArrayList();
    private BorderPane shell;
    private Label pageTitle;
    private VBox pageBody;

    @Override
    public void start(Stage stage) {
        seedPayments();
        shell = new BorderPane();
        shell.setLeft(createSidebar());
        pageTitle = new Label();
        pageTitle.getStyleClass().add("page-title");
        VBox header = new VBox(pageTitle);
        header.getStyleClass().add("content");
        pageBody = new VBox(22);
        pageBody.getStyleClass().add("content");
        shell.setCenter(new VBox(header, pageBody));
        showDashboard();

        Scene scene = new Scene(shell, 1180, 760);
        scene.getStylesheets().add(getClass().getResource("app.css").toExternalForm());
        stage.setTitle("Sorriso Clinic | Gestão odontológica");
        stage.setMinWidth(980);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.show();
    }

    private void seedPayments() {
        Payment first = new Payment("Ana Beatriz Souza", "123.456.789-00", "Avaliação clínica", money("180"), money("0"), PaymentMethod.PIX, "Pagamento da consulta", "");
        first.confirm();
        Payment second = new Payment("Carlos Eduardo Lima", "234.567.890-11", "Restauração", money("640"), money("40"), PaymentMethod.CREDIT_CARD, "6 parcelas", "");
        second.configureCard("Visa", "1234", 6);
        second.confirm();
        payments.addAll(first, second, new Payment("Marina Costa Alves", "345.678.901-22", "Limpeza e prevenção", money("220"), money("0"), PaymentMethod.BOLETO, "Aguardando vencimento", ""));
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(18);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(220);
        Label brand = new Label("Sorriso Clinic");
        brand.getStyleClass().add("brand");
        Label subtitle = new Label("GESTÃO ODONTOLÓGICA");
        subtitle.getStyleClass().add("brand-subtitle");
        VBox nav = new VBox(6,
                navButton("⌂   Visão geral", this::showDashboard),
                navButton("♙   Pacientes", this::showPatients),
                navButton("▣   Agenda", this::showAgenda),
                navButton("▤   Financeiro", this::showFinance),
                navButton("▧   Documentos", this::showDocuments));
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Label footer = new Label("v2.0  •  Ambiente local");
        footer.getStyleClass().add("sidebar-footer");
        sidebar.getChildren().addAll(new VBox(3, brand, subtitle), new Separator(), nav, spacer, footer);
        return sidebar;
    }

    private Button navButton(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("nav-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> action.run());
        return button;
    }

    private void setPage(String title) {
        pageTitle.setText(title);
        pageBody.getChildren().clear();
    }

    private void showDashboard() {
        setPage("Visão geral");
        Label subtitle = subtitle("Resumo da clínica e dos pagamentos desta sessão.");
        BigDecimal expected = payments.stream().filter(p -> p.getStatus() != PaymentStatus.CANCELED).map(Payment::getFinalValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal received = payments.stream().filter(p -> p.getStatus() == PaymentStatus.PAID).map(Payment::getFinalValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pending = expected.subtract(received).max(BigDecimal.ZERO);
        HBox metrics = new HBox(14,
                metric("Consultas hoje", String.format("%02d", appointments.size()), "agenda cadastrada"),
                metric("Receita prevista", formatMoney(expected), "pagamentos ativos"),
                metric("Receita recebida", formatMoney(received), "pagamentos confirmados"),
                metric("Em aberto", formatMoney(pending), invoices.size() + " nota(s) emitida(s)"));
        metrics.getChildren().forEach(node -> HBox.setHgrow(node, Priority.ALWAYS));

        VBox today = card();
        HBox heading = new HBox(sectionTitle("Agenda de hoje"), grow(), secondaryButton("Ver agenda", this::showAgenda));
        today.getChildren().add(heading);
        appointments.forEach(appointment -> today.getChildren().add(appointmentRow(appointment)));

        HBox lower = new HBox(14, patientsCard(), quickActions());
        lower.getChildren().forEach(node -> HBox.setHgrow(node, Priority.ALWAYS));
        pageBody.getChildren().addAll(subtitle, metrics, today, lower);
    }

    private VBox metric(String label, String value, String detail) {
        VBox box = card();
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("metric-value");
        Label detailLabel = new Label(detail);
        detailLabel.getStyleClass().add("metric-accent");
        box.getChildren().addAll(label(label), valueLabel, detailLabel);
        return box;
    }

    private VBox patientsCard() {
        VBox box = card();
        box.getChildren().add(sectionTitle("Pacientes recentes"));
        patients.stream().limit(3).forEach(patient -> {
            Label name = new Label(patient.name);
            name.getStyleClass().add("item-title");
            box.getChildren().add(new VBox(3, name, muted(patient.phone)));
        });
        box.getChildren().add(secondaryButton("Gerenciar pacientes", this::showPatients));
        return box;
    }

    private VBox quickActions() {
        VBox box = card();
        box.getChildren().add(sectionTitle("Ações rápidas"));
        box.getChildren().add(primaryButton("+  Novo paciente", () -> showPatientDialog(null)));
        box.getChildren().add(secondaryButton("+  Nova cobrança", this::showPaymentDialog));
        return box;
    }

    private HBox appointmentRow(Appointment item) {
        Label time = new Label(item.time);
        time.getStyleClass().add("time-label");
        Label patient = new Label(item.patient);
        patient.getStyleClass().add("item-title");
        Label detail = muted(item.procedure + "  •  " + item.professional);
        Label status = statusLabel(item.status, item.status.equals("Confirmada") ? "status-paid" : "status-pending");
        HBox row = new HBox(16, time, new VBox(3, patient, detail), grow(), status);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(9, 0, 9, 0));
        return row;
    }

    private void showPatients() {
        setPage("Pacientes");
        TextField search = new TextField();
        search.setPromptText("Buscar por nome, CPF ou telefone...");
        Button add = primaryButton("+  Novo paciente", () -> showPatientDialog(null));
        HBox toolbar = new HBox(12, search, grow(), add);
        HBox.setHgrow(search, Priority.ALWAYS);
        TableView<Patient> table = new TableView<>(patients);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Nenhum paciente encontrado."));
        table.getColumns().addAll(List.of(
                patientColumn("Nome", p -> p.name),
                patientColumn("CPF", p -> p.cpf),
                patientColumn("Telefone", p -> p.phone),
                patientColumn("Nascimento", p -> p.birth),
            patientColumn("Status", p -> p.status)));
        FilteredList<Patient> filtered = new FilteredList<>(patients, patient -> true);
        search.textProperty().addListener((observable, oldValue, value) -> {
            String term = value.trim().toLowerCase();
            filtered.setPredicate(patient -> term.isEmpty() || patient.name.toLowerCase().contains(term) || patient.cpf.contains(term) || patient.phone.contains(term));
        });
        table.setItems(filtered);
        table.setRowFactory(view -> {
            TableRow<Patient> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) showPatientDialog(row.getItem());
            });
            return row;
        });
        VBox.setVgrow(table, Priority.ALWAYS);
        pageBody.getChildren().addAll(toolbar, table, subtitle("Duplo clique em um paciente para editar o cadastro."));
    }

    private TableColumn<Patient, String> patientColumn(String title, Function<Patient, String> value) {
        TableColumn<Patient, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new SimpleStringProperty(value.apply(data.getValue())));
        return column;
    }

    private void showAgenda() {
        setPage("Agenda");
        DatePicker date = new DatePicker(LocalDate.now());
        Button add = primaryButton("+  Nova consulta", this::showAppointmentDialog);
        HBox toolbar = new HBox(12, new Label("Exibindo consultas de"), date, grow(), add);
        VBox list = card();
        Label empty = new Label("Nenhuma consulta nesta data.");
        list.getChildren().addAll(appointments.isEmpty() ? List.of(empty) : appointments.stream().map(this::appointmentRow).toList());
        pageBody.getChildren().addAll(toolbar, list);
    }

    private void showFinance() {
        setPage("Financeiro");
        Label subtitle = subtitle("Cobranças, pagamentos e documentos simulados da clínica.");
        ComboBox<String> filter = new ComboBox<>(FXCollections.observableArrayList("Todos", "Pagos", "Pendentes", "Parciais", "Cancelados"));
        filter.setValue("Todos");
        TextField search = new TextField();
        search.setPromptText("Buscar paciente ou procedimento...");
        Button add = primaryButton("+  Nova cobrança", this::showPaymentDialog);
        HBox toolbar = new HBox(12, filter, search, grow(), add);
        HBox.setHgrow(search, Priority.ALWAYS);

        FilteredList<Payment> filtered = new FilteredList<>(payments, payment -> true);
        Runnable updateFilter = () -> {
            String term = search.getText().trim().toLowerCase();
            String selected = filter.getValue();
            filtered.setPredicate(payment -> (selected.equals("Todos") || payment.getStatus().toString().equals(selected)) && (term.isEmpty() || payment.getPatientName().toLowerCase().contains(term) || payment.getProcedure().toLowerCase().contains(term)));
        };
        search.textProperty().addListener((observable, old, value) -> updateFilter.run());
        filter.valueProperty().addListener((observable, old, value) -> updateFilter.run());

        TableView<Payment> table = new TableView<>(filtered);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Nenhum pagamento encontrado."));
        table.getColumns().addAll(List.of(
                paymentColumn("Paciente", Payment::getPatientName),
                paymentColumn("Procedimento", Payment::getProcedure),
                paymentColumn("Valor", payment -> formatMoney(payment.getFinalValue())),
                paymentColumn("Pagamento", payment -> payment.getMethod().toString()),
                paymentColumn("Status", payment -> payment.getStatus().toString()),
            paymentColumn("Data", payment -> payment.getDate().format(DATE_FORMAT))));
        TableColumn<Payment, Void> actions = new TableColumn<>("Ações");
        actions.setCellFactory(column -> new TableCell<>() {
            private final Button confirm = smallButton("Confirmar", this::confirmPayment);
            private final Button cancel = smallButton("Cancelar", this::cancelPayment);
            private final Button note = smallButton("Nota", this::issueInvoice);
            private final Button receipt = smallButton("Recibo", this::issueReceipt);
            private final HBox buttons = new HBox(4, confirm, cancel, note, receipt);
            { buttons.setAlignment(Pos.CENTER_LEFT); }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : buttons);
                if (!empty) {
                    Payment payment = getTableView().getItems().get(getIndex());
                    confirm.setDisable(payment.getStatus() == PaymentStatus.PAID || payment.getStatus() == PaymentStatus.CANCELED);
                    cancel.setDisable(payment.getStatus() == PaymentStatus.CANCELED);
                    note.setDisable(!payment.canIssueDocument());
                    receipt.setDisable(!payment.canIssueDocument());
                }
            }
            private Payment selected() { return getTableView().getItems().get(getIndex()); }
            private void confirmPayment() { Payment payment = selected(); payment.confirm(); showFinance(); }
            private void cancelPayment() { Payment payment = selected(); payment.cancel(); if (payment.getInvoice() != null) payment.getInvoice().cancel(); showFinance(); }
            private void issueInvoice() { Main.this.issueInvoice(selected()); }
            private void issueReceipt() { saveReceipt(selected()); }
        });
        actions.setPrefWidth(285);
        table.getColumns().add(actions);
        VBox.setVgrow(table, Priority.ALWAYS);
        pageBody.getChildren().addAll(subtitle, toolbar, table);
    }

    private TableColumn<Payment, String> paymentColumn(String title, Function<Payment, String> value) {
        TableColumn<Payment, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new SimpleStringProperty(value.apply(data.getValue())));
        return column;
    }

    private void showDocuments() {
        setPage("Documentos simulados");
        TextField search = new TextField();
        search.setPromptText("Buscar por número ou paciente...");
        VBox list = card();
        FilteredList<Invoice> filtered = new FilteredList<>(invoices, invoice -> true);
        search.textProperty().addListener((observable, old, value) -> {
            String term = value.trim().toLowerCase();
            filtered.setPredicate(invoice -> term.isEmpty() || invoice.getNumber().toLowerCase().contains(term) || invoice.getPayment().getPatientName().toLowerCase().contains(term));
            renderInvoices(list, filtered);
        });
        renderInvoices(list, filtered);
        VBox.setVgrow(list, Priority.ALWAYS);
        pageBody.getChildren().addAll(subtitle("Notas de serviço e recibos acadêmicos, sem validade fiscal."), search, list);
    }

    private void renderInvoices(VBox list, List<Invoice> source) {
        list.getChildren().clear();
        if (source.isEmpty()) {
            list.getChildren().add(new Label("Nenhuma nota simulada emitida."));
            return;
        }
        source.forEach(invoice -> {
            Payment payment = invoice.getPayment();
            Label title = new Label(invoice.getNumber() + "  •  " + payment.getPatientName());
            title.getStyleClass().add("item-title");
            Label detail = muted(payment.getProcedure() + "  •  " + formatMoney(payment.getFinalValue()) + "  •  " + payment.getMethod());
            Button open = secondaryButton("Visualizar", () -> showDocumentPreview(invoice));
            Button save = secondaryButton("Salvar nota", () -> saveInvoice(invoice));
            Button receipt = secondaryButton("Recibo", () -> saveReceipt(payment));
            HBox row = new HBox(12, new VBox(3, title, detail), grow(), open, save, receipt);
            row.setAlignment(Pos.CENTER_LEFT);
            list.getChildren().add(row);
        });
    }

    private void showPatientDialog(Patient patient) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(patient == null ? "Novo paciente" : "Editar paciente");
        GridPane grid = formGrid();
        TextField name = field(patient == null ? "" : patient.name, "Nome completo");
        TextField cpf = field(patient == null ? "" : patient.cpf, "CPF");
        TextField phone = field(patient == null ? "" : patient.phone, "Telefone");
        TextField email = field(patient == null ? "" : patient.email, "E-mail");
        TextField birth = field(patient == null ? "" : patient.birth, "dd/mm/aaaa");
        grid.addRow(0, new Label("Nome"), name);
        grid.addRow(1, new Label("CPF"), cpf);
        grid.addRow(2, new Label("Telefone"), phone);
        grid.addRow(3, new Label("E-mail"), email);
        grid.addRow(4, new Label("Nascimento"), birth);
        dialog.getDialogPane().setContent(grid);
        ButtonType save = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        dialog.setResultConverter(button -> {
            if (button != save) return button;
            if (name.getText().isBlank()) {
                showError("Informe o nome do paciente.");
                return null;
            }
            if (patient == null) patients.add(new Patient(name.getText(), cpf.getText(), phone.getText(), email.getText(), birth.getText(), "Ativo"));
            else patient.update(name.getText(), cpf.getText(), phone.getText(), email.getText(), birth.getText());
            return button;
        });
        dialog.showAndWait();
        if ("Pacientes".equals(pageTitle.getText())) showPatients();
    }

    private void showAppointmentDialog() {
        if (patients.isEmpty()) {
            showError("Cadastre um paciente antes de agendar.");
            return;
        }
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Nova consulta");
        GridPane grid = formGrid();
        ComboBox<String> patient = new ComboBox<>(FXCollections.observableArrayList(patients.stream().map(p -> p.name).toList()));
        patient.setPromptText("Selecione o paciente");
        TextField time = field("09:00", "HH:mm");
        TextField procedure = field("", "Procedimento");
        grid.addRow(0, new Label("Paciente"), patient);
        grid.addRow(1, new Label("Horário"), time);
        grid.addRow(2, new Label("Procedimento"), procedure);
        dialog.getDialogPane().setContent(grid);
        ButtonType save = new ButtonType("Agendar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        dialog.setResultConverter(button -> {
            if (button != save) return button;
            if (patient.getValue() == null || procedure.getText().isBlank()) {
                showError("Selecione o paciente e informe o procedimento.");
                return null;
            }
            try {
                LocalTime.parse(time.getText(), TIME_FORMAT);
            } catch (RuntimeException exception) {
                showError("Informe um horário válido, como 09:30.");
                return null;
            }
            appointments.add(new Appointment(time.getText(), patient.getValue(), procedure.getText(), "Dra. Camila Rocha", "Aguardando"));
            return button;
        });
        dialog.showAndWait();
        if ("Agenda".equals(pageTitle.getText())) showAgenda();
    }

    private void showPaymentDialog() {
        if (patients.isEmpty()) {
            showError("Cadastre um paciente antes de criar uma cobrança.");
            return;
        }
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Nova cobrança");
        GridPane grid = formGrid();
        ComboBox<String> patient = new ComboBox<>(FXCollections.observableArrayList(patients.stream().map(p -> p.name).toList()));
        patient.setPromptText("Selecione o paciente");
        TextField procedure = field("", "Procedimento ou atendimento");
        TextField original = field("", "Ex.: 250,00");
        TextField discount = field("0", "Desconto em reais");
        ComboBox<PaymentMethod> method = new ComboBox<>(FXCollections.observableArrayList(PaymentMethod.values()));
        method.setPromptText("Forma de pagamento");
        TextField received = field("", "Valor recebido");
        TextField brand = field("Visa", "Bandeira");
        TextField lastFour = field("1234", "Últimos quatro dígitos fictícios");
        ComboBox<Integer> installments = new ComboBox<>(FXCollections.observableArrayList(1, 2, 3, 4, 5, 6));
        installments.setValue(1);
        TextField insurance = field("", "Nome do convênio");
        TextField coverage = field("70", "Percentual coberto");
        Label detail = muted("Escolha uma forma de pagamento para ver as opções.");
        Button simulate = secondaryButton("Simular pagamento", () -> detail.setText("Pagamento simulado pronto para confirmação."));
        simulate.setVisible(false);
        simulate.setManaged(false);
        grid.addRow(0, new Label("Paciente"), patient);
        grid.addRow(1, new Label("Procedimento"), procedure);
        grid.addRow(2, new Label("Valor original"), original);
        grid.addRow(3, new Label("Desconto"), discount);
        grid.addRow(4, new Label("Forma"), method);
        grid.addRow(5, new Label("Detalhes"), detail);
        grid.addRow(6, new Label("Opções"), new VBox(8, received, brand, lastFour, installments, insurance, coverage, simulate));
        dialog.getDialogPane().setContent(grid);
        updatePaymentFields(method.getValue(), received, brand, lastFour, installments, insurance, coverage, simulate, detail);
        method.valueProperty().addListener((observable, old, value) -> updatePaymentFields(value, received, brand, lastFour, installments, insurance, coverage, simulate, detail));
        installments.valueProperty().addListener((observable, old, value) -> updateCardDetail(original, installments, detail));
        original.textProperty().addListener((observable, old, value) -> updateCardDetail(original, installments, detail));
        original.textProperty().addListener((observable, old, value) -> updateCoverageDiscount(method.getValue(), original, coverage, discount));
        coverage.textProperty().addListener((observable, old, value) -> updateCoverageDiscount(method.getValue(), original, coverage, discount));

        ButtonType create = new ButtonType("Criar cobrança", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(create, ButtonType.CANCEL);
        dialog.setResultConverter(button -> {
            if (button != create) return button;
            Payment payment = buildPayment(patient.getValue(), procedure.getText(), original.getText(), discount.getText(), method.getValue(), received.getText(), brand.getText(), lastFour.getText(), installments.getValue(), insurance.getText());
            if (payment != null) payments.add(payment);
            return payment == null ? null : button;
        });
        dialog.showAndWait();
        if ("Financeiro".equals(pageTitle.getText())) showFinance();
        if ("Visão geral".equals(pageTitle.getText())) showDashboard();
    }

    private void updatePaymentFields(PaymentMethod method, TextField received, TextField brand, TextField lastFour, ComboBox<Integer> installments, TextField insurance, TextField coverage, Button simulate, Label detail) {
        boolean cash = method == PaymentMethod.CASH;
        boolean card = method == PaymentMethod.CREDIT_CARD || method == PaymentMethod.DEBIT_CARD;
        boolean insuranceMode = method == PaymentMethod.INSURANCE;
        received.setVisible(cash); received.setManaged(cash);
        brand.setVisible(card); brand.setManaged(card);
        lastFour.setVisible(card); lastFour.setManaged(card);
        installments.setVisible(method == PaymentMethod.CREDIT_CARD); installments.setManaged(method == PaymentMethod.CREDIT_CARD);
        insurance.setVisible(insuranceMode); insurance.setManaged(insuranceMode);
        coverage.setVisible(insuranceMode); coverage.setManaged(insuranceMode);
        simulate.setVisible(method == PaymentMethod.PIX || method == PaymentMethod.BOLETO); simulate.setManaged(simulate.isVisible());
        if (method == PaymentMethod.PIX) detail.setText("PIX fictício: pagamentos@sorrisoclinic.exemplo  •  PIX-SORRISO-000123");
        else if (method == PaymentMethod.BOLETO) detail.setText("Boleto fictício: linha 00190.00009 01234.567890 12345.678901");
        else if (method == PaymentMethod.CASH) detail.setText("Valor recebido menor que o total cria um pagamento parcial.");
        else if (method == PaymentMethod.CREDIT_CARD) detail.setText("Cartão simulado. Não informe dados reais.");
        else if (method == PaymentMethod.DEBIT_CARD) detail.setText("Cartão simulado. Não informe dados reais.");
        else if (method == PaymentMethod.INSURANCE) detail.setText("A parte coberta será calculada como desconto.");
        else detail.setText("Escolha uma forma de pagamento.");
    }

    private void updateCoverageDiscount(PaymentMethod method, TextField original, TextField coverage, TextField discount) {
        if (method != PaymentMethod.INSURANCE) return;
        try {
            BigDecimal value = parseMoney(original.getText());
            BigDecimal percent = new BigDecimal(coverage.getText().replace(',', '.')).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            discount.setText(formatInput(value.multiply(percent)));
        } catch (RuntimeException ignored) {
            discount.setText("0");
        }
    }

    private void updateCardDetail(TextField original, ComboBox<Integer> installments, Label detail) {
        if (installments.getValue() == null || original.getText().isBlank()) return;
        try {
            BigDecimal value = parseMoney(original.getText());
            BigDecimal installment = value.divide(BigDecimal.valueOf(installments.getValue()), 2, RoundingMode.HALF_UP);
            detail.setText(installments.getValue() + "x de " + formatMoney(installment) + "  •  cartão simulado");
        } catch (IllegalArgumentException exception) {
            detail.setText("Informe um valor válido para calcular as parcelas.");
        }
    }

    private Payment buildPayment(String patientName, String procedure, String originalText, String discountText, PaymentMethod method, String receivedText, String brand, String lastFour, int installments, String insurance) {
        if (patientName == null) { showError("Selecione um paciente."); return null; }
        if (procedure.isBlank()) { showError("Informe o procedimento."); return null; }
        if (method == null) { showError("Escolha uma forma de pagamento."); return null; }
        try {
            BigDecimal original = parseMoney(originalText);
            BigDecimal discount = parseMoney(discountText);
            if (original.compareTo(BigDecimal.ZERO) <= 0 || discount.compareTo(BigDecimal.ZERO) < 0 || discount.compareTo(original) > 0) {
                showError("Informe valores válidos. O desconto não pode deixar o total negativo.");
                return null;
            }
            Patient selected = patients.stream().filter(p -> p.name.equals(patientName)).findFirst().orElse(null);
            Payment payment = new Payment(patientName, selected == null ? "" : selected.cpf, procedure, original, discount, method, "Cobrança criada na recepção", insurance);
            if (method == PaymentMethod.CASH && !receivedText.isBlank()) {
                BigDecimal received = parseMoney(receivedText);
                if (received.compareTo(BigDecimal.ZERO) < 0) {
                    showError("O valor recebido não pode ser negativo.");
                    return null;
                }
                payment.configureCash(received);
            }
            if (method == PaymentMethod.CREDIT_CARD || method == PaymentMethod.DEBIT_CARD) payment.configureCard(brand, lastFour, installments);
            return payment;
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
            return null;
        }
    }

    private void issueInvoice(Payment payment) {
        if (!payment.canIssueDocument()) {
            showError("Só é possível emitir uma nota para pagamento pago.");
            return;
        }
        if (payment.getInvoice() != null) {
            showInfo("Já existe uma nota para este pagamento. A nota " + payment.getInvoice().getNumber() + " será exibida.");
            showDocumentPreview(payment.getInvoice());
            return;
        }
        Invoice invoice = new Invoice(payment);
        payment.setInvoice(invoice);
        invoices.add(invoice);
        showDocumentPreview(invoice);
    }

    private void showDocumentPreview(Invoice invoice) {
        TextArea text = new TextArea(invoice.toText());
        text.setEditable(false);
        text.setWrapText(false);
        text.setPrefSize(650, 520);
        ButtonType save = new ButtonType("Salvar nota", ButtonBar.ButtonData.OK_DONE);
        ButtonType receipt = new ButtonType("Gerar recibo", ButtonBar.ButtonData.OTHER);
        Alert preview = new Alert(Alert.AlertType.INFORMATION);
        preview.setTitle(invoice.getNumber());
        preview.setHeaderText(invoice.isCanceled() ? "Nota simulada cancelada" : "Nota de serviço simulada");
        preview.getDialogPane().setContent(text);
        preview.getButtonTypes().setAll(save, receipt, ButtonType.CLOSE);
        preview.showAndWait().ifPresent(button -> {
            if (button == save) saveInvoice(invoice);
            if (button == receipt) saveReceipt(invoice.getPayment());
        });
    }

    private void saveInvoice(Invoice invoice) {
        saveText(invoice.getNumber() + ".txt", invoice.toText(), "Salvar nota simulada");
    }

    private void saveReceipt(Payment payment) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Salvar recibo acadêmico em PDF");
        chooser.setInitialFileName("RECIBO-" + payment.getCode() + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF", "*.pdf"));
        File file = chooser.showSaveDialog(shell.getScene().getWindow());
        if (file == null) return;
        try {
            ReceiptPdf.write(file, payment);
            openReceiptDialog(file);
        } catch (IOException exception) {
            showError("Não foi possível salvar o recibo PDF: " + exception.getMessage());
        }
    }

    private void openReceiptDialog(File file) {
        ButtonType open = new ButtonType("Abrir recibo");
        Alert alert = new Alert(Alert.AlertType.INFORMATION, "Recibo PDF salvo em " + file.getName() + ".", open, ButtonType.CLOSE);
        alert.setTitle("Recibo gerado");
        alert.setHeaderText("Documento pronto");
        alert.showAndWait().ifPresent(button -> {
            if (button == open && Desktop.isDesktopSupported()) {
                try {
                    Desktop.getDesktop().open(file);
                } catch (IOException exception) {
                    showError("Não foi possível abrir o recibo: " + exception.getMessage());
                }
            }
        });
    }

    private void saveText(String defaultName, String content, String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.setInitialFileName(defaultName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Arquivo de texto", "*.txt"));
        File file = chooser.showSaveDialog(shell.getScene().getWindow());
        if (file == null) return;
        try {
            Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);
            showInfo("Documento salvo em " + file.getName() + ".");
        } catch (IOException exception) {
            showError("Não foi possível salvar o documento: " + exception.getMessage());
        }
    }

    private BigDecimal parseMoney(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Informe um valor válido.");
        String normalized = value.trim().replace("R$", "").replace(".", "").replace(',', '.').trim();
        try { return new BigDecimal(normalized).setScale(2, RoundingMode.HALF_UP); }
        catch (NumberFormatException exception) { throw new IllegalArgumentException("Informe um valor válido, como 100,50."); }
    }

    private static BigDecimal money(String value) { return new BigDecimal(value).setScale(2, RoundingMode.HALF_UP); }
    private String formatMoney(BigDecimal value) { return CURRENCY.format(value); }
    private String formatInput(BigDecimal value) { return value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ','); }
    private GridPane formGrid() { GridPane grid = new GridPane(); grid.setHgap(12); grid.setVgap(12); grid.setPadding(new Insets(10)); return grid; }
    private TextField field(String value, String prompt) { TextField field = new TextField(value); field.setPromptText(prompt); field.setPrefWidth(280); return field; }
    private VBox card() { VBox box = new VBox(12); box.getStyleClass().add("card"); return box; }
    private Label label(String text) { Label label = new Label(text); label.getStyleClass().add("metric-label"); return label; }
    private Label subtitle(String text) { Label label = new Label(text); label.getStyleClass().add("page-subtitle"); return label; }
    private Label sectionTitle(String text) { Label label = new Label(text); label.getStyleClass().add("section-title"); return label; }
    private Label muted(String text) { Label label = new Label(text); label.getStyleClass().add("muted"); return label; }
    private Label statusLabel(String text, String style) { Label label = new Label(text); label.getStyleClass().add(style); return label; }
    private Region grow() { Region region = new Region(); HBox.setHgrow(region, Priority.ALWAYS); return region; }
    private Button primaryButton(String text, Runnable action) { return styledButton(text, action, "primary-button"); }
    private Button secondaryButton(String text, Runnable action) { return styledButton(text, action, "secondary-button"); }
    private Button smallButton(String text, Runnable action) { Button button = secondaryButton(text, action); button.setStyle("-fx-font-size: 11px; -fx-padding: 5px 7px;"); return button; }
    private Button styledButton(String text, Runnable action, String style) { Button button = new Button(text); button.getStyleClass().add(style); button.setOnAction(event -> action.run()); return button; }
    private void showError(String message) { Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK); alert.setTitle("Verifique os dados"); alert.setHeaderText(null); alert.showAndWait(); }
    private void showInfo(String message) { Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK); alert.setTitle("Sorriso Clinic"); alert.setHeaderText(null); alert.showAndWait(); }

    private static class Patient {
        private String name;
        private String cpf;
        private String phone;
        private String email;
        private String birth;
        private String status;
        Patient(String name, String cpf, String phone, String email, String birth, String status) { this.name = name; this.cpf = cpf; this.phone = phone; this.email = email; this.birth = birth; this.status = status; }
        void update(String name, String cpf, String phone, String email, String birth) { this.name = name; this.cpf = cpf; this.phone = phone; this.email = email; this.birth = birth; }
    }

    private record Appointment(String time, String patient, String procedure, String professional, String status) {}

    public static void main(String[] args) { launch(args); }
}
