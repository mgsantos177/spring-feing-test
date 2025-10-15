package com.chatbank.service;

import com.chatbank.client.AuthClient;
import com.chatbank.dto.AuthRequest;
import com.chatbank.dto.TokenResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Serviço responsável por gerenciar a autenticação e o ciclo de vida dos tokens.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthClient authClient;

    @Value("${api.auth.client-id}")
    private String clientId;

    @Value("${api.auth.client-secret}")
    private String clientSecret;

    // ========================================================================
    // CACHE DE TOKEN (Variáveis para armazenar token e expiração)
    // ========================================================================
    // TODO: Em produção, considere usar um cache distribuído como Redis
    // para ambientes com múltiplas instâncias da aplicação
    
    /**
     * Token de acesso armazenado em cache.
     * Inicialmente null, será populado na primeira chamada.
     */
    private String cachedToken;

    /**
     * Data/hora em que o token atual expira.
     * Usado para verificar se precisamos obter um novo token.
     */
    private LocalDateTime tokenExpirationTime;

    /**
     * Obtém um token de acesso válido.
     * 
     * Lógica de cache:
     * 1. Verifica se já existe um token em cache
     * 2. Verifica se o token ainda é válido (não expirou)
     * 3. Se o token estiver expirado ou não existir, solicita um novo token
     * 4. Armazena o novo token e calcula sua data de expiração
     * 5. Retorna o token válido
     * 
     * IMPORTANTE: Para melhorar a segurança, renove o token alguns segundos
     * ANTES da expiração real (ex: 30-60 segundos antes) para evitar race conditions.
     * 
     * @return Token de acesso válido
     */
    public String getValidToken() {
        // ====================================================================
        // VERIFICAÇÃO DE CACHE
        // ====================================================================
        // Verifica se temos um token em cache E se ele ainda não expirou
        if (cachedToken != null && tokenExpirationTime != null) {
            LocalDateTime now = LocalDateTime.now();
            
            // Se o token ainda é válido (não expirou), retorna o token em cache
            if (now.isBefore(tokenExpirationTime)) {
                log.debug("Retornando token em cache. Expira em: {}", tokenExpirationTime);
                return cachedToken;
            } else {
                log.info("Token em cache expirou em: {}. Solicitando novo token.", tokenExpirationTime);
            }
        } else {
            log.info("Nenhum token em cache. Solicitando novo token.");
        }

        // ====================================================================
        // OBTENÇÃO DE NOVO TOKEN
        // ====================================================================
        // Se chegamos aqui, significa que não temos token ou ele expirou
        // Solicita um novo token através do AuthClient
        
        try {
            log.info("Chamando AuthClient para obter novo token");
            
            AuthRequest request = new AuthRequest(clientId, clientSecret);
            TokenResponse response = authClient.issueToken(request);

            // ================================================================
            // ATUALIZAÇÃO DO CACHE
            // ================================================================
            // Armazena o novo token
            cachedToken = response.accessToken();
            
            // Calcula quando o token vai expirar
            // expiresIn vem em segundos, então adicionamos esse tempo à hora atual
            // MELHORIA: Subtraia 30-60 segundos para renovar antes da expiração real
            tokenExpirationTime = LocalDateTime.now().plusSeconds(response.expiresIn());
            
            log.info("Novo token obtido com sucesso. Expira em: {}", tokenExpirationTime);
            
            return cachedToken;

        } catch (Exception e) {
            log.error("Erro ao obter token de autenticação", e);
            
            // ================================================================
            // TRATAMENTO DE ERRO
            // ================================================================
            // Se falhar ao obter novo token, limpa o cache para forçar
            // uma nova tentativa na próxima chamada
            cachedToken = null;
            tokenExpirationTime = null;
            
            throw new RuntimeException("Falha ao obter token de autenticação", e);
        }
    }

    /**
     * Invalida o token em cache, forçando a obtenção de um novo token
     * na próxima chamada a getValidToken().
     * 
     * Útil quando:
     * - Recebemos um erro 401 (Unauthorized) em uma chamada de API
     * - Queremos forçar a renovação do token por algum motivo específico
     * - Em testes, quando precisamos limpar o estado
     */
    public void invalidateToken() {
        log.info("Invalidando token em cache");
        cachedToken = null;
        tokenExpirationTime = null;
    }

    /**
     * MELHORIAS SUGERIDAS PARA PRODUÇÃO:
     * 
     * 1. CACHE DISTRIBUÍDO:
     *    - Use Redis ou outro cache distribuído para compartilhar tokens
     *      entre múltiplas instâncias da aplicação
     *    - Evita que cada instância faça sua própria chamada de autenticação
     * 
     * 2. RENOVAÇÃO ANTECIPADA:
     *    - Renove o token 30-60 segundos ANTES da expiração real
     *    - Evita race conditions onde o token expira durante uma requisição
     *    - Exemplo: tokenExpirationTime = now.plusSeconds(expiresIn - 60)
     * 
     * 3. SINCRONIZAÇÃO:
     *    - Use sincronização (synchronized) ou locks para evitar múltiplas
     *      threads solicitando tokens simultaneamente
     *    - Especialmente importante no startup da aplicação
     * 
     * 4. RETRY COM BACKOFF:
     *    - Implemente retry com backoff exponencial em caso de falha
     *    - Use @Retryable do Spring ou resilience4j
     * 
     * 5. MÉTRICAS E MONITORAMENTO:
     *    - Adicione métricas para monitorar:
     *      * Número de renovações de token
     *      * Tempo de resposta do endpoint de autenticação
     *      * Taxa de falhas na autenticação
     *    - Use Micrometer/Prometheus para expor métricas
     * 
     * 6. CIRCUIT BREAKER:
     *    - Use um circuit breaker (resilience4j) para proteger contra
     *      falhas em cascata se o serviço de autenticação ficar indisponível
     */
}

