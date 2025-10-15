package com.chatbank.dto;

import java.math.BigDecimal;

/**
 * Record para resposta de decodificação de Pix Copia e Cola.
 * 
 * @param valid             Se o código é válido
 * @param pixKey            Chave Pix do destinatário
 * @param pixKeyType        Tipo da chave
 * @param accountHolder     Nome do destinatário
 * @param accountHolderDocument Documento do destinatário
 * @param amount            Valor (pode ser null para Pix sem valor definido)
 * @param description       Descrição/mensagem do Pix
 * @param transactionId     ID da transação Pix
 * @param message           Mensagem adicional
 */
public record DecodePixResponse(
        Boolean valid,
        String pixKey,
        String pixKeyType,
        String accountHolder,
        String accountHolderDocument,
        BigDecimal amount,
        String description,
        String transactionId,
        String message
) {
}

