package com.chatbank.dto;

/**
 * Record para resposta contendo o token de acesso.
 * 
 * @param accessToken Token de acesso JWT ou Bearer
 * @param expiresIn   Tempo de expiração em segundos
 */
public record TokenResponse(
        String accessToken,
        Long expiresIn
) {
}

