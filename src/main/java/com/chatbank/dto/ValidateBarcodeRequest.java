package com.chatbank.dto;

/**
 * Record para requisição de validação de código de barras.
 * 
 * @param barcode Código de barras do boleto (47 ou 48 dígitos)
 */
public record ValidateBarcodeRequest(
        String barcode
) {
}

