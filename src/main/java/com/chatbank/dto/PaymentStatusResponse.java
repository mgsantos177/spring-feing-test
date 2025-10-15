package com.chatbank.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Record para resposta de consulta de status de pagamento.
 * 
 * @param paymentId         ID do pagamento
 * @param status            Status atual (PENDING, PROCESSING, COMPLETED, FAILED, CANCELLED)
 * @param paymentType       Tipo de pagamento (BOLETO, PIX, TED, DOC)
 * @param amount            Valor do pagamento
 * @param createdAt         Data/hora de criação
 * @param processedAt       Data/hora de processamento
 * @param errorCode         Código de erro (se houver)
 * @param errorMessage      Mensagem de erro (se houver)
 */
public record PaymentStatusResponse(
        String paymentId,
        String status,
        String paymentType,
        BigDecimal amount,
        LocalDateTime createdAt,
        LocalDateTime processedAt,
        String errorCode,
        String errorMessage
) {
}

