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
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Testes unitários para BoletoService.
 */
@ExtendWith(MockitoExtension.class)
class BoletoServiceTest {

    @Mock
    private PaymentClient paymentClient;

    @InjectMocks
    private BoletoService boletoService;

    private String barcode;
    private String accountNumber;
    private String branchCode;
    private String cardId;
    private String pin;
    private String description;

    @BeforeEach
    void setUp() {
        barcode = "34191234567890123456789012345678901234567890";
        accountNumber = "12345-6";
        branchCode = "0001";
        cardId = "card-123";
        pin = "1234";
        description = "Pagamento de boleto teste";
    }

    @Test
    void testPagarBoleto_Success() {
        // Arrange
        ValidateBarcodeResponse barcodeResponse = new ValidateBarcodeResponse(
                true,
                barcode,
                new BigDecimal("150.00"),
                LocalDate.now().plusDays(5),
                "Empresa ABC",
                "12345678900",
                "Boleto válido"
        );

        ValidatePinResponse pinResponse = new ValidatePinResponse(
                true,
                3,
                false,
                "PIN válido"
        );

        CreateBoletoPaymentResponse paymentResponse = new CreateBoletoPaymentResponse(
                "payment-123",
                "COMPLETED",
                barcode,
                new BigDecimal("150.00"),
                LocalDateTime.now(),
                "AUTH-123",
                "Pagamento criado com sucesso"
        );

        when(paymentClient.validateBarcode(any(ValidateBarcodeRequest.class)))
                .thenReturn(barcodeResponse);
        when(paymentClient.validatePin(eq(cardId), any(ValidatePinRequest.class)))
                .thenReturn(pinResponse);
        when(paymentClient.createBoletoPayment(anyString(), any(CreateBoletoPaymentRequest.class)))
                .thenReturn(paymentResponse);

        // Act
        CreateBoletoPaymentResponse result = boletoService.pagarBoleto(
                barcode, accountNumber, branchCode, cardId, pin, description
        );

        // Assert
        assertNotNull(result);
        assertEquals("payment-123", result.paymentId());
        assertEquals("COMPLETED", result.status());
        assertEquals(new BigDecimal("150.00"), result.amount());
        
        verify(paymentClient, times(1)).validateBarcode(any(ValidateBarcodeRequest.class));
        verify(paymentClient, times(1)).validatePin(eq(cardId), any(ValidatePinRequest.class));
        verify(paymentClient, times(1)).createBoletoPayment(anyString(), any(CreateBoletoPaymentRequest.class));
    }

    @Test
    void testPagarBoleto_InvalidBarcode() {
        // Arrange
        ValidateBarcodeResponse barcodeResponse = new ValidateBarcodeResponse(
                false,
                barcode,
                null,
                null,
                null,
                null,
                "Código de barras inválido"
        );

        when(paymentClient.validateBarcode(any(ValidateBarcodeRequest.class)))
                .thenReturn(barcodeResponse);

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                boletoService.pagarBoleto(barcode, accountNumber, branchCode, cardId, pin, description)
        );

        assertTrue(exception.getMessage().contains("Código de barras inválido"));
        verify(paymentClient, times(1)).validateBarcode(any(ValidateBarcodeRequest.class));
        verify(paymentClient, never()).validatePin(anyString(), any(ValidatePinRequest.class));
        verify(paymentClient, never()).createBoletoPayment(anyString(), any(CreateBoletoPaymentRequest.class));
    }

    @Test
    void testPagarBoleto_InvalidPin() {
        // Arrange
        ValidateBarcodeResponse barcodeResponse = new ValidateBarcodeResponse(
                true,
                barcode,
                new BigDecimal("150.00"),
                LocalDate.now().plusDays(5),
                "Empresa ABC",
                "12345678900",
                "Boleto válido"
        );

        ValidatePinResponse pinResponse = new ValidatePinResponse(
                false,
                2,
                false,
                "PIN inválido"
        );

        when(paymentClient.validateBarcode(any(ValidateBarcodeRequest.class)))
                .thenReturn(barcodeResponse);
        when(paymentClient.validatePin(eq(cardId), any(ValidatePinRequest.class)))
                .thenReturn(pinResponse);

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                boletoService.pagarBoleto(barcode, accountNumber, branchCode, cardId, pin, description)
        );

        assertTrue(exception.getMessage().contains("inválid"));
        assertTrue(exception.getMessage().contains("2"));
        verify(paymentClient, times(1)).validateBarcode(any(ValidateBarcodeRequest.class));
        verify(paymentClient, times(1)).validatePin(eq(cardId), any(ValidatePinRequest.class));
        verify(paymentClient, never()).createBoletoPayment(anyString(), any(CreateBoletoPaymentRequest.class));
    }

    @Test
    void testPagarBoleto_CardBlocked() {
        // Arrange
        ValidateBarcodeResponse barcodeResponse = new ValidateBarcodeResponse(
                true,
                barcode,
                new BigDecimal("150.00"),
                LocalDate.now().plusDays(5),
                "Empresa ABC",
                "12345678900",
                "Boleto válido"
        );

        ValidatePinResponse pinResponse = new ValidatePinResponse(
                false,
                0,
                true,
                "Cartão bloqueado"
        );

        when(paymentClient.validateBarcode(any(ValidateBarcodeRequest.class)))
                .thenReturn(barcodeResponse);
        when(paymentClient.validatePin(eq(cardId), any(ValidatePinRequest.class)))
                .thenReturn(pinResponse);

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                boletoService.pagarBoleto(barcode, accountNumber, branchCode, cardId, pin, description)
        );

        assertTrue(exception.getMessage().contains("bloqueado"));
        verify(paymentClient, times(1)).validateBarcode(any(ValidateBarcodeRequest.class));
        verify(paymentClient, times(1)).validatePin(eq(cardId), any(ValidatePinRequest.class));
        verify(paymentClient, never()).createBoletoPayment(anyString(), any(CreateBoletoPaymentRequest.class));
    }

    @Test
    void testValidarBoleto_Success() {
        // Arrange
        ValidateBarcodeResponse expectedResponse = new ValidateBarcodeResponse(
                true,
                barcode,
                new BigDecimal("150.00"),
                LocalDate.now().plusDays(5),
                "Empresa ABC",
                "12345678900",
                "Boleto válido"
        );

        when(paymentClient.validateBarcode(any(ValidateBarcodeRequest.class)))
                .thenReturn(expectedResponse);

        // Act
        ValidateBarcodeResponse result = boletoService.validarBoleto(barcode);

        // Assert
        assertNotNull(result);
        assertTrue(result.valid());
        assertEquals(new BigDecimal("150.00"), result.amount());
        verify(paymentClient, times(1)).validateBarcode(any(ValidateBarcodeRequest.class));
    }

    @Test
    void testConsultarStatusPagamento_Success() {
        // Arrange
        String paymentId = "payment-123";
        PaymentStatusResponse expectedResponse = new PaymentStatusResponse(
                paymentId,
                "COMPLETED",
                "BOLETO",
                new BigDecimal("150.00"),
                LocalDateTime.now().minusMinutes(10),
                LocalDateTime.now().minusMinutes(5),
                null,
                null
        );

        when(paymentClient.getBoletoPaymentStatus(paymentId))
                .thenReturn(expectedResponse);

        // Act
        PaymentStatusResponse result = boletoService.consultarStatusPagamento(paymentId);

        // Assert
        assertNotNull(result);
        assertEquals(paymentId, result.paymentId());
        assertEquals("COMPLETED", result.status());
        verify(paymentClient, times(1)).getBoletoPaymentStatus(paymentId);
    }
}

