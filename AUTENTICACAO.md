# Documentação do Sistema de Autenticação

Este documento explica em detalhes como funciona o sistema de autenticação com cache de tokens implementado neste projeto.

## 📋 Índice

1. [Visão Geral](#visão-geral)
2. [Componentes](#componentes)
3. [Fluxo de Autenticação](#fluxo-de-autenticação)
4. [Cache de Tokens](#cache-de-tokens)
5. [Configuração](#configuração)
6. [Melhorias para Produção](#melhorias-para-produção)

## 🎯 Visão Geral

O sistema implementa autenticação baseada em tokens com as seguintes características:

- **Autenticação via mTLS**: Conexão segura com certificados cliente
- **Token Bearer**: Tokens JWT ou Bearer adicionados automaticamente nas requisições
- **Cache inteligente**: Tokens são armazenados em cache e reutilizados enquanto válidos
- **Renovação automática**: Novos tokens são obtidos apenas quando necessário
- **Interceptor transparente**: Tokens são adicionados automaticamente sem código adicional nos clientes

## 🔧 Componentes

### 1. AuthRequest (Record)

```java
public record AuthRequest(String clientId, String clientSecret) {}
```

**Responsabilidade**: Encapsula as credenciais de autenticação.

**Campos**:
- `clientId`: Identificador único do cliente
- `clientSecret`: Segredo compartilhado para autenticação

### 2. TokenResponse (Record)

```java
public record TokenResponse(String accessToken, Long expiresIn) {}
```

**Responsabilidade**: Representa a resposta do servidor de autenticação.

**Campos**:
- `accessToken`: Token JWT ou Bearer para usar em requisições
- `expiresIn`: Tempo de validade do token em segundos

### 3. AuthClient (Feign Client)

```java
@FeignClient(
    name = "auth-client",
    url = "${api.auth.url}",
    configuration = MtlsFeignClientConfig.class
)
public interface AuthClient {
    @PostMapping("/issue-token-id")
    TokenResponse issueToken(@RequestBody AuthRequest request);
}
```

**Responsabilidade**: Interface Feign para comunicação com o servidor de autenticação.

**Características**:
- Usa mTLS para conexão segura
- Endpoint: `POST /issue-token-id`
- **IMPORTANTE**: Não deve usar o `FeignAuthInterceptor` (evita dependência circular)

### 4. AuthService

**Responsabilidade**: Gerencia o ciclo de vida dos tokens e implementa o cache.

**Métodos principais**:

#### `getValidToken()`
```java
public String getValidToken()
```

Retorna um token válido, usando cache quando possível ou obtendo um novo token quando necessário.

**Lógica**:
1. Verifica se existe token em cache
2. Verifica se o token ainda é válido (não expirou)
3. Se válido, retorna token em cache
4. Se inválido ou inexistente, solicita novo token
5. Armazena novo token e sua data de expiração
6. Retorna o token

#### `invalidateToken()`
```java
public void invalidateToken()
```

Invalida o token em cache, forçando obtenção de um novo token na próxima chamada.

**Quando usar**:
- Após receber erro 401 (Unauthorized)
- Ao fazer logout
- Em cenários de teste

### 5. FeignAuthInterceptor

```java
@Component
public class FeignAuthInterceptor implements RequestInterceptor {
    @Override
    public void apply(RequestTemplate template) {
        String token = authService.getValidToken();
        template.header("Authorization", "Bearer " + token);
    }
}
```

**Responsabilidade**: Intercepta todas as requisições Feign e adiciona o token de autenticação.

**Funcionamento**:
1. É chamado automaticamente antes de cada requisição Feign
2. Obtém token válido através do `AuthService`
3. Adiciona header `Authorization: Bearer <token>`
4. Requisição segue normalmente com o token

## 🔄 Fluxo de Autenticação

### Cenário 1: Primeira Requisição (Sem Token em Cache)

```
┌─────────────┐
│   Cliente   │
└──────┬──────┘
       │ 1. Chama método do FeignClient
       ▼
┌─────────────────────┐
│ FeignAuthInterceptor│
└──────┬──────────────┘
       │ 2. Intercepta requisição
       │ 3. Chama authService.getValidToken()
       ▼
┌─────────────┐
│ AuthService │
└──────┬──────┘
       │ 4. Verifica cache (vazio)
       │ 5. Chama authClient.issueToken()
       ▼
┌─────────────┐
│ AuthClient  │◄──── mTLS ────┐
└──────┬──────┘                │
       │ 6. POST /issue-token-id
       │                        │
       ▼                        │
┌──────────────────┐           │
│ Servidor de Auth │───────────┘
└──────┬───────────┘
       │ 7. Retorna TokenResponse
       ▼
┌─────────────┐
│ AuthService │
└──────┬──────┘
       │ 8. Armazena token e expiração
       │ 9. Retorna token
       ▼
┌─────────────────────┐
│ FeignAuthInterceptor│
└──────┬──────────────┘
       │ 10. Adiciona header Authorization
       ▼
┌─────────────┐
│ API Externa │
└─────────────┘
       11. Requisição com Bearer Token + mTLS
```

### Cenário 2: Requisição Subsequente (Token em Cache Válido)

```
┌─────────────┐
│   Cliente   │
└──────┬──────┘
       │ 1. Chama método do FeignClient
       ▼
┌─────────────────────┐
│ FeignAuthInterceptor│
└──────┬──────────────┘
       │ 2. Intercepta requisição
       │ 3. Chama authService.getValidToken()
       ▼
┌─────────────┐
│ AuthService │
└──────┬──────┘
       │ 4. Verifica cache (existe e válido)
       │ 5. Retorna token em cache ⚡ (rápido!)
       ▼
┌─────────────────────┐
│ FeignAuthInterceptor│
└──────┬──────────────┘
       │ 6. Adiciona header Authorization
       ▼
┌─────────────┐
│ API Externa │
└─────────────┘
       7. Requisição com Bearer Token + mTLS
```

### Cenário 3: Token Expirado

```
┌─────────────┐
│   Cliente   │
└──────┬──────┘
       │ 1. Chama método do FeignClient
       ▼
┌─────────────────────┐
│ FeignAuthInterceptor│
└──────┬──────────────┘
       │ 2. Intercepta requisição
       │ 3. Chama authService.getValidToken()
       ▼
┌─────────────┐
│ AuthService │
└──────┬──────┘
       │ 4. Verifica cache (existe mas EXPIRADO)
       │ 5. Chama authClient.issueToken()
       │ 6. Obtém novo token
       │ 7. Atualiza cache
       │ 8. Retorna novo token
       ▼
┌─────────────────────┐
│ FeignAuthInterceptor│
└──────┬──────────────┘
       │ 9. Adiciona header Authorization
       ▼
┌─────────────┐
│ API Externa │
└─────────────┘
       10. Requisição com novo Bearer Token + mTLS
```

## 💾 Cache de Tokens

### Implementação Atual (Em Memória)

```java
private String cachedToken;
private LocalDateTime tokenExpirationTime;
```

**Características**:
- ✅ Simples e eficiente para aplicação single-instance
- ✅ Sem dependências externas
- ❌ Não compartilhado entre múltiplas instâncias
- ❌ Perdido em reinicializações

### Verificação de Validade

```java
if (cachedToken != null && tokenExpirationTime != null) {
    LocalDateTime now = LocalDateTime.now();
    if (now.isBefore(tokenExpirationTime)) {
        return cachedToken; // Token ainda válido
    }
}
```

**Lógica**:
1. Verifica se token existe
2. Verifica se não expirou (hora atual < hora de expiração)
3. Se válido, retorna imediatamente (sem fazer nova requisição)

### Cálculo de Expiração

```java
tokenExpirationTime = LocalDateTime.now().plusSeconds(response.expiresIn());
```

**Exemplo**:
- Token obtido às 14:00:00
- `expiresIn` = 3600 (1 hora)
- `tokenExpirationTime` = 15:00:00
- Token será considerado válido até 14:59:59

## ⚙️ Configuração

### application.yml

```yaml
api:
  auth:
    url: https://auth.exemplo.com
    client-id: ${AUTH_CLIENT_ID:seu-client-id}
    client-secret: ${AUTH_CLIENT_SECRET:seu-client-secret}
```

### Variáveis de Ambiente (Recomendado)

```bash
export AUTH_CLIENT_ID=seu-client-id-real
export AUTH_CLIENT_SECRET=seu-client-secret-real
```

### Kubernetes Secrets (Produção)

```yaml
apiVersion: v1
kind: Secret
metadata:
  name: auth-credentials
type: Opaque
stringData:
  client-id: seu-client-id-real
  client-secret: seu-client-secret-real
```

## 🚀 Melhorias para Produção

### 1. Cache Distribuído com Redis

```java
@Service
public class AuthService {
    private final RedisTemplate<String, String> redisTemplate;
    private static final String TOKEN_KEY = "auth:token";
    
    public String getValidToken() {
        String cachedToken = redisTemplate.opsForValue().get(TOKEN_KEY);
        if (cachedToken != null) {
            return cachedToken;
        }
        
        TokenResponse response = authClient.issueToken(request);
        redisTemplate.opsForValue().set(
            TOKEN_KEY, 
            response.accessToken(),
            Duration.ofSeconds(response.expiresIn())
        );
        
        return response.accessToken();
    }
}
```

**Benefícios**:
- ✅ Compartilhado entre todas as instâncias
- ✅ Expiração automática (TTL do Redis)
- ✅ Persistente entre reinicializações
- ✅ Suporte a clustering

### 2. Renovação Antecipada

```java
// Renovar 60 segundos ANTES da expiração real
long safetyMarginSeconds = 60;
tokenExpirationTime = LocalDateTime.now()
    .plusSeconds(response.expiresIn() - safetyMarginSeconds);
```

**Por quê?**:
- Evita race conditions
- Token não expira durante uma requisição
- Margem de segurança para latência de rede

### 3. Sincronização (Thread-Safe)

```java
private final Object lock = new Object();

public String getValidToken() {
    synchronized(lock) {
        // Verifica novamente dentro do lock
        if (isTokenValid()) {
            return cachedToken;
        }
        // Obtém novo token
    }
}
```

**Por quê?**:
- Evita múltiplas threads obtendo tokens simultaneamente
- Importante no startup da aplicação
- Previne race conditions

### 4. Retry com Backoff Exponencial

```java
@Retryable(
    value = {FeignException.class},
    maxAttempts = 3,
    backoff = @Backoff(delay = 1000, multiplier = 2)
)
public TokenResponse issueToken(AuthRequest request) {
    // ...
}
```

**Configuração**:
- Tentativa 1: imediata
- Tentativa 2: após 1 segundo
- Tentativa 3: após 2 segundos

### 5. Circuit Breaker

```java
@CircuitBreaker(name = "authService", fallbackMethod = "fallbackGetToken")
public String getValidToken() {
    // ...
}

private String fallbackGetToken(Exception e) {
    log.error("Circuit breaker ativado para autenticação", e);
    throw new AuthenticationException("Serviço de autenticação indisponível");
}
```

**Configuração**:
```yaml
resilience4j:
  circuitbreaker:
    instances:
      authService:
        slidingWindowSize: 10
        failureRateThreshold: 50
        waitDurationInOpenState: 30s
```

### 6. Métricas e Monitoramento

```java
@Service
public class AuthService {
    private final MeterRegistry meterRegistry;
    
    public String getValidToken() {
        Timer.Sample sample = Timer.start(meterRegistry);
        
        try {
            String token = // ... lógica de obtenção
            
            meterRegistry.counter("auth.token.cache.hit").increment();
            return token;
            
        } catch (Exception e) {
            meterRegistry.counter("auth.token.failure").increment();
            throw e;
            
        } finally {
            sample.stop(Timer.builder("auth.token.duration")
                .register(meterRegistry));
        }
    }
}
```

**Métricas úteis**:
- `auth.token.cache.hit`: Número de hits no cache
- `auth.token.cache.miss`: Número de misses no cache
- `auth.token.failure`: Número de falhas ao obter token
- `auth.token.duration`: Tempo para obter token

### 7. Tratamento de Erro 401

```java
public class AuthErrorDecoder implements ErrorDecoder {
    private final AuthService authService;
    
    @Override
    public Exception decode(String methodKey, Response response) {
        if (response.status() == 401) {
            // Token pode ter expirado, invalida cache
            authService.invalidateToken();
            
            // Retorna exceção que pode ser tratada com retry
            return new UnauthorizedException("Token inválido ou expirado");
        }
        return new Default().decode(methodKey, response);
    }
}
```

## 🧪 Testando o Sistema

### Teste Manual

1. Inicie a aplicação
2. Observe os logs na primeira requisição (deve obter novo token)
3. Faça requisições subsequentes (deve usar token em cache)
4. Espere o token expirar e faça nova requisição (deve renovar)

### Logs Esperados

```
INFO  AuthService - Nenhum token em cache. Solicitando novo token.
INFO  AuthService - Chamando AuthClient para obter novo token
INFO  AuthService - Novo token obtido com sucesso. Expira em: 2025-10-14T15:00:00
DEBUG AuthService - Retornando token em cache. Expira em: 2025-10-14T15:00:00
DEBUG AuthService - Retornando token em cache. Expira em: 2025-10-14T15:00:00
INFO  AuthService - Token em cache expirou em: 2025-10-14T15:00:00. Solicitando novo token.
```

## 📚 Referências

- [Spring Cloud OpenFeign](https://spring.io/projects/spring-cloud-openfeign)
- [Feign RequestInterceptor](https://github.com/OpenFeign/feign#request-interceptors)
- [JWT (JSON Web Tokens)](https://jwt.io/)
- [OAuth 2.0 Client Credentials](https://oauth.net/2/grant-types/client-credentials/)

