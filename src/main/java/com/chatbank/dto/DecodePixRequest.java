package com.chatbank.dto;

/**
 * Record para requisição de decodificação de Pix Copia e Cola.
 * 
 * @param pixCopyPaste Código Pix Copia e Cola (QR Code em texto)
 */
public record DecodePixRequest(
        String pixCopyPaste
) {
}

