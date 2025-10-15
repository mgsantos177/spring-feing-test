package com.chatbank.client;

import com.chatbank.config.MtlsFeignClientConfig;
import com.chatbank.dto.AccountDetailsRequest;
import com.chatbank.dto.AccountDetailsResponse;
import com.chatbank.dto.BoletoDDA;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * Cliente Feign para operações relacionadas a contas bancárias.
 * 
 * Este cliente utiliza:
 * - mTLS para conexão segura (via MtlsFeignClientConfig)
 * - Bearer token automático (via FeignAuthInterceptor - aplicado globalmente)
 * 
 * Todos os métodos deste cliente automaticamente incluem:
 * - Certificado cliente para mTLS
 * - Header Authorization com Bearer token
 */
@FeignClient(
    name = "account-client",
    url = "${api.account.url:https://api.exemplo.com}",
    configuration = MtlsFeignClientConfig.class
)
public interface AccountClient {

    /**
     * Busca os detalhes completos de uma conta bancária.
     * 
     * Este endpoint retorna informações detalhadas da conta incluindo:
     * - Dados cadastrais (número, agência, titular)
     * - Saldos (GENERAL, AVAILABLE, BLOCKED, RESERVED)
     * - Status da conta
     * 
     * @param request Requisição contendo número da conta e agência
     * @return Detalhes completos da conta incluindo múltiplos tipos de saldo
     */
    @PostMapping("/api/v1/accounts/post-account-details")
    AccountDetailsResponse getAccountDetails(@RequestBody AccountDetailsRequest request);

    /**
     * Busca a lista de boletos DDA (Débito Direto Autorizado) do pagador.
     * 
     * O DDA permite que o cliente autorize o banco a receber automaticamente
     * boletos de cobrança registrados em seu CPF/CNPJ.
     * 
     * Este endpoint retorna todos os boletos registrados no DDA que estão:
     * - Pendentes de pagamento
     * - Dentro do prazo de vencimento
     * - Associados ao pagador autenticado
     * 
     * @return Lista de boletos DDA disponíveis para o pagador
     */
    @GetMapping("/api/v1/accounts/get-payer-id")
    List<BoletoDDA> getPayerBoletos();
}

