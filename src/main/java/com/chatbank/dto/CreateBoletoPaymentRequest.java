package com.chatbank.dto;

import java.math.BigDecimal;

/**
 * Record para requisição de criação de pagamento de boleto.
 * 
 * @param barcode           Código de barras do boleto
 * @param amount            Valor do pagamento
 * @param accountNumber     Número da conta debitante
 * @param branchCode        Código da agência
 * @param description       Descrição do pagamento
 */
public record CreateBoletoPaymentRequest(
        String barcode,
        BigDecimal amount,
        String accountNumber,
        String branchCode,
        String description
) {
}

