package com.chatbank.client;

import com.chatbank.config.FeignConfig;
import com.chatbank.config.MtlsFeignClientConfig;
import com.chatbank.dto.AuthRequest;
import com.chatbank.dto.TokenResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Cliente Feign para autenticação via mTLS.
 * 
 * Este cliente é responsável por obter tokens de acesso através de
 * uma conexão segura com autenticação mútua TLS.
 * 
 * IMPORTANTE: Este cliente usa apenas mTLS para autenticação (certificados),
 * NÃO usa Bearer tokens. Por isso, usa a configuração NoAuthInterceptorConfig
 * para evitar que o FeignAuthInterceptor seja aplicado, o que causaria uma
 * dependência circular (AuthClient → FeignAuthInterceptor → AuthService → AuthClient).
 */
@FeignClient(
    name = "auth-client",
    url = "${api.auth.url:https://auth.exemplo.com}",
    configuration = {MtlsFeignClientConfig.class, FeignConfig.NoAuthInterceptorConfig.class}
)
public interface AuthClient {

    /**
     * Obtém um token de acesso através do endpoint de autenticação.
     * 
     * @param request Requisição contendo clientId e clientSecret
     * @return TokenResponse com o token de acesso e tempo de expiração
     */
    @PostMapping("/issue-token-id")
    TokenResponse issueToken(@RequestBody AuthRequest request);
}

