package com.chatbank.client;

import com.chatbank.config.MtlsFeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Exemplo de Feign Client configurado com mTLS.
 * 
 * Este cliente utiliza a configuração de MtlsFeignClientConfig para
 * estabelecer conexões seguras com autenticação mútua TLS.
 */
@FeignClient(
    name = "exemplo-api",
    url = "${api.exemplo.url:https://api.exemplo.com}",
    configuration = MtlsFeignClientConfig.class
)
public interface ExemploApiClient {

    /**
     * Exemplo de chamada GET a uma API externa usando mTLS.
     * 
     * @param id Identificador do recurso
     * @return String com a resposta da API
     */
    @GetMapping("/api/v1/recursos/{id}")
    String buscarRecurso(@PathVariable("id") String id);
}

