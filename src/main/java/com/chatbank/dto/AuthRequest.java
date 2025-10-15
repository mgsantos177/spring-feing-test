package com.chatbank.dto;

/**
 * Record para requisição de autenticação.
 * 
 * @param clientId     Identificador do cliente
 * @param clientSecret Segredo do cliente para autenticação
 */
public record AuthRequest(
        String clientId,
        String clientSecret
) {
}

