# Sorriso Clinic

Sistema de gerenciamento de clinica odontologica desenvolvido em Java 21 e JavaFX.

## Executar

No Windows, execute `rodar.cmd`. O script usa os jars JavaFX 17.0.19 do cache Maven local em `%USERPROFILE%\\.m2`. Se os jars ainda nao estiverem nesse cache, instale o JavaFX SDK/Maven e ajuste `FX_HOME` no script.

```cmd
rodar.cmd
```

A aplicacao funciona sem banco externo nesta versao: os dados de pacientes, agenda e financeiro ficam em memoria durante a sessao.

## Funcionalidades

- Dashboard com consultas do dia, pacientes ativos e receita prevista.
- Cadastro, busca, edicao e exclusao de pacientes.
- Agenda com filtro por data e criacao de novos agendamentos.
- Registro de procedimentos e valores no prontuario.
- Visao financeira com receitas previstas e recebidas.

## Estrutura

- `src\br\com\sorrisoclinic\Main.java`: ponto de entrada e telas JavaFX.
- `src\br\com\sorrisoclinic\Payment.java`: cobrança e regras de pagamento.
- `src\br\com\sorrisoclinic\Invoice.java`: nota de serviço simulada.
- `src\br\com\sorrisoclinic\ReceiptPdf.java`: recibo visual em PDF.
- `src\br\com\sorrisoclinic\PresentationPdf.java`: gerador dos dois guias de apresentação.
- `src\br\com\sorrisoclinic\PaymentMethod.java` e `PaymentStatus.java`: opções e estados do pagamento.
- `src\br\com\sorrisoclinic\app.css`: identidade visual da aplicacao.
- `rodar.cmd`: compilacao e execucao local.

## Pagamentos

A tela Financeiro permite criar cobranças associadas a um paciente e procedimento usando PIX, dinheiro, cartão de crédito, cartão de débito, boleto ou convênio. O sistema calcula desconto, cobertura de convênio, troco, pagamento parcial e parcelas de cartão, mantendo os valores em `BigDecimal`.

Pagamentos podem ficar como `Pendente`, `Parcial`, `Pago` ou `Cancelado`. O dashboard calcula receita prevista, recebida e em aberto a partir da mesma lista de pagamentos.

## Documentos

Depois de confirmar um pagamento, é possível emitir uma nota de serviço simulada, visualizar novamente, salvar em `.txt` e gerar um recibo acadêmico visual em `.pdf`. O recibo tem cabeçalho da clínica, paciente, atendimento, resumo financeiro, forma de pagamento, declaração, assinatura e rodapé acadêmico. Depois de salvar, o sistema oferece abrir o arquivo no aplicativo padrão. Cada pagamento só recebe uma nota; uma nota de pagamento cancelado fica marcada como `CANCELADA`.

## Material de apresentação

O projeto também gera dois guias completos, separados por responsabilidade:

- `APRESENTADORA_1_SORRISO_CLINIC.pdf`: projeto, Java, JavaFX, dashboard, pacientes e agenda.
- `APRESENTADORA_2_SORRISO_CLINIC.pdf`: financeiro, pagamentos, nota simulada e recibo PDF.

Para recriar os guias após mudanças no código, compile o projeto e execute `java -cp out br.com.sorrisoclinic.PresentationPdf`.

PIX, cartões, boleto e emissão fiscal são simulações desenvolvidas exclusivamente para fins acadêmicos. O sistema não processa pagamentos reais e não emite documentos fiscais com validade legal. CNPJ, endereço, chave PIX, códigos e linhas digitáveis exibidos são fictícios.
