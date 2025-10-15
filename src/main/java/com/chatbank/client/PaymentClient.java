package com.chatbank.client;

import com.chatbank.config.MtlsFeignClientConfig;
import com.chatbank.dto.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/**
 * Cliente Feign para operações de pagamento.
 * 
 * Este cliente suporta:
 * - Pagamento de boletos
 * - Pagamento via Pix
 * - Validação de senhas transacionais
 * - Consulta de status de pagamentos
 * 
 * Utiliza:
 * - mTLS para conexão segura
 * - Bearer token automático (via FeignAuthInterceptor)
 * - Idempotency-Key para operações críticas
 */
@FeignClient(
    name = "payment-client",
    url = "${api.payment.url:https://api.exemplo.com}",
    configuration = MtlsFeignClientConfig.class
)
public interface PaymentClient {

    // ========================================================================
    // BOLETO - Validação e Pagamento
    // ========================================================================

    /**
     * Valida um código de barras de boleto.
     * 
     * Verifica se o código de barras é válido e retorna informações
     * sobre o boleto (valor, vencimento, beneficiário, etc).
     * 
     * @param request Requisição com código de barras
     * @return Dados do boleto se válido
     */
    @PostMapping("/api/v1/payments/post-validate-barcode-number")
    ValidateBarcodeResponse validateBarcode(@RequestBody ValidateBarcodeRequest request);

    /**
     * Cria um pagamento de boleto.
     * 
     * IMPORTANTE: Este endpoint utiliza Idempotency-Key para garantir que
     * o mesmo pagamento não seja processado múltiplas vezes em caso de retry.
     * 
     * A Idempotency-Key deve ser um UUID único por tentativa de pagamento.
     * Se a mesma chave for enviada novamente, o sistema retornará o resultado
     * do pagamento original ao invés de criar um novo.
     * 
     * @param idempotencyKey Chave de idempotência (UUID único)
     * @param request Requisição de pagamento
     * @return Resposta com ID e status do pagamento
     */
    @PostMapping("/api/v1/payments/post-create")
    CreateBoletoPaymentResponse createBoletoPayment(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody CreateBoletoPaymentRequest request
    );

    /**
     * Consulta o status de um pagamento de boleto.
     * 
     * @param paymentId ID do pagamento
     * @return Status atual do pagamento
     */
    @GetMapping("/api/v1/payments/boleto/{paymentId}/status")
    PaymentStatusResponse getBoletoPaymentStatus(@PathVariable("paymentId") String paymentId);

    // ========================================================================
    // PIX - Validação e Pagamento
    // ========================================================================

    /**
     * Valida uma chave Pix.
     * 
     * Verifica se a chave Pix existe e está ativa no DICT (Diretório de
     * Identificadores de Contas Transacionais do Banco Central).
     * 
     * Retorna informações sobre o titular da chave.
     * 
     * @param request Requisição com chave Pix e tipo
     * @return Dados do titular da chave se válida
     */
    @PostMapping("/api/v1/payments/validate-dict-keys-baas-id")
    ValidatePixKeyResponse validatePixKey(@RequestBody ValidatePixKeyRequest request);

    /**
     * Decodifica um código Pix Copia e Cola (QR Code).
     * 
     * O código Pix Copia e Cola contém todas as informações necessárias
     * para realizar o pagamento: destinatário, valor (opcional), descrição.
     * 
     * Este endpoint extrai essas informações do código.
     * 
     * @param request Requisição com código Pix Copia e Cola
     * @return Dados decodificados do Pix
     */
    @PostMapping("/api/v1/payments/request-decode-baas-id-2")
    DecodePixResponse decodePixCopyPaste(@RequestBody DecodePixRequest request);

    /**
     * Cria um pagamento Pix.
     * 
     * IMPORTANTE: Este endpoint utiliza Idempotency-Key para garantir que
     * o mesmo Pix não seja enviado múltiplas vezes em caso de retry.
     * 
     * A Idempotency-Key deve ser um UUID único por tentativa de Pix.
     * 
     * O Pix é processado em tempo real e geralmente é concluído em poucos segundos.
     * 
     * @param idempotencyKey Chave de idempotência (UUID único)
     * @param request Requisição de pagamento Pix
     * @return Resposta com ID e End-to-End ID do Pix
     */
    @PostMapping("/api/v1/payments/post-pix-transactions")
    CreatePixPaymentResponse createPixPayment(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody CreatePixPaymentRequest request
    );

    /**
     * Consulta o status de um pagamento Pix.
     * 
     * @param paymentId ID do pagamento Pix
     * @return Status atual do pagamento
     */
    @GetMapping("/api/v1/payments/pix/{paymentId}/status")
    PaymentStatusResponse getPixPaymentStatus(@PathVariable("paymentId") String paymentId);

    // ========================================================================
    // SEGURANÇA - Validação de Senha Transacional
    // ========================================================================

    /**
     * Valida a senha transacional (PIN) do cartão.
     * 
     * Este endpoint deve ser chamado ANTES de executar qualquer operação
     * financeira (pagamento, transferência, saque) para garantir que o
     * usuário autorizou a transação.
     * 
     * SEGURANÇA:
     * - Após 3 tentativas incorretas, o cartão é bloqueado
     * - A senha deve ser enviada de forma segura
     * - Este endpoint tem rate limiting rigoroso
     * 
     * @param cardId ID do cartão
     * @param request Requisição com senha e tipo de transação
     * @return Resultado da validação
     */
    @PostMapping("/api/v1/cards/{cardId}/post-v1-cards-id-check-pin")
    ValidatePinResponse validatePin(
            @PathVariable("cardId") String cardId,
            @RequestBody ValidatePinRequest request
    );
}

