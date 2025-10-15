package com.chatbank.service;

import com.chatbank.client.PaymentClient;
import com.chatbank.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Serviço para operações de pagamento via Pix.
 * 
 * Este serviço orquestra os fluxos completos de pagamento Pix:
 * - Pix via chave (CPF, CNPJ, email, telefone, chave aleatória)
 * - Pix via Copia e Cola (QR Code)
 * 
 * Fluxo orquestrado:
 * 1. Validação da chave/código Pix
 * 2. Validação da senha transacional
 * 3. Execução do pagamento Pix
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PixService {

    private final PaymentClient paymentClient;

    /**
     * Realiza um pagamento Pix usando uma chave Pix.
     * 
     * FLUXO ORQUESTRADO:
     * 
     * 1. VALIDAÇÃO DA CHAVE PIX
     *    - Verifica se a chave existe no DICT
     *    - Obtém informações do destinatário
     *    - Se inválida, lança exceção
     * 
     * 2. VALIDAÇÃO DA SENHA TRANSACIONAL
     *    - Verifica se a senha do usuário está correta
     *    - Garante autorização da operação
     *    - Se inválida, lança exceção
     * 
     * 3. EXECUÇÃO DO PAGAMENTO PIX
     *    - Envia o Pix para processamento em tempo real
     *    - Utiliza Idempotency-Key para evitar duplicação
     *    - Retorna ID e End-to-End ID do Pix
     * 
     * @param pixKey        Chave Pix do destinatário
     * @param pixKeyType    Tipo da chave (CPF, CNPJ, EMAIL, PHONE, EVP)
     * @param amount        Valor do Pix
     * @param accountNumber Número da conta debitante
     * @param branchCode    Código da agência
     * @param cardId        ID do cartão para validação de senha
     * @param pin           Senha transacional
     * @param description   Descrição/mensagem do Pix
     * @return Resposta com dados do Pix criado
     * @throws RuntimeException se alguma validação falhar
     */
    public CreatePixPaymentResponse pagarPix(
            String pixKey,
            String pixKeyType,
            BigDecimal amount,
            String accountNumber,
            String branchCode,
            String cardId,
            String pin,
            String description) {
        
        log.info("Iniciando pagamento Pix. Conta: {} - {} | Valor: {}", 
                accountNumber, branchCode, amount);
        
        // ====================================================================
        // ETAPA 1: VALIDAÇÃO DA CHAVE PIX
        // ====================================================================
        log.info("Etapa 1/3: Validando chave Pix");
        
        ValidatePixKeyRequest validateKeyRequest = new ValidatePixKeyRequest(pixKey, pixKeyType);
        ValidatePixKeyResponse keyValidation;
        
        try {
            keyValidation = paymentClient.validatePixKey(validateKeyRequest);
            log.info("Chave Pix validada com sucesso");
            
        } catch (Exception e) {
            log.error("Erro ao validar chave Pix: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao validar chave Pix: " + e.getMessage(), e);
        }
        
        // Verifica se a chave é válida
        if (keyValidation == null || !Boolean.TRUE.equals(keyValidation.valid())) {
            String errorMsg = keyValidation != null ? keyValidation.message() : "Chave Pix inválida";
            log.error("Chave Pix inválida: {}", errorMsg);
            throw new RuntimeException("Chave Pix inválida: " + errorMsg);
        }
        
        log.info("Chave Pix válida. Destinatário: {} | Documento: {} | Banco: {}", 
                keyValidation.accountHolder(), 
                keyValidation.accountHolderDocument(),
                keyValidation.bankName());
        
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
        // ETAPA 3: EXECUÇÃO DO PAGAMENTO PIX
        // ====================================================================
        log.info("Etapa 3/3: Executando pagamento Pix. Valor: {}", amount);
        
        // Gera uma chave de idempotência única para este Pix
        String idempotencyKey = UUID.randomUUID().toString();
        log.debug("Idempotency-Key gerada: {}", idempotencyKey);
        
        CreatePixPaymentRequest paymentRequest = new CreatePixPaymentRequest(
                pixKey,
                pixKeyType,
                amount,
                accountNumber,
                branchCode,
                description
        );
        
        CreatePixPaymentResponse paymentResponse;
        
        try {
            paymentResponse = paymentClient.createPixPayment(idempotencyKey, paymentRequest);
            log.info("Pix executado com sucesso. ID: {} | End-to-End: {} | Status: {}", 
                    paymentResponse.paymentId(), 
                    paymentResponse.endToEndId(),
                    paymentResponse.status());
            
        } catch (Exception e) {
            log.error("Erro ao executar pagamento Pix: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao executar pagamento Pix: " + e.getMessage(), e);
        }
        
        // ====================================================================
        // CONCLUSÃO
        // ====================================================================
        log.info("Pagamento Pix concluído com sucesso. Payment ID: {} | End-to-End: {}", 
                paymentResponse.paymentId(), paymentResponse.endToEndId());
        
        return paymentResponse;
    }

    /**
     * Realiza um pagamento Pix usando um código Copia e Cola (QR Code).
     * 
     * FLUXO ORQUESTRADO:
     * 
     * 1. DECODIFICAÇÃO DO CÓDIGO COPIA E COLA
     *    - Extrai informações do código (destinatário, valor, descrição)
     *    - Se inválido, lança exceção
     * 
     * 2. VALIDAÇÃO DA SENHA TRANSACIONAL
     *    - Verifica senha do usuário
     *    - Garante autorização
     * 
     * 3. EXECUÇÃO DO PAGAMENTO PIX
     *    - Processa o Pix usando dados extraídos
     *    - Retorna confirmação
     * 
     * @param pixCopyPaste  Código Pix Copia e Cola
     * @param accountNumber Número da conta debitante
     * @param branchCode    Código da agência
     * @param cardId        ID do cartão
     * @param pin           Senha transacional
     * @return Resposta com dados do Pix criado
     * @throws RuntimeException se alguma validação falhar
     */
    public CreatePixPaymentResponse pagarPixCopiaCola(
            String pixCopyPaste,
            String accountNumber,
            String branchCode,
            String cardId,
            String pin) {
        
        log.info("Iniciando pagamento Pix via Copia e Cola. Conta: {} - {}", 
                accountNumber, branchCode);
        
        // ====================================================================
        // ETAPA 1: DECODIFICAÇÃO DO CÓDIGO COPIA E COLA
        // ====================================================================
        log.info("Etapa 1/3: Decodificando código Pix Copia e Cola");
        
        DecodePixRequest decodeRequest = new DecodePixRequest(pixCopyPaste);
        DecodePixResponse decodedPix;
        
        try {
            decodedPix = paymentClient.decodePixCopyPaste(decodeRequest);
            log.info("Código Pix decodificado com sucesso");
            
        } catch (Exception e) {
            log.error("Erro ao decodificar código Pix: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao decodificar código Pix: " + e.getMessage(), e);
        }
        
        // Verifica se o código é válido
        if (decodedPix == null || !Boolean.TRUE.equals(decodedPix.valid())) {
            String errorMsg = decodedPix != null ? decodedPix.message() : "Código Pix inválido";
            log.error("Código Pix inválido: {}", errorMsg);
            throw new RuntimeException("Código Pix inválido: " + errorMsg);
        }
        
        log.info("Código Pix válido. Destinatário: {} | Valor: {} | Descrição: {}", 
                decodedPix.accountHolder(), 
                decodedPix.amount(),
                decodedPix.description());
        
        // Extrai dados decodificados
        String pixKey = decodedPix.pixKey();
        String pixKeyType = decodedPix.pixKeyType();
        BigDecimal amount = decodedPix.amount();
        String description = decodedPix.description();
        
        // Se o Pix Copia e Cola não tiver valor definido, lança exceção
        // (o valor deveria ser informado pelo usuário nesse caso)
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Código Pix sem valor definido. Informe o valor do pagamento.");
        }
        
        // ====================================================================
        // ETAPA 2: VALIDAÇÃO DA SENHA TRANSACIONAL
        // ====================================================================
        log.info("Etapa 2/3: Validando senha transacional");
        
        ValidatePinRequest validatePinRequest = new ValidatePinRequest(
                cardId,
                pin,
                "PAYMENT"
        );
        
        ValidatePinResponse pinValidation;
        
        try {
            pinValidation = paymentClient.validatePin(cardId, validatePinRequest);
            log.info("Senha validada com sucesso");
            
        } catch (Exception e) {
            log.error("Erro ao validar senha transacional: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao validar senha transacional: " + e.getMessage(), e);
        }
        
        // Verifica senha
        if (pinValidation == null || !Boolean.TRUE.equals(pinValidation.valid())) {
            String errorMsg = pinValidation != null ? pinValidation.message() : "Senha inválida";
            Integer remainingAttempts = pinValidation != null ? pinValidation.remainingAttempts() : null;
            
            log.error("Senha inválida: {}. Tentativas restantes: {}", errorMsg, remainingAttempts);
            
            if (Boolean.TRUE.equals(pinValidation != null && pinValidation.blocked())) {
                throw new RuntimeException("Cartão bloqueado por excesso de tentativas incorretas");
            }
            
            throw new RuntimeException(errorMsg + ". Tentativas restantes: " + remainingAttempts);
        }
        
        // ====================================================================
        // ETAPA 3: EXECUÇÃO DO PAGAMENTO PIX
        // ====================================================================
        log.info("Etapa 3/3: Executando pagamento Pix. Valor: {}", amount);
        
        String idempotencyKey = UUID.randomUUID().toString();
        log.debug("Idempotency-Key gerada: {}", idempotencyKey);
        
        CreatePixPaymentRequest paymentRequest = new CreatePixPaymentRequest(
                pixKey,
                pixKeyType,
                amount,
                accountNumber,
                branchCode,
                description
        );
        
        CreatePixPaymentResponse paymentResponse;
        
        try {
            paymentResponse = paymentClient.createPixPayment(idempotencyKey, paymentRequest);
            log.info("Pix executado com sucesso. ID: {} | End-to-End: {}", 
                    paymentResponse.paymentId(), paymentResponse.endToEndId());
            
        } catch (Exception e) {
            log.error("Erro ao executar pagamento Pix: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao executar pagamento Pix: " + e.getMessage(), e);
        }
        
        log.info("Pagamento Pix via Copia e Cola concluído com sucesso");
        
        return paymentResponse;
    }

    /**
     * Valida uma chave Pix sem realizar o pagamento.
     * 
     * Útil para exibir informações do destinatário antes de confirmar o Pix.
     * 
     * @param pixKey     Chave Pix
     * @param pixKeyType Tipo da chave
     * @return Informações do destinatário
     */
    public ValidatePixKeyResponse validarChavePix(String pixKey, String pixKeyType) {
        log.info("Validando chave Pix: {} (tipo: {})", pixKey, pixKeyType);
        
        try {
            ValidatePixKeyRequest request = new ValidatePixKeyRequest(pixKey, pixKeyType);
            ValidatePixKeyResponse response = paymentClient.validatePixKey(request);
            
            if (Boolean.TRUE.equals(response.valid())) {
                log.info("Chave Pix válida. Destinatário: {}", response.accountHolder());
            } else {
                log.warn("Chave Pix inválida: {}", response.message());
            }
            
            return response;
            
        } catch (Exception e) {
            log.error("Erro ao validar chave Pix: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao validar chave Pix", e);
        }
    }

    /**
     * Decodifica um código Pix Copia e Cola sem realizar o pagamento.
     * 
     * Útil para exibir informações do Pix antes de confirmar o pagamento.
     * 
     * @param pixCopyPaste Código Pix Copia e Cola
     * @return Informações decodificadas do Pix
     */
    public DecodePixResponse decodificarPixCopiaCola(String pixCopyPaste) {
        log.info("Decodificando código Pix Copia e Cola");
        
        try {
            DecodePixRequest request = new DecodePixRequest(pixCopyPaste);
            DecodePixResponse response = paymentClient.decodePixCopyPaste(request);
            
            if (Boolean.TRUE.equals(response.valid())) {
                log.info("Código Pix válido. Destinatário: {} | Valor: {}", 
                        response.accountHolder(), response.amount());
            } else {
                log.warn("Código Pix inválido: {}", response.message());
            }
            
            return response;
            
        } catch (Exception e) {
            log.error("Erro ao decodificar código Pix: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao decodificar código Pix", e);
        }
    }

    /**
     * Consulta o status de um pagamento Pix.
     * 
     * @param paymentId ID do pagamento Pix
     * @return Status atual do pagamento
     */
    public PaymentStatusResponse consultarStatusPagamento(String paymentId) {
        log.info("Consultando status do pagamento Pix: {}", paymentId);
        
        try {
            PaymentStatusResponse response = paymentClient.getPixPaymentStatus(paymentId);
            log.info("Status do pagamento Pix {}: {}", paymentId, response.status());
            return response;
            
        } catch (Exception e) {
            log.error("Erro ao consultar status do pagamento Pix: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao consultar status do pagamento Pix", e);
        }
    }
}

