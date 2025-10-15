package com.chatbank.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Exemplo de DTO para requisições.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExemploRequestDTO {
    
    private String id;
    private String nome;
    private String descricao;
}

