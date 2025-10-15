package com.chatbank.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Record para resposta de criação de pagamento Pix.
 * 
 * @param paymentId         ID único do pagamento
 * @param status            Status (PENDING, PROCESSING, COMPLETED, FAILED)
 * @param pixKey            Chave Pix do destinatário
 * @param amount            Valor do pagamento
 * @param createdAt         Data/hora de criação
 * @param endToEndId        ID End-to-End do Pix
 * @param transactionId     ID da transação
 * @param message           Mensagem adicional
 */
public record CreatePixPaymentResponse(
        String paymentId,
        String status,
        String pixKey,
        BigDecimal amount,
        LocalDateTime createdAt,
        String endToEndId,
        String transactionId,
        String message
) {
}

