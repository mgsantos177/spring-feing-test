package com.chatbank.dto;

/**
 * Record para requisição de validação de chave Pix.
 * 
 * @param pixKey     Chave Pix (CPF, CNPJ, email, telefone, chave aleatória)
 * @param pixKeyType Tipo da chave (CPF, CNPJ, EMAIL, PHONE, EVP)
 */
public record ValidatePixKeyRequest(
        String pixKey,
        String pixKeyType
) {
}

