package com.chatbank.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import feign.RequestInterceptor;

/**
 * Configuração global do Feign.
 * 
 * Esta classe fornece configurações alternativas para casos específicos,
 * como evitar a aplicação do FeignAuthInterceptor no AuthClient.
 */
@Configuration
public class FeignConfig {

    /**
     * Configuração para clientes Feign que NÃO devem usar o interceptor de autenticação.
     * 
     * Use esta configuração no AuthClient para evitar dependência circular:
     * 
     * <pre>
     * {@code
     * @FeignClient(
     *     name = "auth-client",
     *     url = "${api.auth.url}",
     *     configuration = {MtlsFeignClientConfig.class, FeignConfig.NoAuthInterceptorConfig.class}
     * )
     * public interface AuthClient {
     *     // ...
     * }
     * }
     * </pre>
     * 
     * IMPORTANTE: Esta configuração deve ser usada APENAS no AuthClient.
     * Outros clientes devem usar o FeignAuthInterceptor normalmente.
     */
    @Configuration
    public static class NoAuthInterceptorConfig {
        
        /**
         * Retorna um interceptor vazio que não faz nada.
         * 
         * Quando configurado em um FeignClient específico, este interceptor
         * substituirá o FeignAuthInterceptor global apenas para aquele cliente.
         */
        @Bean
        public RequestInterceptor noOpInterceptor() {
            return requestTemplate -> {
                // Não adiciona nenhum header de autenticação
                // O AuthClient usa apenas mTLS, sem Bearer token
            };
        }
    }

    /**
     * ALTERNATIVA: Modificar o FeignAuthInterceptor para detectar o AuthClient
     * 
     * Em vez de usar uma configuração separada, você pode modificar o
     * FeignAuthInterceptor para verificar a URL e pular o endpoint de autenticação:
     * 
     * <pre>
     * {@code
     * @Override
     * public void apply(RequestTemplate template) {
     *     // Pula o interceptor para o endpoint de autenticação
     *     if (template.url().contains("/issue-token-id")) {
     *         return;
     *     }
     *     
     *     // Adiciona token para outros endpoints
     *     String token = authService.getValidToken();
     *     template.header("Authorization", "Bearer " + token);
     * }
     * }
     * </pre>
     * 
     * Esta abordagem tem prós e contras:
     * 
     * PRÓS:
     * - Não precisa configurar cada FeignClient separadamente
     * - Centralizando a lógica em um único lugar
     * 
     * CONTRAS:
     * - Acopla a lógica do interceptor a URLs específicas
     * - Menos flexível se você tiver múltiplos endpoints de autenticação
     */
}

