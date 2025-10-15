package com.chatbank.exception;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Handler global para tratamento de exceções.
 * 
 * Este handler captura e trata exceções lançadas pela aplicação,
 * retornando respostas padronizadas em formato JSON.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Trata exceções personalizadas da aplicação (ApiException).
     * 
     * @param ex Exceção da API
     * @return Resposta com detalhes do erro
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handleApiException(ApiException ex) {
        log.error("ApiException: {}", ex.getMessage(), ex);
        
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", ex.getStatusHttp());
        body.put("codigo", ex.getCodigo());
        body.put("mensagem", ex.getMessage());
        
        return ResponseEntity
                .status(ex.getStatusHttp())
                .body(body);
    }

    /**
     * Trata exceções do Feign Client (erros de comunicação com APIs externas).
     * 
     * O FeignException é lançado quando:
     * - A API externa retorna um erro HTTP (4xx ou 5xx)
     * - Há problemas de conexão
     * - Timeout na requisição
     * - Erros de serialização/deserialização
     * 
     * Este handler:
     * 1. Extrai o status HTTP da resposta da API externa
     * 2. Tenta extrair a mensagem de erro do corpo da resposta
     * 3. Retorna uma resposta padronizada mantendo o status original
     * 
     * @param ex Exceção do Feign
     * @return Resposta com detalhes do erro da API externa
     */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> handleFeignException(FeignException ex) {
        log.error("FeignException: status={}, mensagem={}", ex.status(), ex.getMessage());
        
        // Extrai o status HTTP da exceção do Feign
        int status = ex.status();
        HttpStatus httpStatus = HttpStatus.resolve(status);
        
        // Se o status não for reconhecido, usa 500 como padrão
        if (httpStatus == null) {
            httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        
        // Determina o código de erro baseado no status HTTP
        String codigo = determineErrorCode(status);
        
        // Extrai mensagem de erro (tenta extrair do corpo da resposta se disponível)
        String mensagem = extractErrorMessage(ex);
        
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", httpStatus.value());
        body.put("codigo", codigo);
        body.put("mensagem", mensagem);
        body.put("erro_original", ex.contentUTF8()); // Corpo da resposta original
        
        return ResponseEntity
                .status(httpStatus)
                .body(body);
    }

    /**
     * Trata exceções genéricas não capturadas pelos handlers específicos.
     * 
     * @param ex Exceção genérica
     * @return Resposta com erro genérico
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        log.error("Exception: {}", ex.getMessage(), ex);
        
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
        body.put("codigo", "INTERNAL_ERROR");
        body.put("mensagem", "Erro interno do servidor");
        
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(body);
    }

    /**
     * Determina o código de erro baseado no status HTTP.
     * 
     * @param status Status HTTP da resposta
     * @return Código de erro legível
     */
    private String determineErrorCode(int status) {
        return switch (status) {
            case 400 -> "BAD_REQUEST";
            case 401 -> "UNAUTHORIZED";
            case 403 -> "FORBIDDEN";
            case 404 -> "NOT_FOUND";
            case 408 -> "REQUEST_TIMEOUT";
            case 422 -> "UNPROCESSABLE_ENTITY";
            case 429 -> "TOO_MANY_REQUESTS";
            case 500 -> "INTERNAL_SERVER_ERROR";
            case 502 -> "BAD_GATEWAY";
            case 503 -> "SERVICE_UNAVAILABLE";
            case 504 -> "GATEWAY_TIMEOUT";
            default -> status >= 400 && status < 500 ? "CLIENT_ERROR" : "SERVER_ERROR";
        };
    }

    /**
     * Extrai a mensagem de erro do FeignException.
     * 
     * Tenta extrair uma mensagem significativa do corpo da resposta
     * ou usa uma mensagem padrão baseada no status HTTP.
     * 
     * @param ex FeignException
     * @return Mensagem de erro
     */
    private String extractErrorMessage(FeignException ex) {
        int status = ex.status();
        
        // Tenta extrair mensagem do corpo da resposta
        String contentUTF8 = ex.contentUTF8();
        if (contentUTF8 != null && !contentUTF8.isEmpty()) {
            // Se o corpo da resposta tem conteúdo, tenta extrair a mensagem
            // (você pode implementar parsing JSON aqui se a API externa retornar JSON)
            if (contentUTF8.length() > 200) {
                return "Erro na comunicação com API externa. Verifique os logs para mais detalhes.";
            }
            return contentUTF8;
        }
        
        // Mensagens padrão baseadas no status HTTP
        return switch (status) {
            case 400 -> "Requisição inválida enviada para a API externa";
            case 401 -> "Falha na autenticação com a API externa. Token pode estar inválido ou expirado";
            case 403 -> "Acesso negado pela API externa. Sem permissão para acessar este recurso";
            case 404 -> "Recurso não encontrado na API externa";
            case 408 -> "Timeout na requisição para a API externa";
            case 422 -> "Dados enviados para a API externa não puderam ser processados";
            case 429 -> "Muitas requisições para a API externa. Aguarde antes de tentar novamente";
            case 500 -> "Erro interno no servidor da API externa";
            case 502 -> "Gateway inválido ao comunicar com a API externa";
            case 503 -> "Serviço da API externa temporariamente indisponível";
            case 504 -> "Timeout no gateway ao comunicar com a API externa";
            default -> status >= 400 && status < 500 
                    ? "Erro do cliente ao comunicar com a API externa" 
                    : "Erro no servidor da API externa";
        };
    }
}

