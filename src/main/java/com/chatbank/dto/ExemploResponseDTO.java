package com.chatbank.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Exemplo de DTO para respostas.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExemploResponseDTO {
    
    private String id;
    private String mensagem;
    private String status;
    private LocalDateTime timestamp;
}

