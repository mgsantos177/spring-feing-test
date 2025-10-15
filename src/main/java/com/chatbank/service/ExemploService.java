package com.chatbank.service;

import com.chatbank.client.ExemploApiClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Exemplo de serviço que utiliza o Feign Client com mTLS.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExemploService {

    private final ExemploApiClient exemploApiClient;

    /**
     * Método exemplo que utiliza o cliente Feign configurado com mTLS.
     * 
     * @param id Identificador do recurso
     * @return Resposta da API externa
     */
    public String buscarRecursoPorId(String id) {
        log.info("Buscando recurso com ID: {}", id);
        
        try {
            String resultado = exemploApiClient.buscarRecurso(id);
            log.info("Recurso encontrado com sucesso");
            return resultado;
        } catch (Exception e) {
            log.error("Erro ao buscar recurso: {}", e.getMessage(), e);
            throw e;
        }
    }
}

