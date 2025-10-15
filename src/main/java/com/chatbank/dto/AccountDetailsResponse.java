package com.chatbank.dto;

import java.util.List;

/**
 * Record para resposta de detalhes da conta.
 * 
 * @param accountNumber   Número da conta
 * @param branchCode      Código da agência
 * @param accountHolder   Nome do titular da conta
 * @param accountType     Tipo da conta (CHECKING, SAVINGS, etc)
 * @param currentBalance  Lista de saldos com diferentes tipos
 * @param status          Status da conta (ACTIVE, BLOCKED, CLOSED)
 */
public record AccountDetailsResponse(
        String accountNumber,
        String branchCode,
        String accountHolder,
        String accountType,
        List<CurrentBalance> currentBalance,
        String status
) {
}

