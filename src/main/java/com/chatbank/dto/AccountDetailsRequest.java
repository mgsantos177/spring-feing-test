package com.chatbank.dto;

/**
 * Record para requisição de detalhes da conta.
 * 
 * @param accountNumber Número da conta
 * @param branchCode    Código da agência
 */
public record AccountDetailsRequest(
        String accountNumber,
        String branchCode
) {
}

