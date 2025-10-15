package com.chatbank.dto;

/**
 * Record para requisição de validação de senha transacional.
 * 
 * @param cardId            ID do cartão associado à conta
 * @param pin               Senha transacional (PIN)
 * @param transactionType   Tipo da transação (PAYMENT, TRANSFER, WITHDRAWAL)
 */
public record ValidatePinRequest(
        String cardId,
        String pin,
        String transactionType
) {
}

