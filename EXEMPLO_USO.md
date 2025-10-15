# Exemplo de Uso do Sistema de Autenticação

Este documento mostra exemplos práticos de como usar o sistema de autenticação com mTLS e cache de tokens.

## 📋 Cenário

Vamos criar um cliente Feign para uma API bancária que:
1. Requer autenticação via mTLS (certificados)
2. Requer um Bearer token em cada requisição
3. O token é obtido através do `AuthClient` e gerenciado automaticamente

## 🔧 Passo 1: Criar o DTO

```java
package com.chatbank.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContaBancariaDTO {
    private String numeroConta;
    private String agencia;
    private String titular;
    private BigDecimal saldo;
}
```

## 🔧 Passo 2: Criar o Feign Client

```java
package com.chatbank.client;

import com.chatbank.config.MtlsFeignClientConfig;
import com.chatbank.dto.ContaBancariaDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Cliente Feign para API Bancária.
 * 
 * IMPORTANTE: Este cliente usa:
 * - mTLS para conexão segura (via MtlsFeignClientConfig)
 * - Bearer token automático (via FeignAuthInterceptor - aplicado globalmente)
 * 
 * O token é obtido e gerenciado automaticamente, você não precisa
 * se preocupar com autenticação ao chamar os métodos deste cliente.
 */
@FeignClient(
    name = "banco-api-client",
    url = "${api.banco.url}",
    configuration = MtlsFeignClientConfig.class
)
public interface BancoApiClient {

    /**
     * Busca informações de uma conta bancária.
     * 
     * Esta requisição será automaticamente enriquecida com:
     * - Certificado cliente (mTLS)
     * - Header Authorization: Bearer <token>
     * 
     * @param numeroConta Número da conta
     * @return Dados da conta bancária
     */
    @GetMapping("/api/v1/contas/{numeroConta}")
    ContaBancariaDTO buscarConta(@PathVariable("numeroConta") String numeroConta);
}
```

## 🔧 Passo 3: Criar o Service

```java
package com.chatbank.service;

import com.chatbank.client.BancoApiClient;
import com.chatbank.dto.ContaBancariaDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Serviço para operações bancárias.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContaBancariaService {

    private final BancoApiClient bancoApiClient;

    /**
     * Busca informações de uma conta bancária.
     * 
     * NOTA: Você não precisa se preocupar com autenticação aqui.
     * O FeignAuthInterceptor adiciona automaticamente o token.
     * O AuthService gerencia o cache do token.
     * 
     * @param numeroConta Número da conta
     * @return Dados da conta bancária
     */
    public ContaBancariaDTO buscarConta(String numeroConta) {
        log.info("Buscando conta bancária: {}", numeroConta);
        
        try {
            // Simples assim! A autenticação é transparente.
            ContaBancariaDTO conta = bancoApiClient.buscarConta(numeroConta);
            
            log.info("Conta encontrada: {}", conta.getNumeroConta());
            return conta;
            
        } catch (Exception e) {
            log.error("Erro ao buscar conta: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao buscar conta bancária", e);
        }
    }
}
```

## 🔧 Passo 4: Criar o Controller

```java
package com.chatbank.controller;

import com.chatbank.dto.ContaBancariaDTO;
import com.chatbank.service.ContaBancariaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST para operações bancárias.
 */
@RestController
@RequestMapping("/api/contas")
@RequiredArgsConstructor
public class ContaBancariaController {

    private final ContaBancariaService contaBancariaService;

    /**
     * Endpoint para buscar uma conta bancária.
     * 
     * Exemplo de chamada:
     * GET http://localhost:8080/api/contas/12345-6
     */
    @GetMapping("/{numeroConta}")
    public ResponseEntity<ContaBancariaDTO> buscarConta(
            @PathVariable String numeroConta) {
        
        ContaBancariaDTO conta = contaBancariaService.buscarConta(numeroConta);
        return ResponseEntity.ok(conta);
    }
}
```

## 🔧 Passo 5: Configurar o application.yml

```yaml
spring:
  application:
    name: doc-chatbank

server:
  port: 8080

# URL da API Bancária
api:
  banco:
    url: https://api.banco.exemplo.com
  
  # Credenciais para obter token
  auth:
    url: https://auth.banco.exemplo.com
    client-id: ${AUTH_CLIENT_ID:seu-client-id}
    client-secret: ${AUTH_CLIENT_SECRET:seu-client-secret}

# Certificados mTLS
mtls:
  keystore:
    path: classpath:keystore.p12
    password: ${KEYSTORE_PASSWORD:changeit}
    type: PKCS12
  truststore:
    path: classpath:truststore.jks
    password: ${TRUSTSTORE_PASSWORD:changeit}
    type: JKS
```

## 🚀 Executando o Exemplo

### 1. Configurar Variáveis de Ambiente

```bash
# Windows PowerShell
$env:AUTH_CLIENT_ID="seu-client-id-real"
$env:AUTH_CLIENT_SECRET="seu-client-secret-real"
$env:KEYSTORE_PASSWORD="senha-do-keystore"
$env:TRUSTSTORE_PASSWORD="senha-do-truststore"

# Linux/Mac
export AUTH_CLIENT_ID="seu-client-id-real"
export AUTH_CLIENT_SECRET="seu-client-secret-real"
export KEYSTORE_PASSWORD="senha-do-keystore"
export TRUSTSTORE_PASSWORD="senha-do-truststore"
```

### 2. Colocar Certificados

Coloque seus arquivos de certificado em `src/main/resources/`:
- `keystore.p12`
- `truststore.jks`

### 3. Executar a Aplicação

```bash
mvn spring-boot:run
```

### 4. Testar o Endpoint

```bash
curl http://localhost:8080/api/contas/12345-6
```

## 📊 Fluxo Completo da Requisição

```
┌────────────────┐
│     Cliente    │
│   (curl/app)   │
└────────┬───────┘
         │ GET /api/contas/12345-6
         ▼
┌─────────────────────────┐
│ ContaBancariaController │
└────────┬────────────────┘
         │ buscarConta("12345-6")
         ▼
┌─────────────────────────┐
│ ContaBancariaService    │
└────────┬────────────────┘
         │ bancoApiClient.buscarConta("12345-6")
         ▼
┌─────────────────────────┐
│ FeignAuthInterceptor    │ ◄─── Intercepta ANTES da requisição
└────────┬────────────────┘
         │ authService.getValidToken()
         ▼
┌─────────────────────────┐
│     AuthService         │
└────────┬────────────────┘
         │
         ├─ Token em cache válido?
         │  └─ SIM → Retorna token (rápido!)
         │  └─ NÃO → Chama authClient.issueToken()
         │
         ▼
┌─────────────────────────┐
│     AuthClient          │
└────────┬────────────────┘
         │ POST /issue-token-id
         │ (COM mTLS, SEM Bearer token)
         ▼
┌─────────────────────────┐
│ Servidor de Autenticação│
└────────┬────────────────┘
         │ TokenResponse
         ▼
┌─────────────────────────┐
│     AuthService         │
└────────┬────────────────┘
         │ Armazena token em cache
         │ Retorna token
         ▼
┌─────────────────────────┐
│ FeignAuthInterceptor    │
└────────┬────────────────┘
         │ Adiciona header: Authorization: Bearer <token>
         ▼
┌─────────────────────────┐
│   BancoApiClient        │
└────────┬────────────────┘
         │ GET /api/v1/contas/12345-6
         │ (COM mTLS + COM Bearer token)
         ▼
┌─────────────────────────┐
│     API Bancária        │
└────────┬────────────────┘
         │ ContaBancariaDTO
         ▼
┌─────────────────────────┐
│ ContaBancariaController │
└────────┬────────────────┘
         │ ResponseEntity
         ▼
┌────────────────┐
│     Cliente    │
│   (curl/app)   │
└────────────────┘
```

## 📝 Logs Esperados

### Primeira Requisição (Sem Cache)

```
INFO  ContaBancariaService - Buscando conta bancária: 12345-6
INFO  AuthService - Nenhum token em cache. Solicitando novo token.
INFO  AuthService - Chamando AuthClient para obter novo token
DEBUG AuthClient - POST https://auth.banco.exemplo.com/issue-token-id
INFO  AuthService - Novo token obtido com sucesso. Expira em: 2025-10-14T15:30:00
DEBUG FeignAuthInterceptor - Aplicando token de autenticação à requisição: GET /api/v1/contas/12345-6
DEBUG FeignAuthInterceptor - Token adicionado com sucesso ao header Authorization
DEBUG BancoApiClient - GET https://api.banco.exemplo.com/api/v1/contas/12345-6
INFO  ContaBancariaService - Conta encontrada: 12345-6
```

### Segunda Requisição (Com Cache)

```
INFO  ContaBancariaService - Buscando conta bancária: 67890-1
DEBUG AuthService - Retornando token em cache. Expira em: 2025-10-14T15:30:00
DEBUG FeignAuthInterceptor - Aplicando token de autenticação à requisição: GET /api/v1/contas/67890-1
DEBUG FeignAuthInterceptor - Token adicionado com sucesso ao header Authorization
DEBUG BancoApiClient - GET https://api.banco.exemplo.com/api/v1/contas/67890-1
INFO  ContaBancariaService - Conta encontrada: 67890-1
```

**Observe que na segunda requisição o AuthClient NÃO foi chamado! O token foi reutilizado do cache. 🚀**

## 🎯 Benefícios desta Arquitetura

### 1. Separação de Responsabilidades
- **Controller**: Recebe requisições HTTP
- **Service**: Lógica de negócio
- **FeignClient**: Comunicação com APIs externas
- **AuthService**: Gerenciamento de autenticação
- **FeignAuthInterceptor**: Adiciona tokens automaticamente

### 2. Código Limpo
- Services e Controllers não precisam se preocupar com autenticação
- Autenticação é transparente e automática
- Fácil de entender e manter

### 3. Performance
- Tokens são cacheados e reutilizados
- Reduz chamadas ao servidor de autenticação
- Requisições mais rápidas

### 4. Segurança
- mTLS garante comunicação segura
- Tokens são gerenciados automaticamente
- Credenciais não aparecem no código

### 5. Testabilidade
- Fácil de mockar os FeignClients nos testes
- AuthService pode ser testado isoladamente
- Interceptor pode ser desabilitado em testes

## 🧪 Testando o Service

```java
@ExtendWith(MockitoExtension.class)
class ContaBancariaServiceTest {

    @Mock
    private BancoApiClient bancoApiClient;

    @InjectMocks
    private ContaBancariaService contaBancariaService;

    @Test
    void testBuscarConta() {
        // Arrange
        String numeroConta = "12345-6";
        ContaBancariaDTO expectedConta = ContaBancariaDTO.builder()
                .numeroConta(numeroConta)
                .agencia("0001")
                .titular("João Silva")
                .saldo(new BigDecimal("1000.00"))
                .build();

        when(bancoApiClient.buscarConta(numeroConta))
                .thenReturn(expectedConta);

        // Act
        ContaBancariaDTO result = contaBancariaService.buscarConta(numeroConta);

        // Assert
        assertNotNull(result);
        assertEquals(numeroConta, result.getNumeroConta());
        assertEquals("João Silva", result.getTitular());
        verify(bancoApiClient).buscarConta(numeroConta);
    }
}
```

**Observe que o teste não precisa se preocupar com autenticação! 🎉**

## 💡 Dicas Importantes

### 1. Tratamento de Erro 401

Se a API retornar 401 (Unauthorized), pode ser que o token tenha expirado durante a requisição. Implemente um `ErrorDecoder`:

```java
@Component
public class CustomErrorDecoder implements ErrorDecoder {
    private final AuthService authService;
    private final ErrorDecoder defaultDecoder = new Default();

    public CustomErrorDecoder(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        if (response.status() == 401) {
            // Invalida o token e permite retry
            authService.invalidateToken();
            return new RetryableException(
                response.status(),
                "Token inválido ou expirado",
                response.request().httpMethod(),
                null,
                response.request()
            );
        }
        return defaultDecoder.decode(methodKey, response);
    }
}
```

### 2. Múltiplas APIs com Diferentes Tokens

Se você precisa chamar múltiplas APIs com diferentes tokens:

```java
@Service
public class MultiAuthService {
    private final Map<String, TokenCache> tokens = new ConcurrentHashMap<>();
    
    public String getToken(String apiName) {
        return tokens.computeIfAbsent(apiName, this::obtainNewToken);
    }
}
```

### 3. Monitoramento

Adicione métricas para monitorar a saúde do sistema de autenticação:

```java
@Timed(value = "auth.token.duration")
@Counted(value = "auth.token.requests")
public String getValidToken() {
    // ...
}
```

## 📚 Próximos Passos

1. ✅ Implemente tratamento de erro 401
2. ✅ Adicione retry com backoff exponencial
3. ✅ Configure circuit breaker
4. ✅ Implemente cache distribuído (Redis)
5. ✅ Adicione métricas e monitoramento
6. ✅ Configure logs estruturados (JSON)
7. ✅ Implemente health checks

