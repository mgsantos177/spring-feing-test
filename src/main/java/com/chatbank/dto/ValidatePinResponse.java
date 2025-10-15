package com.chatbank.dto;

/**
 * Record para resposta de validação de senha transacional.
 * 
 * @param valid             Se a senha é válida
 * @param remainingAttempts Tentativas restantes antes de bloquear
 * @param blocked           Se o cartão/senha foi bloqueado
 * @param message           Mensagem adicional
 */
public record ValidatePinResponse(
        Boolean valid,
        Integer remainingAttempts,
        Boolean blocked,
        String message
) {
}

