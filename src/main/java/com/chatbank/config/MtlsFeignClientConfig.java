package com.chatbank.config;

import feign.Client;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.InputStream;
import java.security.KeyStore;

/**
 * Configuração customizada para Feign Client com suporte a mTLS (Mutual TLS).
 * 
 * Esta classe configura um cliente HTTP personalizado para o OpenFeign que utiliza
 * certificados cliente (keystore) e certificados de confiança (truststore) para
 * estabelecer conexões seguras usando autenticação mútua TLS.
 */
@Slf4j
@Configuration
public class MtlsFeignClientConfig {

    @Value("${mtls.keystore.path}")
    private String keystorePath;

    @Value("${mtls.keystore.password}")
    private String keystorePassword;

    @Value("${mtls.keystore.type}")
    private String keystoreType;

    @Value("${mtls.truststore.path}")
    private String truststorePath;

    @Value("${mtls.truststore.password}")
    private String truststorePassword;

    @Value("${mtls.truststore.type}")
    private String truststoreType;

    /**
     * Cria e configura um Feign Client com suporte a mTLS.
     * 
     * Este método configura:
     * 1. KeyStore - Contém o certificado e chave privada do cliente para autenticação
     * 2. TrustStore - Contém os certificados das autoridades certificadoras confiáveis
     * 3. SSLContext - Contexto SSL configurado com KeyManager e TrustManager
     * 4. HttpClient - Cliente HTTP (Apache HttpClient ou OkHttp) configurado com o SSLContext
     * 
     * @return Client configurado com mTLS
     */
    @Bean
    public Client feignClient() {
        try {
            // ========================================================================
            // PASSO 1: Carregar o KeyStore (certificado e chave privada do cliente)
            // ========================================================================
            // O KeyStore contém o certificado digital e a chave privada do cliente
            // que serão usados para autenticação no servidor (lado cliente do mTLS)
            
            KeyStore keyStore = KeyStore.getInstance(keystoreType);
            try (InputStream keystoreInputStream = getClass().getClassLoader()
                    .getResourceAsStream(keystorePath.replace("classpath:", ""))) {
                
                if (keystoreInputStream == null) {
                    throw new IllegalArgumentException("Keystore não encontrado: " + keystorePath);
                }
                
                // Carrega o keystore com a senha
                keyStore.load(keystoreInputStream, keystorePassword.toCharArray());
            }

            // Inicializa o KeyManagerFactory com o keystore carregado
            KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(
                    KeyManagerFactory.getDefaultAlgorithm());
            keyManagerFactory.init(keyStore, keystorePassword.toCharArray());

            // ========================================================================
            // PASSO 2: Carregar o TrustStore (certificados das CAs confiáveis)
            // ========================================================================
            // O TrustStore contém os certificados das Autoridades Certificadoras (CA)
            // que o cliente confia para validar o certificado do servidor
            
            KeyStore trustStore = KeyStore.getInstance(truststoreType);
            try (InputStream truststoreInputStream = getClass().getClassLoader()
                    .getResourceAsStream(truststorePath.replace("classpath:", ""))) {
                
                if (truststoreInputStream == null) {
                    throw new IllegalArgumentException("Truststore não encontrado: " + truststorePath);
                }
                
                // Carrega o truststore com a senha
                trustStore.load(truststoreInputStream, truststorePassword.toCharArray());
            }

            // Inicializa o TrustManagerFactory com o truststore carregado
            TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(
                    TrustManagerFactory.getDefaultAlgorithm());
            trustManagerFactory.init(trustStore);

            // ========================================================================
            // PASSO 3: Criar e configurar o SSLContext
            // ========================================================================
            // O SSLContext é configurado com os KeyManagers e TrustManagers
            // para estabelecer conexões SSL/TLS com autenticação mútua
            
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(
                    keyManagerFactory.getKeyManagers(),    // Gerenciadores de chave para autenticação do cliente
                    trustManagerFactory.getTrustManagers(), // Gerenciadores de confiança para validação do servidor
                    null                                     // SecureRandom (null usa o padrão do sistema)
            );

            // ========================================================================
            // PASSO 4: Configurar o HttpClient com o SSLContext
            // ========================================================================
            // Aqui você pode escolher entre diferentes implementações de cliente HTTP:
            
            // OPÇÃO A: Usando Apache HttpClient (recomendado para produção)
            // Adicione a dependência: org.apache.httpcomponents.client5:httpclient5
            /*
            org.apache.hc.client5.http.impl.classic.CloseableHttpClient httpClient = 
                org.apache.hc.client5.http.impl.classic.HttpClients.custom()
                    .setConnectionManager(
                        org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder.create()
                            .setSSLSocketFactory(
                                org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder.create()
                                    .setSslContext(sslContext)
                                    .build()
                            )
                            .build()
                    )
                    .build();
            
            return new feign.httpclient.ApacheHttp5Client(httpClient);
            */

            // OPÇÃO B: Usando OkHttpClient
            // Adicione a dependência: io.github.openfeign:feign-okhttp
            /*
            okhttp3.OkHttpClient okHttpClient = new okhttp3.OkHttpClient.Builder()
                    .sslSocketFactory(
                        sslContext.getSocketFactory(),
                        (javax.net.ssl.X509TrustManager) trustManagerFactory.getTrustManagers()[0]
                    )
                    .build();
            
            return new feign.okhttp.OkHttpClient(okHttpClient);
            */

            // OPÇÃO C: Usando o cliente padrão do Feign (feign.Client.Default)
            // Esta é uma implementação básica usando HttpsURLConnection do Java
            return new Client.Default(
                    sslContext.getSocketFactory(),
                    null // HostnameVerifier (null usa o verificador padrão)
            );

        } catch (Exception e) {
            log.error("Erro ao configurar Feign Client com mTLS", e);
            throw new RuntimeException("Falha ao configurar mTLS para Feign Client", e);
        }
    }

    /**
     * EXEMPLO DE USO:
     * 
     * Para usar este cliente Feign configurado com mTLS em um FeignClient específico,
     * anote sua interface Feign da seguinte forma:
     * 
     * <pre>
     * {@code
     * @FeignClient(
     *     name = "exemplo-api",
     *     url = "${api.exemplo.url}",
     *     configuration = MtlsFeignClientConfig.class
     * )
     * public interface ExemploClient {
     *     @GetMapping("/endpoint")
     *     ResponseEntity<String> chamarEndpoint();
     * }
     * }
     * </pre>
     * 
     * IMPORTANTE:
     * 1. Certifique-se de que os arquivos keystore.p12 e truststore.jks estão em src/main/resources
     * 2. Configure as senhas corretas no application.yml
     * 3. O servidor remoto também deve estar configurado para mTLS
     * 4. Os certificados devem ser válidos e não expirados
     */
}

