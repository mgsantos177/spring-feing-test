package com.chatbank.service;

import com.chatbank.client.PaymentClient;
import com.chatbank.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Testes unitários para PixService.
 */
@ExtendWith(MockitoExtension.class)
class PixServiceTest {

    @Mock
    private PaymentClient paymentClient;

    @InjectMocks
    private PixService pixService;

    private String pixKey;
    private String pixKeyType;
    private BigDecimal amount;
    private String accountNumber;
    private String branchCode;
    private String cardId;
    private String pin;
    private String description;

    @BeforeEach
    void setUp() {
        pixKey = "12345678900";
        pixKeyType = "CPF";
        amount = new BigDecimal("100.00");
        accountNumber = "12345-6";
        branchCode = "0001";
        cardId = "card-123";
        pin = "1234";
        description = "Pagamento Pix teste";
    }

    @Test
    void testPagarPix_Success() {
        // Arrange
        ValidatePixKeyResponse keyResponse = new ValidatePixKeyResponse(
                true,
                pixKey,
                pixKeyType,
                "João Silva",
                "12345678900",
                "Banco Teste",
                "12345678",
                "Chave válida"
        );

        ValidatePinResponse pinResponse = new ValidatePinResponse(
                true,
                3,
                false,
                "PIN válido"
        );

        CreatePixPaymentResponse paymentResponse = new CreatePixPaymentResponse(
                "pix-payment-123",
                "COMPLETED",
                pixKey,
                amount,
                LocalDateTime.now(),
                "E12345678202501011030aBcDeFgHiJkL",
                "tx-123",
                "Pix enviado com sucesso"
        );

        when(paymentClient.validatePixKey(any(ValidatePixKeyRequest.class)))
                .thenReturn(keyResponse);
        when(paymentClient.validatePin(eq(cardId), any(ValidatePinRequest.class)))
                .thenReturn(pinResponse);
        when(paymentClient.createPixPayment(anyString(), any(CreatePixPaymentRequest.class)))
                .thenReturn(paymentResponse);

        // Act
        CreatePixPaymentResponse result = pixService.pagarPix(
                pixKey, pixKeyType, amount, accountNumber, branchCode, cardId, pin, description
        );

        // Assert
        assertNotNull(result);
        assertEquals("pix-payment-123", result.paymentId());
        assertEquals("COMPLETED", result.status());
        assertEquals(amount, result.amount());
        assertNotNull(result.endToEndId());
        
        verify(paymentClient, times(1)).validatePixKey(any(ValidatePixKeyRequest.class));
        verify(paymentClient, times(1)).validatePin(eq(cardId), any(ValidatePinRequest.class));
        verify(paymentClient, times(1)).createPixPayment(anyString(), any(CreatePixPaymentRequest.class));
    }

    @Test
    void testPagarPix_InvalidKey() {
        // Arrange
        ValidatePixKeyResponse keyResponse = new ValidatePixKeyResponse(
                false,
                pixKey,
                pixKeyType,
                null,
                null,
                null,
                null,
                "Chave Pix não encontrada"
        );

        when(paymentClient.validatePixKey(any(ValidatePixKeyRequest.class)))
                .thenReturn(keyResponse);

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                pixService.pagarPix(pixKey, pixKeyType, amount, accountNumber, branchCode, cardId, pin, description)
        );

        assertTrue(exception.getMessage().contains("Chave Pix inválida"));
        verify(paymentClient, times(1)).validatePixKey(any(ValidatePixKeyRequest.class));
        verify(paymentClient, never()).validatePin(anyString(), any(ValidatePinRequest.class));
        verify(paymentClient, never()).createPixPayment(anyString(), any(CreatePixPaymentRequest.class));
    }

    @Test
    void testPagarPixCopiaCola_Success() {
        // Arrange
        String pixCopyPaste = "00020126580014br.gov.bcb.pix...";
        
        DecodePixResponse decodeResponse = new DecodePixResponse(
                true,
                pixKey,
                pixKeyType,
                "João Silva",
                "12345678900",
                new BigDecimal("100.00"),
                "Pagamento teste",
                "tx-123",
                "Código válido"
        );

        ValidatePinResponse pinResponse = new ValidatePinResponse(
                true,
                3,
                false,
                "PIN válido"
        );

        CreatePixPaymentResponse paymentResponse = new CreatePixPaymentResponse(
                "pix-payment-456",
                "COMPLETED",
                pixKey,
                new BigDecimal("100.00"),
                LocalDateTime.now(),
                "E12345678202501011030aBcDeFgHiJkL",
                "tx-123",
                "Pix enviado com sucesso"
        );

        when(paymentClient.decodePixCopyPaste(any(DecodePixRequest.class)))
                .thenReturn(decodeResponse);
        when(paymentClient.validatePin(eq(cardId), any(ValidatePinRequest.class)))
                .thenReturn(pinResponse);
        when(paymentClient.createPixPayment(anyString(), any(CreatePixPaymentRequest.class)))
                .thenReturn(paymentResponse);

        // Act
        CreatePixPaymentResponse result = pixService.pagarPixCopiaCola(
                pixCopyPaste, accountNumber, branchCode, cardId, pin
        );

        // Assert
        assertNotNull(result);
        assertEquals("pix-payment-456", result.paymentId());
        assertEquals("COMPLETED", result.status());
        
        verify(paymentClient, times(1)).decodePixCopyPaste(any(DecodePixRequest.class));
        verify(paymentClient, times(1)).validatePin(eq(cardId), any(ValidatePinRequest.class));
        verify(paymentClient, times(1)).createPixPayment(anyString(), any(CreatePixPaymentRequest.class));
    }

    @Test
    void testPagarPixCopiaCola_InvalidCode() {
        // Arrange
        String pixCopyPaste = "codigo-invalido";
        
        DecodePixResponse decodeResponse = new DecodePixResponse(
                false,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                "Código Pix inválido"
        );

        when(paymentClient.decodePixCopyPaste(any(DecodePixRequest.class)))
                .thenReturn(decodeResponse);

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                pixService.pagarPixCopiaCola(pixCopyPaste, accountNumber, branchCode, cardId, pin)
        );

        assertTrue(exception.getMessage().contains("Código Pix inválido"));
        verify(paymentClient, times(1)).decodePixCopyPaste(any(DecodePixRequest.class));
        verify(paymentClient, never()).validatePin(anyString(), any(ValidatePinRequest.class));
        verify(paymentClient, never()).createPixPayment(anyString(), any(CreatePixPaymentRequest.class));
    }

    @Test
    void testPagarPixCopiaCola_NoAmount() {
        // Arrange
        String pixCopyPaste = "00020126580014br.gov.bcb.pix...";
        
        DecodePixResponse decodeResponse = new DecodePixResponse(
                true,
                pixKey,
                pixKeyType,
                "João Silva",
                "12345678900",
                null, // Sem valor
                "Pagamento teste",
                "tx-123",
                "Código válido"
        );

        when(paymentClient.decodePixCopyPaste(any(DecodePixRequest.class)))
                .thenReturn(decodeResponse);

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                pixService.pagarPixCopiaCola(pixCopyPaste, accountNumber, branchCode, cardId, pin)
        );

        assertTrue(exception.getMessage().contains("sem valor definido"));
        verify(paymentClient, times(1)).decodePixCopyPaste(any(DecodePixRequest.class));
        verify(paymentClient, never()).validatePin(anyString(), any(ValidatePinRequest.class));
    }

    @Test
    void testValidarChavePix_Success() {
        // Arrange
        ValidatePixKeyResponse expectedResponse = new ValidatePixKeyResponse(
                true,
                pixKey,
                pixKeyType,
                "João Silva",
                "12345678900",
                "Banco Teste",
                "12345678",
                "Chave válida"
        );

        when(paymentClient.validatePixKey(any(ValidatePixKeyRequest.class)))
                .thenReturn(expectedResponse);

        // Act
        ValidatePixKeyResponse result = pixService.validarChavePix(pixKey, pixKeyType);

        // Assert
        assertNotNull(result);
        assertTrue(result.valid());
        assertEquals("João Silva", result.accountHolder());
        verify(paymentClient, times(1)).validatePixKey(any(ValidatePixKeyRequest.class));
    }

    @Test
    void testDecodificarPixCopiaCola_Success() {
        // Arrange
        String pixCopyPaste = "00020126580014br.gov.bcb.pix...";
        DecodePixResponse expectedResponse = new DecodePixResponse(
                true,
                pixKey,
                pixKeyType,
                "João Silva",
                "12345678900",
                new BigDecimal("100.00"),
                "Pagamento teste",
                "tx-123",
                "Código válido"
        );

        when(paymentClient.decodePixCopyPaste(any(DecodePixRequest.class)))
                .thenReturn(expectedResponse);

        // Act
        DecodePixResponse result = pixService.decodificarPixCopiaCola(pixCopyPaste);

        // Assert
        assertNotNull(result);
        assertTrue(result.valid());
        assertEquals(new BigDecimal("100.00"), result.amount());
        verify(paymentClient, times(1)).decodePixCopyPaste(any(DecodePixRequest.class));
    }

    @Test
    void testConsultarStatusPagamento_Success() {
        // Arrange
        String paymentId = "pix-payment-123";
        PaymentStatusResponse expectedResponse = new PaymentStatusResponse(
                paymentId,
                "COMPLETED",
                "PIX",
                new BigDecimal("100.00"),
                LocalDateTime.now().minusMinutes(5),
                LocalDateTime.now().minusMinutes(4),
                null,
                null
        );

        when(paymentClient.getPixPaymentStatus(paymentId))
                .thenReturn(expectedResponse);

        // Act
        PaymentStatusResponse result = pixService.consultarStatusPagamento(paymentId);

        // Assert
        assertNotNull(result);
        assertEquals(paymentId, result.paymentId());
        assertEquals("COMPLETED", result.status());
        verify(paymentClient, times(1)).getPixPaymentStatus(paymentId);
    }
}

