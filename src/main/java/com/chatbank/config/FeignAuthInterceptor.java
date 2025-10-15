package com.chatbank.config;

import com.chatbank.service.AuthService;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Interceptor para adicionar automaticamente o token de autenticação
 * no cabeçalho Authorization de todas as requisições Feign.
 * 
 * Este interceptor:
 * 1. Obtém um token válido do AuthService (usando cache quando possível)
 * 2. Adiciona o token no header Authorization como Bearer token
 * 3. É aplicado automaticamente a todas as requisições Feign (exceto AuthClient)
 * 
 * IMPORTANTE: Este interceptor está anotado com @Component, o que significa que
 * será aplicado GLOBALMENTE a todos os Feign Clients. O AuthClient usa uma
 * configuração específica (NoAuthInterceptorConfig) para evitar este interceptor
 * e prevenir dependência circular.
 * 
 * ALTERNATIVA: Se preferir aplicar o interceptor apenas em clientes específicos,
 * remova a anotação @Component e configure-o explicitamente em cada @FeignClient.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeignAuthInterceptor implements RequestInterceptor {

    private final AuthService authService;

    /**
     * Método chamado antes de cada requisição Feign ser executada.
     * 
     * @param template Template da requisição onde podemos adicionar headers,
     *                 query params, body, etc.
     */
    @Override
    public void apply(RequestTemplate template) {
        // ====================================================================
        // OBTENÇÃO DO TOKEN
        // ====================================================================
        // Obtém um token válido através do AuthService
        // O AuthService gerencia o cache e renovação automática dos tokens
        
        try {
            log.debug("Aplicando token de autenticação à requisição: {} {}", 
                     template.method(), template.url());
            
            String token = authService.getValidToken();

            // ================================================================
            // ADIÇÃO DO TOKEN NO HEADER
            // ================================================================
            // Adiciona o token no header Authorization usando o formato Bearer
            // Formato: Authorization: Bearer <token>
            
            template.header("Authorization", "Bearer " + token);
            
            log.debug("Token adicionado com sucesso ao header Authorization");

        } catch (Exception e) {
            log.error("Erro ao adicionar token de autenticação na requisição", e);
            
            // ================================================================
            // TRATAMENTO DE ERRO
            // ================================================================
            // Se não conseguirmos obter um token, a requisição falhará
            // O Feign lançará uma exceção que pode ser tratada pelo
            // GlobalExceptionHandler ou por um ErrorDecoder customizado
            
            throw new RuntimeException("Falha ao adicionar autenticação na requisição Feign", e);
        }
    }

    /**
     * NOTAS DE IMPLEMENTAÇÃO:
     * 
     * 1. APLICAÇÃO SELETIVA:
     *    - Por padrão, este interceptor é aplicado a TODOS os Feign Clients
     *    - Se você precisar que apenas alguns clients usem este interceptor,
     *      remova @Component e configure-o explicitamente em cada @FeignClient:
     *      
     *      @FeignClient(
     *          name = "exemplo-api",
     *          configuration = FeignAuthInterceptorConfig.class
     *      )
     *      
     *      Onde FeignAuthInterceptorConfig é uma classe @Configuration que
     *      define este interceptor como @Bean
     * 
     * 2. EXCLUSÃO DO AUTH CLIENT:
     *    - IMPORTANTE: Este interceptor NÃO deve ser aplicado ao AuthClient
     *      (que obtém o token), caso contrário teremos uma dependência circular
     *    - Para excluir o AuthClient deste interceptor, você pode:
     *      a) Verificar a URL no template e pular se for o endpoint de autenticação
     *      b) Criar uma configuração específica para o AuthClient sem interceptor
     * 
     * 3. HEADERS ADICIONAIS:
     *    - Além do Authorization, você pode adicionar outros headers aqui:
     *      * Content-Type
     *      * Accept
     *      * Custom headers (X-Client-Id, X-Request-Id, etc.)
     * 
     * 4. RETRY EM CASO DE 401:
     *    - Se uma requisição retornar 401 (Unauthorized), pode ser que o token
     *      tenha expirado durante a requisição
     *    - Implemente um ErrorDecoder customizado para invalidar o token e
     *      tentar novamente com um novo token
     * 
     * Exemplo de verificação para evitar o AuthClient:
     * 
     * if (template.url().contains("/issue-token-id")) {
     *     log.debug("Pulando interceptor para endpoint de autenticação");
     *     return;
     * }
     */
}

