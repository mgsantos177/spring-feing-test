# Guia de Certificados para mTLS

Este documento explica como gerar certificados para testes de mTLS (Mutual TLS Authentication).

## 🔐 Gerando Certificados para Testes

### 1. Criar uma Autoridade Certificadora (CA) para testes

```bash
# Gerar chave privada da CA
openssl genrsa -out ca-key.pem 4096

# Gerar certificado da CA (válido por 365 dias)
openssl req -new -x509 -days 365 -key ca-key.pem -out ca-cert.pem \
  -subj "/C=BR/ST=SP/L=Sao Paulo/O=Chatbank/OU=Dev/CN=Chatbank CA"
```

### 2. Criar certificado do Cliente

```bash
# Gerar chave privada do cliente
openssl genrsa -out client-key.pem 4096

# Criar requisição de assinatura de certificado (CSR)
openssl req -new -key client-key.pem -out client-csr.pem \
  -subj "/C=BR/ST=SP/L=Sao Paulo/O=Chatbank/OU=Dev/CN=chatbank-client"

# Assinar o certificado do cliente com a CA
openssl x509 -req -days 365 -in client-csr.pem \
  -CA ca-cert.pem -CAkey ca-key.pem -CAcreateserial \
  -out client-cert.pem
```

### 3. Criar Keystore PKCS12 (.p12)

```bash
# Combinar certificado e chave privada em um keystore PKCS12
openssl pkcs12 -export -out keystore.p12 \
  -inkey client-key.pem \
  -in client-cert.pem \
  -certfile ca-cert.pem \
  -password pass:changeit
```

### 4. Criar Truststore JKS (.jks)

```bash
# Importar certificado da CA para o truststore
keytool -import -alias ca -file ca-cert.pem \
  -keystore truststore.jks \
  -storepass changeit \
  -noprompt
```

### 5. Verificar os certificados criados

```bash
# Ver conteúdo do keystore PKCS12
keytool -list -v -keystore keystore.p12 -storepass changeit -storetype PKCS12

# Ver conteúdo do truststore JKS
keytool -list -v -keystore truststore.jks -storepass changeit
```

## 📁 Estrutura de Arquivos Gerados

Após executar os comandos acima, você terá:

```
ca-key.pem          # Chave privada da CA (não compartilhar!)
ca-cert.pem         # Certificado da CA
client-key.pem      # Chave privada do cliente
client-cert.pem     # Certificado do cliente
client-csr.pem      # Requisição de certificado (pode ser deletado após uso)
keystore.p12        # Keystore com certificado e chave do cliente
truststore.jks      # Truststore com certificado da CA
```

## 🔧 Configuração no Projeto

1. Copie `keystore.p12` e `truststore.jks` para `src/main/resources/`
2. Configure as senhas no `application.yml`
3. **IMPORTANTE**: Nunca faça commit dos arquivos de certificado em produção!

## 🔒 Segurança

### ⚠️ Para Desenvolvimento/Testes:
- Usar certificados auto-assinados é aceitável
- Senhas simples como "changeit" podem ser usadas

### 🛡️ Para Produção:
- Use certificados emitidos por uma CA confiável
- Armazene senhas em cofres seguros (Azure Key Vault, AWS Secrets Manager, etc.)
- Use variáveis de ambiente para senhas
- Implemente rotação de certificados
- Configure alertas para certificados próximos do vencimento
- Nunca faça commit de certificados ou senhas no controle de versão

## 🔄 Rotação de Certificados

Certificados têm data de validade. Em produção, implemente:

1. **Monitoramento**: Alerta quando certificados estiverem próximos do vencimento
2. **Processo de Renovação**: Pipeline automatizado para renovar certificados
3. **Deploy sem Downtime**: Atualize certificados sem parar a aplicação
4. **Backup**: Mantenha backups dos certificados anteriores

## 📚 Referências

- [OpenSSL Documentation](https://www.openssl.org/docs/)
- [Java Keytool Documentation](https://docs.oracle.com/en/java/javase/21/docs/specs/man/keytool.html)
- [Spring Boot SSL Configuration](https://docs.spring.io/spring-boot/docs/current/reference/html/howto.html#howto.webserver.configure-ssl)
- [OpenFeign Documentation](https://docs.spring.io/spring-cloud-openfeign/docs/current/reference/html/)

## 🧪 Testando a Configuração mTLS

Para testar se o mTLS está funcionando:

1. Configure um servidor que aceite mTLS
2. Execute a aplicação
3. Verifique nos logs se a conexão SSL foi estabelecida com sucesso
4. Em caso de erro, verifique:
   - Certificados estão no classpath
   - Senhas estão corretas
   - Certificados não expiraram
   - O servidor aceita o certificado do cliente

