# 🚀 Guia de Início Rápido

Este guia vai te ajudar a começar com o projeto em 5 minutos!

## ⚡ Início Rápido (5 minutos)

### 1️⃣ Pré-requisitos

- ✅ Java 21 instalado
- ✅ Maven instalado
- ✅ Certificados mTLS (keystore.p12 e truststore.jks)
- ✅ Credenciais de autenticação (client-id e client-secret)

### 2️⃣ Clonar e Configurar

```bash
# Navegar para o diretório do projeto
cd doc-chatbank

# Colocar certificados em src/main/resources/
# - keystore.p12
# - truststore.jks
```

### 3️⃣ Configurar Variáveis de Ambiente

**Windows PowerShell:**
```powershell
$env:AUTH_CLIENT_ID="seu-client-id"
$env:AUTH_CLIENT_SECRET="seu-client-secret"
$env:KEYSTORE_PASSWORD="senha-keystore"
$env:TRUSTSTORE_PASSWORD="senha-truststore"
```

**Linux/Mac:**
```bash
export AUTH_CLIENT_ID="seu-client-id"
export AUTH_CLIENT_SECRET="seu-client-secret"
export KEYSTORE_PASSWORD="senha-keystore"
export TRUSTSTORE_PASSWORD="senha-truststore"
```

### 4️⃣ Compilar e Executar

```bash
# Compilar
mvn clean install

# Executar
mvn spring-boot:run
```

### 5️⃣ Verificar

A aplicação estará rodando em: `http://localhost:8080`

Verifique os logs para confirmar que iniciou corretamente:
```
INFO ... Started DocChatbankApplication in X seconds
```

## 📋 Checklist de Configuração

- [ ] Java 21 instalado e configurado
- [ ] Maven instalado
- [ ] Certificados copiados para `src/main/resources/`
- [ ] Variáveis de ambiente configuradas
- [ ] application.yml atualizado com URLs corretas
- [ ] Projeto compila sem erros (`mvn clean install`)
- [ ] Aplicação inicia corretamente (`mvn spring-boot:run`)

## 🎯 Usar o Sistema de Autenticação

### Opção 1: Criar um Novo Feign Client

```java
@FeignClient(
    name = "minha-api",
    url = "${api.minha.url}",
    configuration = MtlsFeignClientConfig.class
)
public interface MinhaApiClient {
    @GetMapping("/endpoint")
    String chamarEndpoint();
}
```

✅ **Pronto!** O token será adicionado automaticamente pelo `FeignAuthInterceptor`.

### Opção 2: Usar Diretamente o AuthService

```java
@Service
@RequiredArgsConstructor
public class MeuService {
    private final AuthService authService;
    
    public void fazerAlgo() {
        String token = authService.getValidToken();
        // Usar o token manualmente se necessário
    }
}
```

## 🧪 Testar o Sistema

### 1. Verificar Context Loading

```bash
mvn test
```

Todos os testes devem passar ✅

### 2. Testar Manualmente (se tiver endpoints)

```bash
curl http://localhost:8080/api/contas/12345
```

## 📖 Documentação Completa

Para mais detalhes, consulte:

| Documento | Conteúdo |
|-----------|----------|
| [README.md](README.md) | Visão geral do projeto |
| [ESTRUTURA.md](ESTRUTURA.md) | Estrutura completa do projeto |
| [AUTENTICACAO.md](AUTENTICACAO.md) | Sistema de autenticação detalhado |
| [EXEMPLO_USO.md](EXEMPLO_USO.md) | Exemplos práticos completos |
| [CERTIFICADOS.md](CERTIFICADOS.md) | Como gerar certificados mTLS |

## ❓ Problemas Comuns

### ❌ "Keystore not found"

**Causa**: Certificados não estão em `src/main/resources/`

**Solução**:
```bash
# Verificar se os arquivos existem
ls src/main/resources/keystore.p12
ls src/main/resources/truststore.jks
```

### ❌ "SSL handshake failed"

**Causa**: Certificados inválidos ou senhas incorretas

**Solução**:
1. Verificar validade dos certificados
2. Verificar senhas no application.yml
3. Verificar se o servidor aceita seu certificado

### ❌ "Circular dependency detected"

**Causa**: `AuthClient` está usando `FeignAuthInterceptor`

**Solução**:
Verificar se `AuthClient` tem a configuração correta:
```java
@FeignClient(
    configuration = {
        MtlsFeignClientConfig.class, 
        FeignConfig.NoAuthInterceptorConfig.class  // ← Importante!
    }
)
```

### ❌ "Token inválido ou expirado"

**Causa**: Token expirou durante a requisição

**Solução**:
Configurar renovação antecipada em `AuthService`:
```java
// Renovar 60 segundos antes da expiração
tokenExpirationTime = now.plusSeconds(expiresIn - 60);
```

### ❌ Aplicação não inicia

**Verificar**:
1. Java 21 está instalado? `java -version`
2. Maven está instalado? `mvn -version`
3. Há erros de compilação? `mvn clean install`
4. Logs de erro? Verificar console

## 🎓 Próximos Passos

1. ✅ **Entender o fluxo**: Leia [AUTENTICACAO.md](AUTENTICACAO.md)
2. ✅ **Ver exemplos**: Leia [EXEMPLO_USO.md](EXEMPLO_USO.md)
3. ✅ **Criar seu client**: Copie o modelo de `ExemploApiClient`
4. ✅ **Adicionar endpoints**: Crie controllers e services
5. ✅ **Configurar produção**: Cache distribuído, circuit breaker, métricas

## 💡 Dicas Rápidas

### 💾 Cache de Tokens
- Tokens são cacheados automaticamente
- Cache é válido até a expiração do token
- Use `authService.invalidateToken()` para forçar renovação

### 🔐 Segurança
- Nunca faça commit de certificados ou senhas
- Use variáveis de ambiente em produção
- Configure rotação automática de certificados

### 📊 Performance
- Primeira requisição obtém token (mais lenta)
- Requisições seguintes usam cache (muito rápido!)
- Configure renovação antecipada para evitar expiração

### 🐛 Debug
- Habilite logs DEBUG em application.yml:
```yaml
logging:
  level:
    com.chatbank: DEBUG
    feign: DEBUG
```

## 🎉 Pronto!

Seu projeto Spring Boot com mTLS e autenticação está configurado!

### O que o sistema faz automaticamente:

✅ Obtém tokens de autenticação  
✅ Cacheia tokens para performance  
✅ Renova tokens quando expiram  
✅ Adiciona tokens nas requisições  
✅ Gerencia conexões mTLS  
✅ Trata erros automaticamente  

### O que você precisa fazer:

🎯 Criar seus Feign Clients  
🎯 Implementar lógica de negócio  
🎯 Adicionar endpoints REST  
🎯 Configurar para produção  

---

**Precisa de ajuda?** Consulte a documentação completa nos arquivos Markdown do projeto.

