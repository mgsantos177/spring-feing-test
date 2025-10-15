# 🤖 Integração com IA - Guia Completo

Este documento explica como o sistema bancário foi preparado para integração com assistentes de IA usando Spring AI.

## 📋 Visão Geral

O sistema agora possui uma camada de abstração (`BankingTools`) que permite que modelos de linguagem (como GPT-4) executem operações bancárias através de comandos em linguagem natural.

## 🎯 Conceito: Function Calling / Tool Use

A integração usa o conceito de **Function Calling** (também chamado de Tool Use), onde:

1. O usuário faz uma solicitação em linguagem natural
2. A IA identifica qual ferramenta (tool) deve ser usada
3. A IA extrai os parâmetros necessários da conversa
4. O sistema executa a operação bancária
5. A IA formata o resultado para o usuário

```
Usuário: "Qual é o meu saldo?"
    ↓
IA identifica: consultarSaldo()
    ↓
IA extrai parâmetros: accountNumber, branchCode
    ↓
Sistema executa: accountService.getGeneralBalance()
    ↓
IA responde: "Seu saldo atual é R$ 10.000,00"
```

## 🛠️ BankingTools - Ferramentas Disponíveis

### 1️⃣ Consultas de Saldo

#### `consultarSaldo(accountNumber, branchCode)`
```java
@Description("Consulta o saldo GERAL disponível na conta bancária do cliente. " +
        "Retorna o valor total disponível para uso.")
public String consultarSaldo(String accountNumber, String branchCode)
```

**Exemplo de uso pela IA:**
- "Qual é o meu saldo?"
- "Quanto tenho na conta?"
- "Consulte meu saldo atual"

**Retorno:**
```
Saldo disponível: BRL 10000.00
```

#### `consultarSaldoNumerico(accountNumber, branchCode)`
```java
@Description("Consulta apenas o valor numérico do saldo GERAL da conta, sem formatação. " +
        "Útil quando a IA precisa do valor para cálculos ou comparações.")
public BigDecimal consultarSaldoNumerico(String accountNumber, String branchCode)
```

**Exemplo de uso pela IA:**
- Para fazer cálculos internos
- Para comparações (ex: "Tenho saldo suficiente para pagar R$ 500?")

**Retorno:** `BigDecimal` (valor numérico puro)

### 2️⃣ Consultas de Boletos DDA

#### `consultarBoletosDDA(accountNumber, branchCode)`
```java
@Description("Consulta os boletos registrados no DDA (Débito Direto Autorizado) do cliente. " +
        "Retorna uma lista dos boletos disponíveis com valor, vencimento e beneficiário.")
public String consultarBoletosDDA(String accountNumber, String branchCode)
```

**Exemplo de uso pela IA:**
- "Quais boletos tenho para pagar?"
- "Mostre meus boletos do DDA"
- "Liste as contas a pagar"

**Retorno:**
```
Encontrados 3 boleto(s) no DDA:

1. Boleto ID: BOL001
   Beneficiário: Companhia de Energia
   Valor: R$ 150.00
   Vencimento: 2025-10-20
   Status: PENDING
   Código de Barras: 34191234567890...

2. Boleto ID: BOL002
   ...
```

#### `consultarBoletosDDAPendentes(accountNumber, branchCode)`
```java
@Description("Consulta apenas os boletos DDA que estão PENDENTES de pagamento. " +
        "Filtra apenas boletos com status PENDING.")
public String consultarBoletosDDAPendentes(String accountNumber, String branchCode)
```

**Exemplo de uso pela IA:**
- "Quais boletos estão pendentes?"
- "Mostre apenas os boletos que preciso pagar"

### 3️⃣ Detalhes da Conta

#### `consultarDetalhesdaConta(accountNumber, branchCode)`
```java
@Description("Consulta os detalhes completos da conta bancária incluindo titular, tipo de conta, " +
        "todos os tipos de saldo (GERAL, DISPONÍVEL, BLOQUEADO, RESERVADO) e status da conta.")
public String consultarDetalhesdaConta(String accountNumber, String branchCode)
```

**Exemplo de uso pela IA:**
- "Mostre os detalhes da minha conta"
- "Quais são minhas informações bancárias?"

**Retorno:**
```
DETALHES DA CONTA
================

Titular: João Silva
Conta: 12345-6
Agência: 0001
Tipo: CHECKING
Status: ACTIVE

SALDOS:
  GENERAL: BRL 10000.00
  AVAILABLE: BRL 8500.00
  BLOCKED: BRL 1000.00
  RESERVED: BRL 500.00
```

### 4️⃣ Verificações

#### `verificarSaldoParaBoletos(accountNumber, branchCode)`
```java
@Description("Verifica se a conta bancária tem saldo suficiente para pagar todos os boletos DDA pendentes. " +
        "Compara o saldo GERAL com o valor total dos boletos pendentes.")
public String verificarSaldoParaBoletos(String accountNumber, String branchCode)
```

**Exemplo de uso pela IA:**
- "Tenho saldo para pagar todos os boletos?"
- "Posso pagar todas as contas?"
- "Meu saldo é suficiente?"

**Retorno (suficiente):**
```
✓ Saldo SUFICIENTE para pagar todos os boletos!
Saldo atual: R$ 10000.00
Total de boletos: R$ 450.00
Saldo restante após pagamentos: R$ 9550.00
```

**Retorno (insuficiente):**
```
✗ Saldo INSUFICIENTE para pagar todos os boletos.
Saldo atual: R$ 300.00
Total de boletos: R$ 450.00
Faltam: R$ 150.00
```

### 5️⃣ Pagamento de Boleto

#### `pagarBoleto(linhaDigitavel, accountNumber, branchCode, cardId, senhaTransacional)`
```java
@Description("Paga um boleto bancário usando o código de barras (linha digitável) e valida com a senha transacional. " +
        "Retorna o ID do pagamento e status se bem-sucedido.")
public String pagarBoleto(...)
```

**Exemplo de uso pela IA:**
- "Pague o boleto 34191234567890..."
- "Efetue o pagamento do boleto com senha 1234"

**Fluxo executado:**
1. Valida código de barras
2. Valida senha transacional
3. Cria pagamento com Idempotency-Key

**Retorno (sucesso):**
```
Pagamento realizado com sucesso!
ID do Pagamento: payment-123
Status: COMPLETED
Valor: R$ 150.00
Código de Autenticação: AUTH-456
```

**Retorno (erro):**
```
Erro ao pagar boleto: Senha inválida. Tentativas restantes: 2
```

### 6️⃣ Pagamento Pix via Chave

#### `pagarPixComChave(chavePix, tipoChave, valor, accountNumber, branchCode, cardId, senhaTransacional)`
```java
@Description("Realiza um pagamento Pix para uma chave (CPF, CNPJ, email, telefone ou chave aleatória). " +
        "Valida a chave no DICT, verifica a senha e processa o pagamento em tempo real.")
public String pagarPixComChave(...)
```

**Tipos de chave suportados:**
- `CPF` - CPF de 11 dígitos
- `CNPJ` - CNPJ de 14 dígitos
- `EMAIL` - Endereço de email
- `PHONE` - Telefone com DDD
- `EVP` - Chave aleatória (UUID)

**Exemplo de uso pela IA:**
- "Envie R$ 100 via Pix para o CPF 123.456.789-00"
- "Pague R$ 50 para o email joao@exemplo.com"
- "Faça um Pix de R$ 200 para o telefone (11) 98765-4321"

**Fluxo executado:**
1. Valida chave Pix no DICT
2. Valida senha transacional
3. Executa Pix com Idempotency-Key

**Retorno (sucesso):**
```
Pix enviado com sucesso!
ID do Pagamento: pix-789
End-to-End ID: E12345678202501011030aBcDeFgHiJkL
Status: COMPLETED
Valor: R$ 100.00
Chave do destinatário: 12345678900
```

### 7️⃣ Pagamento Pix via Copia e Cola

#### `pagarPixCopiaCola(codigoCopiaCola, accountNumber, branchCode, cardId, senhaTransacional)`
```java
@Description("Realiza um pagamento Pix usando um código Copia e Cola (QR Code Pix). " +
        "O código já contém todas as informações do pagamento.")
public String pagarPixCopiaCola(...)
```

**Exemplo de uso pela IA:**
- "Pague este Pix Copia e Cola: 00020126580014br.gov.bcb.pix..."
- "Faça o pagamento deste QR Code"

**Fluxo executado:**
1. Decodifica código Copia e Cola
2. Valida senha transacional
3. Executa Pix

## 🔧 Implementação Técnica

### Anotação @Tool

Cada método público é anotado com `@Tool` do Spring AI que descreve:
- O que o método faz
- Quando deve ser usado
- Quais parâmetros são necessários
- O que retorna

```java
@Tool(description = "Consulta o saldo GERAL disponível na conta bancária do cliente. " +
        "Retorna o valor total disponível para uso. " +
        "Parâmetros: accountNumber (número da conta), branchCode (código da agência)")
public String consultarSaldo(String accountNumber, String branchCode) {
    // implementação
}
```

**⚠️ Importante**: A anotação `@Tool` está disponível através da dependência `spring-ai-starter-mcp-server`. O projeto usa Spring AI 1.0.0-SNAPSHOT que inclui suporte completo para @Tool e MCP (Model Context Protocol).

### Tratamento de Erros

Todos os métodos tratam exceções e retornam mensagens amigáveis:

```java
try {
    // operação bancária
    return "Sucesso: ...";
} catch (Exception e) {
    log.error("Erro: {}", e.getMessage(), e);
    return "Erro ao realizar operação: " + e.getMessage();
}
```

### Logs para Auditoria

Todas as operações são logadas:

```java
log.info("IA solicitou consulta de saldo para conta: {} - {}", accountNumber, branchCode);
log.info("Saldo consultado com sucesso: {} {}", amount, currency);
```

## 🚀 Como Usar

### 1. Configurar Spring AI

Adicione a API Key da OpenAI no `application.yml`:

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      chat:
        options:
          model: gpt-4-turbo-preview
          temperature: 0.7
```

Ou via variável de ambiente:
```bash
export OPENAI_API_KEY=sk-your-api-key-here
```

### 2. Criar um Controller de Chat

```java
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIBankingController {
    
    private final ChatClient chatClient;
    private final BankingTools bankingTools;
    
    @PostMapping("/chat")
    public String chat(@RequestBody ChatRequest request) {
        return chatClient.prompt()
            .user(request.message())
            .tools(bankingTools)  // ← Ferramentas bancárias
            .call()
            .content();
    }
}
```

### 3. Interagir via API

```bash
curl -X POST http://localhost:8080/api/ai/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "Qual é o meu saldo?",
    "accountNumber": "12345-6",
    "branchCode": "0001"
  }'
```

## 📊 Fluxo Completo de uma Requisição

```
┌─────────────────────────────────────────────────────────┐
│  1. Usuário envia mensagem                              │
│     "Qual é o meu saldo?"                               │
└─────────────────┬───────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────────────────┐
│  2. Controller recebe e encaminha para ChatClient       │
└─────────────────┬───────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────────────────┐
│  3. ChatClient envia para OpenAI (GPT-4)                │
│     Contexto: "Usuário pergunta sobre saldo"            │
│     Tools disponíveis: [bankingTools]                   │
└─────────────────┬───────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────────────────┐
│  4. GPT-4 decide chamar ferramenta                      │
│     Function: consultarSaldo                            │
│     Parâmetros: {                                       │
│       accountNumber: "12345-6",                         │
│       branchCode: "0001"                                │
│     }                                                   │
└─────────────────┬───────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────────────────┐
│  5. Spring AI chama BankingTools.consultarSaldo()       │
└─────────────────┬───────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────────────────┐
│  6. BankingTools chama AccountService                   │
└─────────────────┬───────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────────────────┐
│  7. AccountClient busca dados (com mTLS + Bearer Token) │
└─────────────────┬───────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────────────────┐
│  8. Retorna resultado                                   │
│     "Saldo disponível: BRL 10000.00"                    │
└─────────────────┬───────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────────────────┐
│  9. GPT-4 formata resposta amigável                     │
│     "Seu saldo atual é de R$ 10.000,00"                │
└─────────────────┬───────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────────────────┐
│  10. Usuário recebe resposta                            │
└─────────────────────────────────────────────────────────┘
```

## 💡 Exemplos de Conversas

### Exemplo 1: Consulta de Saldo

```
Usuário: Quanto tenho na conta?

IA: Seu saldo atual é de R$ 10.000,00.
```

### Exemplo 2: Listar Boletos

```
Usuário: Quais boletos tenho para pagar?

IA: Você tem 2 boletos pendentes:

1. Companhia de Energia - R$ 150,00
   Vencimento: 20/10/2025
   
2. Operadora de Telefone - R$ 89,90
   Vencimento: 25/10/2025

Total: R$ 239,90
```

### Exemplo 3: Verificar Saldo

```
Usuário: Tenho saldo suficiente para pagar todos os boletos?

IA: Sim! Você tem saldo suficiente. 
Saldo atual: R$ 10.000,00
Total de boletos: R$ 239,90
Sobrará: R$ 9.760,10 após os pagamentos.
```

### Exemplo 4: Pagamento de Boleto

```
Usuário: Pague o boleto da Companhia de Energia, senha 1234

IA: Para pagar o boleto, preciso do código de barras completo. 
Você pode me fornecer?

Usuário: 34191234567890123456789012345678901234567890

IA: Pagamento realizado com sucesso!
ID do Pagamento: payment-123
Valor: R$ 150,00
Status: Concluído
Código de Autenticação: AUTH-456
```

### Exemplo 5: Pix

```
Usuário: Envie R$ 100 via Pix para o CPF 123.456.789-00, senha 1234

IA: Pix enviado com sucesso!
Destinatário: João Silva
Valor: R$ 100,00
End-to-End ID: E12345678202501011030aBcDeFgHiJkL
Status: Concluído
```

## 🔒 Segurança

### Validações Automáticas

Todos os pagamentos passam por validação de senha antes de serem executados:

```java
// No BankingTools.pagarBoleto()
boletoService.pagarBoleto(...) // ← Internamente valida senha
```

### Logs de Auditoria

Todas as operações via IA são logadas:

```
INFO  BankingTools - IA solicitou consulta de saldo para conta: 12345-6 - 0001
INFO  BankingTools - Saldo consultado com sucesso: 10000.00 BRL
INFO  BankingTools - IA solicitou pagamento de boleto para conta: 12345-6 - 0001
INFO  BoletoService - Pagamento de boleto concluído com sucesso. Payment ID: payment-123
```

### Proteções Implementadas

- ✅ Validação de senha obrigatória
- ✅ Bloqueio após 3 tentativas incorretas
- ✅ Idempotency-Key em pagamentos
- ✅ Logs completos para auditoria
- ✅ Tratamento de exceções

## 📈 Estatísticas

| Métrica | Valor |
|---------|-------|
| **Ferramentas Criadas** | 9 métodos |
| **Consultas** | 6 métodos |
| **Pagamentos** | 3 métodos |
| **Linhas de Código** | ~500 |
| **Documentação** | Completa com @Description |
| **Tratamento de Erros** | 100% |
| **Logs** | Todas as operações |

## 🎉 Conclusão

A camada `BankingTools` transforma o sistema bancário em um assistente inteligente que pode:

- ✅ Entender linguagem natural
- ✅ Executar operações bancárias complexas
- ✅ Validar segurança automaticamente
- ✅ Fornecer respostas amigáveis
- ✅ Manter auditoria completa

**O futuro é conversacional! 🤖💬**

