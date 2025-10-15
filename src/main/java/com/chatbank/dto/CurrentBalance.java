package com.chatbank.dto;

import java.math.BigDecimal;

/**
 * Record para informações de saldo.
 * 
 * @param type      Tipo de saldo (GENERAL, AVAILABLE, BLOCKED, RESERVED)
 * @param amount    Valor do saldo
 * @param currency  Código da moeda (ex: BRL, USD)
 */
public record CurrentBalance(
        BalanceType type,
        BigDecimal amount,
        String currency
) {
}

