# Estrutura do Projeto

Este documento apresenta a estrutura completa do projeto doc-chatbank.

## 📁 Árvore de Diretórios

```
doc-chatbank/
│
├── 📄 pom.xml                          # Maven com Spring Boot 3.2.0, Java 21
├── 📄 README.md                        # Documentação principal do projeto
├── 📄 CERTIFICADOS.md                  # Guia para gerar certificados mTLS
├── 📄 AUTENTICACAO.md                  # Documentação do sistema de autenticação
├── 📄 EXEMPLO_USO.md                   # Exemplos práticos de uso
├── 📄 ESTRUTURA.md                     # Este arquivo
├── 📄 .gitignore                       # Ignora certificados e arquivos sensíveis
│
└── src/
    ├── main/
    │   ├── java/com/chatbank/
    │   │   │
    │   │   ├── 📦 client/              # Interfaces Feign Client
    │   │   │   ├── AuthClient.java
    │   │   │   └── ExemploApiClient.java
    │   │   │
    │   │   ├── 📦 config/              # Configurações
    │   │   │   ├── MtlsFeignClientConfig.java      # 🔐 Configuração mTLS
    │   │   │   ├── FeignAuthInterceptor.java       # 🔑 Interceptor de autenticação
    │   │   │   └── FeignConfig.java                # Configurações adicionais
    │   │   │
    │   │   ├── 📦 dto/                 # Data Transfer Objects
    │   │   │   ├── AuthRequest.java                # Record para autenticação
    │   │   │   ├── TokenResponse.java              # Record para resposta de token
    │   │   │   ├── ExemploRequestDTO.java
    │   │   │   └── ExemploResponseDTO.java
    │   │   │
    │   │   ├── 📦 service/             # Camada de serviço
    │   │   │   ├── AuthService.java                # 🔑 Gerenciamento de tokens
    │   │   │   └── ExemploService.java
    │   │   │
    │   │   ├── 📦 exception/           # Exceções customizadas
    │   │   │   ├── ApiException.java
    │   │   │   └── GlobalExceptionHandler.java
    │   │   │
    │   │   └── DocChatbankApplication.java         # Classe principal
    │   │
    │   └── resources/
    │       ├── application.yml                     # Configurações da aplicação
    │       ├── keystore.p12                        # (você precisa criar)
    │       └── truststore.jks                      # (você precisa criar)
    │
    └── test/
        └── java/com/chatbank/
            ├── DocChatbankApplicationTests.java
            └── service/
                └── AuthServiceTest.java            # Testes do AuthService
```

## 🎯 Componentes Principais

### 🔐 Segurança e Autenticação

| Arquivo | Responsabilidade |
|---------|-----------------|
| `MtlsFeignClientConfig.java` | Configura mTLS (certificados cliente) para Feign |
| `AuthClient.java` | Cliente Feign para obter tokens de autenticação |
| `AuthService.java` | Gerencia cache e ciclo de vida dos tokens |
| `FeignAuthInterceptor.java` | Adiciona tokens automaticamente nas requisições |
| `FeignConfig.java` | Configurações para evitar dependência circular |

### 📊 DTOs (Data Transfer Objects)

| Arquivo | Tipo | Campos |
|---------|------|--------|
| `AuthRequest.java` | Record | `clientId`, `clientSecret` |
| `TokenResponse.java` | Record | `accessToken`, `expiresIn` |
| `ExemploRequestDTO.java` | Class | `id`, `nome`, `descricao` |
| `ExemploResponseDTO.java` | Class | `id`, `mensagem`, `status`, `timestamp` |

### 🌐 Feign Clients

| Cliente | URL | Configuração | Autenticação |
|---------|-----|--------------|--------------|
| `AuthClient` | `${api.auth.url}` | mTLS | Apenas certificados |
| `ExemploApiClient` | `${api.exemplo.url}` | mTLS | Certificados + Bearer Token |

### 🔧 Services

| Serviço | Responsabilidade |
|---------|-----------------|
| `AuthService` | Obtém e cacheia tokens de autenticação |
| `ExemploService` | Exemplo de uso do sistema |

### ⚠️ Exception Handling

| Classe | Responsabilidade |
|--------|-----------------|
| `ApiException` | Exceção customizada para erros de API |
| `GlobalExceptionHandler` | Handler global com @RestControllerAdvice |

## 🔄 Fluxo de Dados

### 1️⃣ Obtenção de Token (Primeira vez)

```
AuthService
    ↓ (verifica cache - vazio)
    ↓
AuthClient
    ↓ (POST /issue-token-id com mTLS)
    ↓
Servidor de Autenticação
    ↓ (retorna TokenResponse)
    ↓
AuthService
    ↓ (armazena em cache)
    ↓
Token disponível
```

### 2️⃣ Requisição a API Externa

```
Service
    ↓
FeignClient.metodo()
    ↓
FeignAuthInterceptor (intercepta)
    ↓
AuthService.getValidToken() (retorna do cache)
    ↓
Adiciona header: Authorization: Bearer <token>
    ↓
Requisição enviada (mTLS + Bearer Token)
    ↓
API Externa
    ↓
Resposta
```

## 📝 Configurações Necessárias

### application.yml

```yaml
# Autenticação
api.auth.url: URL do servidor de autenticação
api.auth.client-id: ID do cliente
api.auth.client-secret: Segredo do cliente

# mTLS
mtls.keystore.path: Caminho do keystore
mtls.keystore.password: Senha do keystore
mtls.truststore.path: Caminho do truststore
mtls.truststore.password: Senha do truststore
```

### Variáveis de Ambiente (Recomendado)

```bash
AUTH_CLIENT_ID         # ID do cliente
AUTH_CLIENT_SECRET     # Segredo do cliente
KEYSTORE_PASSWORD      # Senha do keystore
TRUSTSTORE_PASSWORD    # Senha do truststore
```

## 🧪 Testes

| Arquivo | Testa | Cobertura |
|---------|-------|-----------|
| `DocChatbankApplicationTests.java` | Context loading | Inicialização |
| `AuthServiceTest.java` | AuthService | Cache, renovação, erro |

### Executar Testes

```bash
mvn test
```

## 🚀 Comandos Úteis

### Compilar

```bash
mvn clean install
```

### Executar

```bash
mvn spring-boot:run
```

### Executar com Profile

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Gerar JAR

```bash
mvn clean package
java -jar target/doc-chatbank-0.0.1-SNAPSHOT.jar
```

## 📊 Dependências Maven

| Dependência | Versão | Uso |
|-------------|--------|-----|
| `spring-boot-starter-web` | 3.2.0 | REST APIs |
| `spring-cloud-starter-openfeign` | 2023.0.0 | Clientes HTTP |
| `lombok` | (managed) | Redução de boilerplate |
| `spring-boot-starter-test` | 3.2.0 | Testes |

## 🔍 Features Implementadas

- ✅ Spring Boot 3 com Java 21
- ✅ OpenFeign para clientes HTTP
- ✅ mTLS (Mutual TLS) com certificados cliente
- ✅ Sistema de autenticação com tokens Bearer
- ✅ Cache automático de tokens
- ✅ Renovação automática de tokens expirados
- ✅ Interceptor transparente para adicionar tokens
- ✅ Tratamento global de exceções
- ✅ Lombok para reduzir boilerplate
- ✅ Java Records para DTOs imutáveis
- ✅ Configuração via application.yml e variáveis de ambiente
- ✅ Testes unitários com JUnit 5 e Mockito
- ✅ Documentação completa e exemplos

## 🎓 Conceitos Aplicados

### Design Patterns

- **Interceptor Pattern**: `FeignAuthInterceptor`
- **Singleton Pattern**: Services com `@Service`
- **Factory Pattern**: Feign client factory
- **Template Method**: `RequestInterceptor.apply()`

### SOLID Principles

- **Single Responsibility**: Cada classe tem uma responsabilidade única
- **Open/Closed**: Extensível via configuração
- **Liskov Substitution**: Records e interfaces bem definidos
- **Interface Segregation**: Interfaces Feign específicas
- **Dependency Inversion**: Injeção de dependências

### Spring Features

- **Dependency Injection**: `@RequiredArgsConstructor`, `@Autowired`
- **Configuration Management**: `@Configuration`, `@Value`
- **AOP (Aspect-Oriented Programming)**: Interceptors
- **Exception Handling**: `@RestControllerAdvice`, `@ExceptionHandler`

### Best Practices

- ✅ Separação de camadas (Controller, Service, Client, Config)
- ✅ DTOs para transferência de dados
- ✅ Records para imutabilidade
- ✅ Logging estruturado com SLF4J
- ✅ Externalização de configurações
- ✅ Segredos em variáveis de ambiente
- ✅ Documentação detalhada
- ✅ Testes automatizados
- ✅ Gitignore para arquivos sensíveis

## 📚 Próximos Passos Sugeridos

1. **Cache Distribuído**
   - Implementar Redis para cache de tokens
   - Compartilhar tokens entre instâncias

2. **Resilience**
   - Adicionar Circuit Breaker (Resilience4j)
   - Implementar Retry com backoff exponencial
   - Configurar timeouts adequados

3. **Observabilidade**
   - Adicionar Micrometer para métricas
   - Configurar Prometheus/Grafana
   - Implementar logs estruturados (JSON)
   - Adicionar tracing distribuído (Sleuth/Zipkin)

4. **Segurança**
   - Integrar com Vault para gerenciar segredos
   - Implementar rotação automática de certificados
   - Adicionar auditoria de acessos

5. **Performance**
   - Configurar connection pooling
   - Adicionar compressão de requisições
   - Otimizar timeouts

6. **Deployment**
   - Criar Dockerfile
   - Configurar Kubernetes (deployment, service, ingress)
   - Implementar health checks

## 🆘 Troubleshooting

### Erro: "Token inválido ou expirado"

**Solução**: O token pode ter expirado durante a requisição. Configure renovação antecipada:

```java
tokenExpirationTime = now.plusSeconds(expiresIn - 60); // 60 segundos antes
```

### Erro: "Circular dependency"

**Solução**: Certifique-se de que `AuthClient` usa `NoAuthInterceptorConfig`:

```java
@FeignClient(
    configuration = {MtlsFeignClientConfig.class, FeignConfig.NoAuthInterceptorConfig.class}
)
```

### Erro: "Keystore not found"

**Solução**: Verifique se os certificados estão em `src/main/resources/`:
- `keystore.p12`
- `truststore.jks`

### Erro: "SSL handshake failed"

**Solução**: Verifique:
1. Certificados estão válidos (não expiraram)
2. Senhas dos keystores estão corretas
3. Servidor aceita o certificado do cliente

## 📞 Suporte

Para dúvidas ou problemas:
1. Consulte a documentação em `README.md`, `AUTENTICACAO.md`, `CERTIFICADOS.md`
2. Veja os exemplos em `EXEMPLO_USO.md`
3. Verifique os logs da aplicação
4. Revise os testes em `src/test/`

---

**Projeto criado como exemplo educacional de Spring Boot com mTLS e autenticação via tokens.**

