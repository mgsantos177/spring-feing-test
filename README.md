# Doc Chatbank - Spring Boot 3 com OpenFeign e mTLS

Este projeto é uma aplicação Spring Boot 3 com Java 21 que demonstra a configuração de um cliente OpenFeign com suporte a mTLS (Mutual TLS Authentication).

## 🚀 Tecnologias

- **Java 21**
- **Spring Boot 3.2.0**
- **Spring Cloud OpenFeign**
- **Spring AI 1.0.0-SNAPSHOT** (com MCP Server)
- **Maven**
- **Lombok**

## 📦 Estrutura do Projeto

```
com.chatbank/
├── client/          # Interfaces Feign Client (AuthClient, AccountClient)
├── config/          # Configurações da aplicação (incluindo mTLS)
├── controller/      # Controllers REST
├── dto/             # Data Transfer Objects (Records e Classes)
├── service/         # Camada de serviço (AuthService, AccountService)
└── exception/       # Exceções customizadas e handlers
```

## 🔐 Autenticação e mTLS

Este projeto implementa dois níveis de segurança:

1. **mTLS (Mutual TLS)**: Autenticação baseada em certificados para estabelecer conexões seguras
2. **Token-based Authentication**: Sistema de autenticação com tokens Bearer e cache automático

### Fluxo de Autenticação

```
1. Aplicação inicia
2. Primeira requisição a uma API externa
3. FeignAuthInterceptor intercepta a requisição
4. AuthService verifica se há token válido em cache
5. Se não há token ou está expirado:
   → AuthClient obtém novo token via mTLS
   → Token é armazenado em cache
6. Token é adicionado ao header Authorization
7. Requisição é enviada com mTLS + Bearer Token
```

### Configuração de Autenticação

Configure as credenciais no `application.yml`:

```yaml
api:
  auth:
    url: https://auth.exemplo.com
    client-id: seu-client-id
    client-secret: seu-client-secret
```

**💡 Recomendação**: Em produção, use variáveis de ambiente:
```bash
export AUTH_CLIENT_ID=seu-client-id-real
export AUTH_CLIENT_SECRET=seu-client-secret-real
```

## 🔐 Configuração mTLS

A classe `MtlsFeignClientConfig` contém a configuração completa para estabelecer conexões mTLS usando OpenFeign.

### Pré-requisitos para mTLS

1. **Keystore (.p12 ou .jks)**: Contém o certificado e chave privada do cliente
2. **Truststore (.jks)**: Contém os certificados das CAs confiáveis

### Passos para configurar certificados

1. Coloque seus arquivos `keystore.p12` e `truststore.jks` em `src/main/resources/`
2. Configure as senhas no `application.yml`:

```yaml
mtls:
  keystore:
    path: classpath:keystore.p12
    password: sua-senha-aqui
    type: PKCS12
  truststore:
    path: classpath:truststore.jks
    password: sua-senha-aqui
    type: JKS
```

### Exemplo de uso do Feign Client com mTLS

```java
@FeignClient(
    name = "exemplo-api",
    url = "${api.exemplo.url}",
    configuration = MtlsFeignClientConfig.class
)
public interface ExemploClient {
    @GetMapping("/endpoint")
    ResponseEntity<String> chamarEndpoint();
}
```

## 🛠️ Como executar

### Compilar o projeto

```bash
mvn clean install
```

### Executar a aplicação

```bash
mvn spring-boot:run
```

Ou após compilar:

```bash
java -jar target/doc-chatbank-0.0.1-SNAPSHOT.jar
```

A aplicação estará disponível em: `http://localhost:8080`

## 🌐 Endpoints REST Disponíveis

### Contas e Saldos

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/accounts/{accountNumber}/{branchCode}` | Detalhes completos da conta |
| GET | `/api/accounts/{accountNumber}/{branchCode}/balance/general` | Saldo GENERAL |
| GET | `/api/accounts/{accountNumber}/{branchCode}/balance/general/amount` | Valor do saldo GENERAL |
| GET | `/api/accounts/{accountNumber}/{branchCode}/balance/sufficient` | Verifica saldo suficiente |

### Boletos DDA

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/accounts/boletos` | Todos os boletos DDA |
| GET | `/api/accounts/boletos/pending` | Boletos pendentes |
| GET | `/api/accounts/boletos/pending/total` | Valor total dos boletos pendentes |

### Exemplos de Uso

```bash
# Consultar detalhes da conta
curl http://localhost:8080/api/accounts/12345-6/0001

# Consultar saldo GENERAL
curl http://localhost:8080/api/accounts/12345-6/0001/balance/general

# Consultar boletos DDA pendentes
curl http://localhost:8080/api/accounts/boletos/pending

# Verificar se tem saldo suficiente
curl http://localhost:8080/api/accounts/12345-6/0001/balance/sufficient
```

## 💳 Fluxos de Pagamento Implementados

### Pagamento de Boleto (Fluxo Orquestrado)

O `BoletoService` orquestra um fluxo completo em 3 etapas:

1. **Validação do Código de Barras** → Verifica validade e obtém dados do boleto
2. **Validação da Senha Transacional** → Garante autorização do usuário
3. **Criação do Pagamento** → Processa o pagamento com Idempotency-Key

```java
// Exemplo de uso do BoletoService
CreateBoletoPaymentResponse resultado = boletoService.pagarBoleto(
    "34191234567890123456789012345678901234567890", // código de barras
    "12345-6",      // conta
    "0001",         // agência
    "card-123",     // ID do cartão
    "1234",         // senha
    "Pagamento de conta de luz"  // descrição
);
```

### Pagamento Pix (Fluxo Orquestrado)

O `PixService` oferece dois fluxos completos:

#### Pix via Chave
1. **Validação da Chave Pix** → Verifica existência no DICT
2. **Validação da Senha** → Autorização do usuário  
3. **Execução do Pix** → Envia pagamento em tempo real

```java
// Exemplo de uso do PixService com chave
CreatePixPaymentResponse resultado = pixService.pagarPix(
    "12345678900",  // chave Pix (CPF)
    "CPF",          // tipo da chave
    new BigDecimal("100.00"),  // valor
    "12345-6",      // conta
    "0001",         // agência
    "card-123",     // ID do cartão
    "1234",         // senha
    "Pagamento para João"  // descrição
);
```

#### Pix via Copia e Cola (QR Code)
1. **Decodificação do Código** → Extrai dados do QR Code
2. **Validação da Senha** → Autorização do usuário
3. **Execução do Pix** → Envia pagamento com dados extraídos

```java
// Exemplo de uso com Copia e Cola
CreatePixPaymentResponse resultado = pixService.pagarPixCopiaCola(
    "00020126580014br.gov.bcb.pix...",  // código Pix Copia e Cola
    "12345-6",      // conta
    "0001",         // agência
    "card-123",     // ID do cartão
    "1234"          // senha
);
```

### Recursos de Segurança

- ✅ **Idempotency-Key**: Previne duplicação de pagamentos em caso de retry
- ✅ **Validação de Senha**: Obrigatória antes de qualquer pagamento
- ✅ **Bloqueio Automático**: Após 3 tentativas incorretas de senha
- ✅ **Logs Detalhados**: Todas as etapas são logadas para auditoria

## 🤖 Integração com IA (Spring AI)

Este projeto inclui uma camada de abstração para integração com assistentes de IA, permitindo que um modelo de linguagem (como GPT-4) execute operações bancárias através de linguagem natural.

### BankingTools - Ferramentas para IA

A classe `BankingTools` fornece métodos anotados com `@Tool` (Spring AI) que podem ser chamados por um assistente de IA:

**⚠️ Nota sobre versões**: A anotação `@Tool` está disponível através do `spring-ai-starter-mcp-server`. O projeto usa Spring AI 1.0.0-SNAPSHOT com suporte completo a @Tool.

#### Consultas
- `consultarSaldo()` - Consulta o saldo GERAL da conta
- `consultarSaldoNumerico()` - Retorna valor numérico para cálculos
- `consultarBoletosDDA()` - Lista boletos registrados no DDA
- `consultarBoletosDDAPendentes()` - Filtra apenas boletos pendentes
- `consultarDetalhesdaConta()` - Detalhes completos da conta
- `verificarSaldoParaBoletos()` - Verifica suficiência de saldo

#### Pagamentos
- `pagarBoleto()` - Paga boleto com validação completa
- `pagarPixComChave()` - Pix usando chave (CPF, email, telefone)
- `pagarPixCopiaCola()` - Pix usando QR Code

### Exemplo de Uso com IA

```java
@RestController
@RequestMapping("/api/ai")
public class AIBankingController {
    
    private final ChatClient chatClient;
    private final BankingTools bankingTools;
    
    @PostMapping("/chat")
    public String chat(@RequestBody String userMessage) {
        return chatClient.prompt()
            .user(userMessage)
            .tools(bankingTools)  // ← Injeta as ferramentas bancárias
            .call()
            .content();
    }
}
```

### Configuração

Configure sua chave da OpenAI no `application.yml` ou via variável de ambiente:

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
```

Ou via variável de ambiente:
```bash
export OPENAI_API_KEY=sk-your-api-key-here
```

### Exemplos de Comandos para IA

O usuário pode interagir usando linguagem natural:

- "Qual é o meu saldo?"
- "Mostre meus boletos pendentes"
- "Pague o boleto de código 34191234567890..."
- "Envie R$ 100 via Pix para o CPF 123.456.789-00"
- "Tenho saldo suficiente para pagar todos os boletos?"

A IA traduz essas solicitações em chamadas aos métodos do `BankingTools` automaticamente! 🎉

## 🏗️ Arquitetura

### Componentes Principais

#### DTOs (Data Transfer Objects)
- **Autenticação**: `AuthRequest`, `TokenResponse`
- **Contas**: `AccountDetailsRequest`, `AccountDetailsResponse`
- **Saldos**: `CurrentBalance`, `BalanceType` (enum)
- **Boletos DDA**: `BoletoDDA`
- **Pagamento de Boletos**: `ValidateBarcodeRequest/Response`, `CreateBoletoPaymentRequest/Response`
- **Pagamento Pix**: `ValidatePixKeyRequest/Response`, `DecodePixRequest/Response`, `CreatePixPaymentRequest/Response`
- **Segurança**: `ValidatePinRequest/Response`
- **Status**: `PaymentStatusResponse`
- **Exemplos**: `ExemploRequestDTO`, `ExemploResponseDTO`

#### Clients (Feign)
- `AuthClient`: Cliente para obter tokens de autenticação
- `AccountClient`: Cliente para operações de contas e boletos DDA
- `PaymentClient`: Cliente para pagamentos (boletos e Pix)
- `ExemploApiClient`: Exemplo de cliente de API externa

#### Services
- `AuthService`: Gerencia autenticação e cache de tokens
- `AccountService`: Operações de conta, saldos e boletos DDA
- `BoletoService`: Orquestra pagamentos de boletos (validação + senha + pagamento)
- `PixService`: Orquestra pagamentos Pix (chave/copia-cola + senha + pagamento)
- `BankingTools`: 🤖 Camada de abstração para integração com IA (Spring AI)
- `ExemploService`: Exemplo de serviço que consome APIs

#### Controllers
- `AccountController`: Endpoints REST para contas, saldos e boletos

#### Config
- `MtlsFeignClientConfig`: Configuração mTLS para Feign Clients
- `FeignAuthInterceptor`: Interceptor que adiciona tokens automaticamente
- `FeignConfig`: Configurações adicionais do Feign

#### Exception
- `ApiException`: Exceção customizada para erros de API
- `GlobalExceptionHandler`: Handler global incluindo tratamento de `FeignException`

## 📝 Notas Importantes

### Segurança
- Certifique-se de que o servidor remoto também está configurado para aceitar mTLS
- Os certificados devem ser válidos e não expirados
- As senhas dos keystores devem ser armazenadas de forma segura (ex: usando variáveis de ambiente ou cofres de segredos)
- Nunca faça commit de credenciais ou certificados no repositório

### Performance
- O `AuthService` implementa cache de tokens para evitar chamadas desnecessárias
- Para ambientes de produção, considere usar Apache HttpClient5 em vez do cliente padrão do Feign
- Em ambientes com múltiplas instâncias, considere usar Redis para cache distribuído de tokens

### Interceptor
- O `FeignAuthInterceptor` é aplicado automaticamente a todos os Feign Clients
- Para evitar aplicação circular no `AuthClient`, adicione verificação no interceptor ou configure-o seletivamente

## 📚 Dependências Adicionais Opcionais

Para melhor performance e recursos avançados, você pode adicionar:

### Apache HttpClient 5
```xml
<dependency>
    <groupId>io.github.openfeign</groupId>
    <artifactId>feign-hc5</artifactId>
</dependency>
```

### OkHttp
```xml
<dependency>
    <groupId>io.github.openfeign</groupId>
    <artifactId>feign-okhttp</artifactId>
</dependency>
```

## 📖 Documentação Adicional

Este projeto inclui documentação detalhada em arquivos separados:

- **[QUICKSTART.md](QUICKSTART.md)**: 🚀 Guia de início rápido (5 minutos)
- **[ESTRUTURA.md](ESTRUTURA.md)**: Estrutura completa do projeto
- **[CERTIFICADOS.md](CERTIFICADOS.md)**: Guia completo para gerar certificados mTLS
- **[AUTENTICACAO.md](AUTENTICACAO.md)**: Documentação detalhada do sistema de autenticação
- **[FLUXOS_PAGAMENTO.md](FLUXOS_PAGAMENTO.md)**: Documentação dos fluxos de pagamento (Boleto e Pix)
- **[INTEGRACAO_IA.md](INTEGRACAO_IA.md)**: 🤖 Guia completo de integração com IA (Spring AI)
- **[MCP_SERVER.md](MCP_SERVER.md)**: 🔌 Documentação do MCP Server e protocolo MCP
- **[SPRING_AI_ALTERNATIVAS.md](SPRING_AI_ALTERNATIVAS.md)**: Alternativas de implementação
- **[EXEMPLO_USO.md](EXEMPLO_USO.md)**: Exemplos práticos de uso do sistema completo

## 📄 Licença

Este projeto é um exemplo educacional.

