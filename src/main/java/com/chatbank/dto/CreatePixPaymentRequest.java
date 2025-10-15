package com.chatbank.dto;

import java.math.BigDecimal;

/**
 * Record para requisição de criação de pagamento Pix.
 * 
 * @param pixKey            Chave Pix do destinatário
 * @param pixKeyType        Tipo da chave
 * @param amount            Valor do pagamento
 * @param accountNumber     Número da conta debitante
 * @param branchCode        Código da agência
 * @param description       Descrição/mensagem do Pix
 */
public record CreatePixPaymentRequest(
        String pixKey,
        String pixKeyType,
        BigDecimal amount,
        String accountNumber,
        String branchCode,
        String description
) {
}

