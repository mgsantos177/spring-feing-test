package com.chatbank.service;

import com.chatbank.client.PaymentClient;
import com.chatbank.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Serviço para operações de pagamento de boletos.
 * 
 * Este serviço orquestra o fluxo completo de pagamento de boleto:
 * 1. Validação do código de barras
 * 2. Validação da senha transacional
 * 3. Criação do pagamento
 * 4. Consulta de status (opcional)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BoletoService {

    private final PaymentClient paymentClient;

    /**
     * Realiza o pagamento completo de um boleto.
     * 
     * FLUXO ORQUESTRADO:
     * 
     * 1. VALIDAÇÃO DO CÓDIGO DE BARRAS
     *    - Verifica se o código de barras é válido
     *    - Obtém informações do boleto (valor, vencimento, beneficiário)
     *    - Se inválido, lança exceção
     * 
     * 2. VALIDAÇÃO DA SENHA TRANSACIONAL
     *    - Verifica se a senha do usuário está correta
     *    - Garante que o usuário autorizou a operação
     *    - Se inválida, lança exceção
     * 
     * 3. CRIAÇÃO DO PAGAMENTO
     *    - Envia o pagamento para processamento
     *    - Utiliza Idempotency-Key para evitar duplicação
     *    - Retorna ID e status do pagamento
     * 
     * @param barcode       Código de barras do boleto
     * @param accountNumber Número da conta debitante
     * @param branchCode    Código da agência
     * @param cardId        ID do cartão para validação de senha
     * @param pin           Senha transacional
     * @param description   Descrição do pagamento
     * @return Resposta com dados do pagamento criado
     * @throws RuntimeException se alguma validação falhar
     */
    public CreateBoletoPaymentResponse pagarBoleto(
            String barcode,
            String accountNumber,
            String branchCode,
            String cardId,
            String pin,
            String description) {
        
        log.info("Iniciando pagamento de boleto. Conta: {} - {}", accountNumber, branchCode);
        
        // ====================================================================
        // ETAPA 1: VALIDAÇÃO DO CÓDIGO DE BARRAS
        // ====================================================================
        log.info("Etapa 1/3: Validando código de barras");
        
        ValidateBarcodeRequest validateBarcodeRequest = new ValidateBarcodeRequest(barcode);
        ValidateBarcodeResponse barcodeValidation;
        
        try {
            barcodeValidation = paymentClient.validateBarcode(validateBarcodeRequest);
            log.info("Código de barras validado com sucesso");
            
        } catch (Exception e) {
            log.error("Erro ao validar código de barras: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao validar código de barras: " + e.getMessage(), e);
        }
        
        // Verifica se o código de barras é válido
        if (barcodeValidation == null || !Boolean.TRUE.equals(barcodeValidation.valid())) {
            String errorMsg = barcodeValidation != null ? barcodeValidation.message() : "Código de barras inválido";
            log.error("Código de barras inválido: {}", errorMsg);
            throw new RuntimeException("Código de barras inválido: " + errorMsg);
        }
        
        BigDecimal amount = barcodeValidation.amount();
        log.info("Boleto válido. Valor: {} | Vencimento: {} | Beneficiário: {}", 
                amount, barcodeValidation.dueDate(), barcodeValidation.beneficiary());
        
        // ====================================================================
        // ETAPA 2: VALIDAÇÃO DA SENHA TRANSACIONAL
        // ====================================================================
        log.info("Etapa 2/3: Validando senha transacional");
        
        ValidatePinRequest validatePinRequest = new ValidatePinRequest(
                cardId,
                pin,
                "PAYMENT" // Tipo de transação
        );
        
        ValidatePinResponse pinValidation;
        
        try {
            pinValidation = paymentClient.validatePin(cardId, validatePinRequest);
            log.info("Senha validada com sucesso");
            
        } catch (Exception e) {
            log.error("Erro ao validar senha transacional: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao validar senha transacional: " + e.getMessage(), e);
        }
        
        // Verifica se a senha é válida
        if (pinValidation == null || !Boolean.TRUE.equals(pinValidation.valid())) {
            String errorMsg = pinValidation != null ? pinValidation.message() : "Senha inválida";
            Integer remainingAttempts = pinValidation != null ? pinValidation.remainingAttempts() : null;
            
            log.error("Senha inválida: {}. Tentativas restantes: {}", errorMsg, remainingAttempts);
            
            if (Boolean.TRUE.equals(pinValidation != null && pinValidation.blocked())) {
                throw new RuntimeException("Cartão bloqueado por excesso de tentativas incorretas");
            }
            
            throw new RuntimeException(errorMsg + ". Tentativas restantes: " + remainingAttempts);
        }
        
        log.info("Senha validada com sucesso");
        
        // ====================================================================
        // ETAPA 3: CRIAÇÃO DO PAGAMENTO
        // ====================================================================
        log.info("Etapa 3/3: Criando pagamento de boleto. Valor: {}", amount);
        
        // Gera uma chave de idempotência única para este pagamento
        String idempotencyKey = UUID.randomUUID().toString();
        log.debug("Idempotency-Key gerada: {}", idempotencyKey);
        
        CreateBoletoPaymentRequest paymentRequest = new CreateBoletoPaymentRequest(
                barcode,
                amount,
                accountNumber,
                branchCode,
                description
        );
        
        CreateBoletoPaymentResponse paymentResponse;
        
        try {
            paymentResponse = paymentClient.createBoletoPayment(idempotencyKey, paymentRequest);
            log.info("Pagamento criado com sucesso. ID: {} | Status: {}", 
                    paymentResponse.paymentId(), paymentResponse.status());
            
        } catch (Exception e) {
            log.error("Erro ao criar pagamento: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao criar pagamento: " + e.getMessage(), e);
        }
        
        // ====================================================================
        // CONCLUSÃO
        // ====================================================================
        log.info("Pagamento de boleto concluído com sucesso. Payment ID: {}", 
                paymentResponse.paymentId());
        
        return paymentResponse;
    }

    /**
     * Valida um código de barras sem realizar o pagamento.
     * 
     * Útil para exibir informações do boleto ao usuário antes de confirmar
     * o pagamento.
     * 
     * @param barcode Código de barras do boleto
     * @return Informações do boleto
     */
    public ValidateBarcodeResponse validarBoleto(String barcode) {
        log.info("Validando código de barras: {}", barcode);
        
        try {
            ValidateBarcodeRequest request = new ValidateBarcodeRequest(barcode);
            ValidateBarcodeResponse response = paymentClient.validateBarcode(request);
            
            if (Boolean.TRUE.equals(response.valid())) {
                log.info("Boleto válido. Valor: {} | Vencimento: {}", 
                        response.amount(), response.dueDate());
            } else {
                log.warn("Boleto inválido: {}", response.message());
            }
            
            return response;
            
        } catch (Exception e) {
            log.error("Erro ao validar boleto: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao validar boleto", e);
        }
    }

    /**
     * Consulta o status de um pagamento de boleto.
     * 
     * @param paymentId ID do pagamento
     * @return Status atual do pagamento
     */
    public PaymentStatusResponse consultarStatusPagamento(String paymentId) {
        log.info("Consultando status do pagamento: {}", paymentId);
        
        try {
            PaymentStatusResponse response = paymentClient.getBoletoPaymentStatus(paymentId);
            log.info("Status do pagamento {}: {}", paymentId, response.status());
            return response;
            
        } catch (Exception e) {
            log.error("Erro ao consultar status do pagamento: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao consultar status do pagamento", e);
        }
    }
}

