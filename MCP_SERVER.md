# MCP Server - Model Context Protocol

Este documento explica a integração com MCP Server para expor ferramentas bancárias via protocolo MCP.

## 🎯 O que é MCP (Model Context Protocol)?

MCP é um protocolo padrão para conectar assistentes de IA a ferramentas e dados externos. Permite que:

- 🤖 Modelos de IA (GPT-4, Claude, etc.) descubram ferramentas disponíveis
- 🔧 Ferramentas sejam expostas de forma padronizada
- 🔄 Comunicação bidirecional entre IA e aplicações
- 🌐 Interoperabilidade entre diferentes frameworks e modelos

## 📦 Dependência Adicionada

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-server</artifactId>
</dependency>
```

**Esta dependência fornece:**
- ✅ Anotação `@Tool` para marcar métodos
- ✅ MCP Server embutido
- ✅ Descoberta automática de ferramentas
- ✅ Exposição via protocolo MCP
- ✅ Integração com Spring AI

## ⚙️ Configuração

### application.yml

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      chat:
        options:
          model: gpt-4-turbo-preview
          temperature: 0.7
          max-tokens: 2000
    
    # Configurações do MCP Server
    mcp:
      server:
        enabled: true
        port: 8081
        tool-discovery:
          enabled: true
          base-packages:
            - com.chatbank.service  # Pacote onde estão as @Tool
```

### Variáveis de Ambiente

```bash
export OPENAI_API_KEY=sk-your-api-key-here
```

## 🔧 Como Funciona

### 1. Descoberta Automática

O MCP Server escaneia os pacotes configurados (`com.chatbank.service`) e descobre automaticamente todos os métodos anotados com `@Tool`:

```java
@Component
public class BankingTools {
    
    @Tool(description = "Consulta o saldo da conta")
    public String consultarSaldo(String accountNumber, String branchCode) {
        // implementação
    }
}
```

### 2. Registro de Ferramentas

O MCP Server registra cada ferramenta com:
- Nome do método
- Descrição (do atributo `description`)
- Parâmetros esperados (inferidos da assinatura do método)
- Tipo de retorno

### 3. Exposição via MCP

As ferramentas são expostas na porta 8081 (configurável) usando o protocolo MCP, permitindo que clientes MCP se conectem e executem as ferramentas.

### 4. Integração com Spring AI ChatClient

O ChatClient do Spring AI pode usar automaticamente as ferramentas registradas:

```java
@RestController
public class ChatController {
    
    private final ChatClient chatClient;
    
    @PostMapping("/chat")
    public String chat(@RequestBody String message) {
        return chatClient.prompt()
            .user(message)
            // MCP Server injeta automaticamente as tools
            .call()
            .content();
    }
}
```

## 🌐 Endpoints do MCP Server

Com o MCP Server habilitado, os seguintes endpoints ficam disponíveis:

| Endpoint | Descrição |
|----------|-----------|
| `http://localhost:8081/mcp/tools` | Lista todas as ferramentas disponíveis |
| `http://localhost:8081/mcp/tools/{toolName}` | Detalhes de uma ferramenta específica |
| `http://localhost:8081/mcp/execute` | Executa uma ferramenta |

### Exemplo: Listar Ferramentas

```bash
curl http://localhost:8081/mcp/tools
```

**Resposta:**
```json
{
  "tools": [
    {
      "name": "consultarSaldo",
      "description": "Consulta o saldo GERAL disponível na conta bancária",
      "parameters": {
        "accountNumber": "string",
        "branchCode": "string"
      },
      "returnType": "string"
    },
    {
      "name": "pagarBoleto",
      "description": "Paga um boleto bancário...",
      "parameters": {
        "linhaDigitavel": "string",
        "accountNumber": "string",
        "branchCode": "string",
        "cardId": "string",
        "senhaTransacional": "string"
      }
    }
    // ... outras 7 ferramentas
  ]
}
```

## 🚀 Ferramentas Expostas via MCP

O MCP Server expõe automaticamente as 9 ferramentas do `BankingTools`:

### Consultas (6 ferramentas)
1. `consultarSaldo`
2. `consultarSaldoNumerico`
3. `consultarBoletosDDA`
4. `consultarBoletosDDAPendentes`
5. `consultarDetalhesdaConta`
6. `verificarSaldoParaBoletos`

### Pagamentos (3 ferramentas)
7. `pagarBoleto`
8. `pagarPixComChave`
9. `pagarPixCopiaCola`

## 🔌 Clientes que podem se conectar

Com o MCP Server habilitado, os seguintes clientes podem se conectar:

- 🤖 **Claude Desktop** (Anthropic)
- 💬 **ChatGPT** (via plugins)
- 🦜 **LangChain** (framework Python/JS)
- 🔗 **Qualquer cliente MCP** compatível

## 📊 Benefícios do MCP

### 1. Padronização
- ✅ Protocolo padrão da indústria
- ✅ Interoperabilidade entre frameworks
- ✅ Fácil integração com diferentes IAs

### 2. Descoberta Automática
- ✅ Ferramentas descobertas automaticamente
- ✅ Não precisa registrar manualmente
- ✅ Schema gerado automaticamente

### 3. Type Safety
- ✅ Tipos Java mapeados para JSON Schema
- ✅ Validação automática de parâmetros
- ✅ Documentação gerada dos JavaDocs

### 4. Escalabilidade
- ✅ Adicione novas ferramentas com @Tool
- ✅ MCP Server detecta automaticamente
- ✅ Sem configuração adicional necessária

## 🧪 Testando o MCP Server

### 1. Iniciar a Aplicação

```bash
mvn spring-boot:run
```

**Logs esperados:**
```
INFO  MCP Server iniciado na porta 8081
INFO  Descobertas 9 ferramentas em com.chatbank.service
INFO  Ferramentas registradas: [consultarSaldo, pagarBoleto, ...]
```

### 2. Verificar Ferramentas Disponíveis

```bash
curl http://localhost:8081/mcp/tools | jq
```

### 3. Testar uma Ferramenta

```bash
curl -X POST http://localhost:8081/mcp/execute \
  -H "Content-Type: application/json" \
  -d '{
    "tool": "consultarSaldo",
    "parameters": {
      "accountNumber": "12345-6",
      "branchCode": "0001"
    }
  }'
```

## 🔒 Segurança do MCP Server

### Recomendações:

1. **Autenticação**: Adicione autenticação ao MCP Server
2. **Rate Limiting**: Limite requisições por IP/usuário
3. **Firewall**: Exponha apenas para redes confiáveis
4. **HTTPS**: Use TLS para comunicação segura
5. **Logs**: Monitore todas as execuções de ferramentas

### Exemplo de Configuração de Segurança:

```yaml
spring:
  ai:
    mcp:
      server:
        enabled: true
        port: 8081
        security:
          enabled: true
          api-key: ${MCP_API_KEY}
          allowed-origins:
            - https://trusted-client.com
```

## 📚 Próximos Passos

1. ✅ Configurar chave da OpenAI
2. ✅ Executar `mvn clean install`
3. ✅ Iniciar aplicação
4. ✅ Verificar logs do MCP Server
5. ✅ Testar endpoints MCP
6. ✅ Integrar com cliente MCP (Claude, GPT, etc.)

## 🆘 Troubleshooting

### Erro: "Cannot resolve @Tool"

**Solução**: Execute `mvn clean install` para baixar dependências do repositório snapshot.

### MCP Server não inicia

**Verifique**:
1. Porta 8081 está disponível?
2. Configuração está correta no application.yml?
3. Há erros nos logs?

### Ferramentas não são descobertas

**Verifique**:
1. Classe tem anotação `@Component`?
2. Métodos têm anotação `@Tool`?
3. Pacote está em `base-packages`?
4. Classe está sendo escaneada pelo Spring?

## 🎉 Conclusão

O MCP Server transforma seu sistema bancário em um conjunto de ferramentas padronizadas que qualquer assistente de IA compatível com MCP pode usar!

**Agora seu sistema está pronto para IA de próxima geração! 🚀**

