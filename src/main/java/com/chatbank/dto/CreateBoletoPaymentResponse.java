package com.chatbank.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Record para resposta de criação de pagamento de boleto.
 * 
 * @param paymentId         ID único do pagamento
 * @param status            Status do pagamento (PENDING, PROCESSING, COMPLETED, FAILED)
 * @param barcode           Código de barras do boleto
 * @param amount            Valor do pagamento
 * @param createdAt         Data/hora de criação
 * @param authenticationCode Código de autenticação do pagamento
 * @param message           Mensagem adicional
 */
public record CreateBoletoPaymentResponse(
        String paymentId,
        String status,
        String barcode,
        BigDecimal amount,
        LocalDateTime createdAt,
        String authenticationCode,
        String message
) {
}

