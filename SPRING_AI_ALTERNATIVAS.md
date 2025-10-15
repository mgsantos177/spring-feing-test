# Spring AI - Alternativas de Implementação

Este documento apresenta alternativas para integrar com Spring AI caso a anotação `@Tool` não esteja disponível na sua versão.

## ✅ Solução Implementada: spring-ai-starter-mcp-server

O projeto agora usa `spring-ai-starter-mcp-server` que inclui a anotação `@Tool` nativamente:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-server</artifactId>
</dependency>
```

Esta dependência fornece:
- ✅ Anotação `@Tool` para definir ferramentas
- ✅ Suporte a MCP (Model Context Protocol)
- ✅ Integração automática com Spring AI
- ✅ Descoberta automática de tools

## ⚠️ Problema: @Tool não encontrado

Se mesmo assim você encontrar erros como:
```
The import org.springframework.ai.tool cannot be resolved
Tool cannot be resolved to a type
```

Execute `mvn clean install` para baixar as dependências do repositório snapshot.

## ✅ Solução 1: Atualizar para Versão Mais Recente

A anotação `@Tool` foi introduzida em versões recentes do Spring AI. Atualize no `pom.xml`:

```xml
<properties>
    <spring-ai.version>1.0.0-SNAPSHOT</spring-ai.version>
</properties>

<repositories>
    <repository>
        <id>spring-snapshots</id>
        <name>Spring Snapshots</name>
        <url>https://repo.spring.io/snapshot</url>
        <snapshots>
            <enabled>true</enabled>
        </snapshots>
    </repository>
</repositories>
```

## ✅ Solução 2: Usar Function Beans (Recomendado)

Esta é a abordagem mais estável e funciona em todas as versões do Spring AI.

### Passo 1: Criar DTOs para Requests

```java
package com.chatbank.dto.ai;

public record ConsultarSaldoRequest(
    String accountNumber,
    String branchCode
) {}

public record PagarBoletoRequest(
    String linhaDigitavel,
    String accountNumber,
    String branchCode,
    String cardId,
    String senhaTransacional
) {}

public record PagarPixRequest(
    String chavePix,
    String tipoChave,
    BigDecimal valor,
    String accountNumber,
    String branchCode,
    String cardId,
    String senhaTransacional
) {}
```

### Passo 2: Criar Configuration com Function Beans

```java
package com.chatbank.config;

import com.chatbank.dto.ai.*;
import com.chatbank.service.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.util.function.Function;

@Configuration
public class BankingAIFunctionsConfig {
    
    @Bean
    @Description("Consulta o saldo GERAL disponível na conta bancária do cliente")
    public Function<ConsultarSaldoRequest, String> consultarSaldo(AccountService accountService) {
        return request -> {
            try {
                var balance = accountService.getGeneralBalance(
                    request.accountNumber(), 
                    request.branchCode()
                );
                
                if (balance.isPresent()) {
                    return String.format("Saldo disponível: %s %s", 
                        balance.get().currency(), 
                        balance.get().amount());
                }
                return "Saldo não encontrado";
                
            } catch (Exception e) {
                return "Erro ao consultar saldo: " + e.getMessage();
            }
        };
    }
    
    @Bean
    @Description("Paga um boleto bancário usando código de barras e senha transacional")
    public Function<PagarBoletoRequest, String> pagarBoleto(BoletoService boletoService) {
        return request -> {
            try {
                var response = boletoService.pagarBoleto(
                    request.linhaDigitavel(),
                    request.accountNumber(),
                    request.branchCode(),
                    request.cardId(),
                    request.senhaTransacional(),
                    "Pagamento via IA"
                );
                
                return String.format(
                    "Pagamento realizado!\nID: %s\nStatus: %s\nValor: %s",
                    response.paymentId(),
                    response.status(),
                    response.amount()
                );
                
            } catch (Exception e) {
                return "Erro ao pagar boleto: " + e.getMessage();
            }
        };
    }
    
    @Bean
    @Description("Realiza pagamento Pix usando chave Pix")
    public Function<PagarPixRequest, String> pagarPix(PixService pixService) {
        return request -> {
            try {
                var response = pixService.pagarPix(
                    request.chavePix(),
                    request.tipoChave(),
                    request.valor(),
                    request.accountNumber(),
                    request.branchCode(),
                    request.cardId(),
                    request.senhaTransacional(),
                    "Pix via IA"
                );
                
                return String.format(
                    "Pix enviado!\nID: %s\nE2E: %s\nStatus: %s",
                    response.paymentId(),
                    response.endToEndId(),
                    response.status()
                );
                
            } catch (Exception e) {
                return "Erro ao enviar Pix: " + e.getMessage();
            }
        };
    }
}
```

### Passo 3: Usar no ChatClient

```java
@RestController
@RequestMapping("/api/ai")
public class AIController {
    
    private final ChatClient chatClient;
    
    // As functions são injetadas automaticamente pelo Spring AI
    @Autowired
    private Function<ConsultarSaldoRequest, String> consultarSaldo;
    
    @Autowired
    private Function<PagarBoletoRequest, String> pagarBoleto;
    
    @Autowired
    private Function<PagarPixRequest, String> pagarPix;
    
    @PostMapping("/chat")
    public String chat(@RequestBody String message) {
        return chatClient.prompt()
            .user(message)
            .functions(consultarSaldo, pagarBoleto, pagarPix)
            .call()
            .content();
    }
}
```

## ✅ Solução 3: Usar FunctionCallback

Outra abordagem usando `FunctionCallback` diretamente:

```java
@Configuration
public class BankingAIConfig {
    
    @Bean
    public FunctionCallback consultarSaldoFunction(AccountService accountService) {
        return FunctionCallback.builder()
            .function("consultarSaldo", (ConsultarSaldoRequest request) -> {
                // implementação
                return "Saldo: ...";
            })
            .description("Consulta o saldo da conta")
            .inputType(ConsultarSaldoRequest.class)
            .build();
    }
}
```

## 📊 Comparação das Abordagens

| Abordagem | Vantagens | Desvantagens |
|-----------|-----------|--------------|
| **@Tool** | Simples, tudo em uma classe | Requer versão recente |
| **Function Beans** | Estável, funciona em todas versões | Mais código, múltiplos arquivos |
| **FunctionCallback** | Flexível, controle total | Mais verboso |

## 🎯 Recomendação

1. **Para produção**: Use **Function Beans** (Solução 2) - é a mais estável
2. **Para experimentar**: Use **@Tool** se disponível - é mais simples
3. **Para controle avançado**: Use **FunctionCallback** - é mais flexível

## 🔄 Migrando de @Tool para Function Beans

Se você já tem código com `@Tool` e quer migrar para Function Beans:

**ANTES (com @Tool):**
```java
@Component
public class BankingTools {
    @Tool(description = "...")
    public String consultarSaldo(String accountNumber, String branchCode) {
        // implementação
    }
}
```

**DEPOIS (com Function Beans):**
```java
@Configuration
public class BankingFunctions {
    @Bean
    @Description("...")
    public Function<ConsultarSaldoRequest, String> consultarSaldo(
        AccountService accountService) {
        return request -> {
            // mesma implementação, mas usando request.accountNumber()
        };
    }
}
```

## 📚 Referências

- [Spring AI Documentation](https://docs.spring.io/spring-ai/reference/)
- [Function Calling Guide](https://docs.spring.io/spring-ai/reference/api/functions.html)
- [Spring AI Examples](https://github.com/spring-projects/spring-ai-examples)

## ✅ Checklist de Migração

- [ ] Verificar versão do Spring AI no pom.xml
- [ ] Tentar atualizar para versão com @Tool
- [ ] Se não funcionar, criar DTOs de request
- [ ] Criar @Configuration com Function beans
- [ ] Testar cada function individualmente
- [ ] Integrar com ChatClient
- [ ] Remover ou comentar classe com @Tool
- [ ] Atualizar documentação

---

**Nota**: O projeto já está preparado com `@Tool`, mas se você encontrar problemas, use esta documentação para migrar para Function Beans.

