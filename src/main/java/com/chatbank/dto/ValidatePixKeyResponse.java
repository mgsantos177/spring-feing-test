package com.chatbank.dto;

/**
 * Record para resposta de validação de chave Pix.
 * 
 * @param valid             Se a chave é válida
 * @param pixKey            Chave Pix validada
 * @param pixKeyType        Tipo da chave
 * @param accountHolder     Nome do titular da conta de destino
 * @param accountHolderDocument Documento do titular (CPF/CNPJ)
 * @param bankName          Nome do banco de destino
 * @param bankCode          Código ISPB do banco
 * @param message           Mensagem adicional
 */
public record ValidatePixKeyResponse(
        Boolean valid,
        String pixKey,
        String pixKeyType,
        String accountHolder,
        String accountHolderDocument,
        String bankName,
        String bankCode,
        String message
) {
}

