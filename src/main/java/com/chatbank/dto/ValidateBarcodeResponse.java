package com.chatbank.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Record para resposta de validação de código de barras.
 * 
 * @param valid          Se o código de barras é válido
 * @param barcode        Código de barras validado
 * @param amount         Valor do boleto
 * @param dueDate        Data de vencimento
 * @param beneficiary    Nome do beneficiário
 * @param payerDocument  Documento do pagador
 * @param message        Mensagem adicional (ex: boleto vencido)
 */
public record ValidateBarcodeResponse(
        Boolean valid,
        String barcode,
        BigDecimal amount,
        LocalDate dueDate,
        String beneficiary,
        String payerDocument,
        String message
) {
}

