package com.chatbank.exception;

import lombok.Getter;

/**
 * Exceção customizada para erros de API.
 */
@Getter
public class ApiException extends RuntimeException {
    
    private final String codigo;
    private final int statusHttp;

    public ApiException(String mensagem) {
        super(mensagem);
        this.codigo = "API_ERROR";
        this.statusHttp = 500;
    }

    public ApiException(String mensagem, String codigo, int statusHttp) {
        super(mensagem);
        this.codigo = codigo;
        this.statusHttp = statusHttp;
    }

    public ApiException(String mensagem, Throwable causa) {
        super(mensagem, causa);
        this.codigo = "API_ERROR";
        this.statusHttp = 500;
    }

    public ApiException(String mensagem, String codigo, int statusHttp, Throwable causa) {
        super(mensagem, causa);
        this.codigo = codigo;
        this.statusHttp = statusHttp;
    }
}

