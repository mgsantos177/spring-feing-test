package com.chatbank.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Record para informações de Boleto DDA (Débito Direto Autorizado).
 * 
 * @param boletoId        Identificador único do boleto
 * @param barcode         Código de barras do boleto
 * @param dueDate         Data de vencimento
 * @param amount          Valor do boleto
 * @param beneficiary     Nome do beneficiário (quem vai receber)
 * @param payerDocument   CPF/CNPJ do pagador
 * @param status          Status do boleto (PENDING, PAID, EXPIRED, CANCELLED)
 * @param registeredDate  Data de registro no DDA
 */
public record BoletoDDA(
        String boletoId,
        String barcode,
        LocalDate dueDate,
        BigDecimal amount,
        String beneficiary,
        String payerDocument,
        String status,
        LocalDate registeredDate
) {
}

