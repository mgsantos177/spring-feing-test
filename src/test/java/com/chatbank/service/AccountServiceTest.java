package com.chatbank.service;

import com.chatbank.client.AccountClient;
import com.chatbank.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Testes unitários para AccountService.
 */
@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountClient accountClient;

    @InjectMocks
    private AccountService accountService;

    private AccountDetailsResponse sampleResponse;
    private List<BoletoDDA> sampleBoletos;

    @BeforeEach
    void setUp() {
        // Cria múltiplos tipos de saldo
        List<CurrentBalance> balances = Arrays.asList(
                new CurrentBalance(BalanceType.GENERAL, new BigDecimal("10000.00"), "BRL"),
                new CurrentBalance(BalanceType.AVAILABLE, new BigDecimal("8500.00"), "BRL"),
                new CurrentBalance(BalanceType.BLOCKED, new BigDecimal("1000.00"), "BRL"),
                new CurrentBalance(BalanceType.RESERVED, new BigDecimal("500.00"), "BRL")
        );
        
        sampleResponse = new AccountDetailsResponse(
                "12345-6",
                "0001",
                "João Silva",
                "CHECKING",
                balances,
                "ACTIVE"
        );
        
        // Cria boletos de exemplo
        sampleBoletos = Arrays.asList(
                new BoletoDDA(
                        "BOL001",
                        "12345678901234567890123456789012345678901234567",
                        LocalDate.now().plusDays(10),
                        new BigDecimal("150.00"),
                        "Empresa ABC",
                        "12345678900",
                        "PENDING",
                        LocalDate.now()
                ),
                new BoletoDDA(
                        "BOL002",
                        "98765432109876543210987654321098765432109876543",
                        LocalDate.now().plusDays(5),
                        new BigDecimal("300.00"),
                        "Empresa XYZ",
                        "12345678900",
                        "PENDING",
                        LocalDate.now()
                ),
                new BoletoDDA(
                        "BOL003",
                        "11111111111111111111111111111111111111111111111",
                        LocalDate.now().minusDays(1),
                        new BigDecimal("200.00"),
                        "Empresa DEF",
                        "12345678900",
                        "PAID",
                        LocalDate.now().minusDays(10)
                )
        );
    }

    @Test
    void testGetAccountDetails_Success() {
        // Arrange
        when(accountClient.getAccountDetails(any(AccountDetailsRequest.class)))
                .thenReturn(sampleResponse);

        // Act
        AccountDetailsResponse result = accountService.getAccountDetails("12345-6", "0001");

        // Assert
        assertNotNull(result);
        assertEquals("12345-6", result.accountNumber());
        assertEquals("0001", result.branchCode());
        assertEquals("João Silva", result.accountHolder());
        assertEquals(4, result.currentBalance().size());
        verify(accountClient, times(1)).getAccountDetails(any(AccountDetailsRequest.class));
    }

    @Test
    void testGetGeneralBalance_Found() {
        // Arrange
        when(accountClient.getAccountDetails(any(AccountDetailsRequest.class)))
                .thenReturn(sampleResponse);

        // Act
        Optional<CurrentBalance> result = accountService.getGeneralBalance("12345-6", "0001");

        // Assert
        assertTrue(result.isPresent());
        assertEquals(BalanceType.GENERAL, result.get().type());
        assertEquals(new BigDecimal("10000.00"), result.get().amount());
        assertEquals("BRL", result.get().currency());
        verify(accountClient, times(1)).getAccountDetails(any(AccountDetailsRequest.class));
    }

    @Test
    void testGetGeneralBalance_NotFound() {
        // Arrange - Cria resposta sem saldo GENERAL
        List<CurrentBalance> balancesWithoutGeneral = Arrays.asList(
                new CurrentBalance(BalanceType.AVAILABLE, new BigDecimal("8500.00"), "BRL"),
                new CurrentBalance(BalanceType.BLOCKED, new BigDecimal("1000.00"), "BRL")
        );
        
        AccountDetailsResponse responseWithoutGeneral = new AccountDetailsResponse(
                "12345-6",
                "0001",
                "João Silva",
                "CHECKING",
                balancesWithoutGeneral,
                "ACTIVE"
        );
        
        when(accountClient.getAccountDetails(any(AccountDetailsRequest.class)))
                .thenReturn(responseWithoutGeneral);

        // Act
        Optional<CurrentBalance> result = accountService.getGeneralBalance("12345-6", "0001");

        // Assert
        assertFalse(result.isPresent());
        verify(accountClient, times(1)).getAccountDetails(any(AccountDetailsRequest.class));
    }

    @Test
    void testGetGeneralBalanceAmount_Found() {
        // Arrange
        when(accountClient.getAccountDetails(any(AccountDetailsRequest.class)))
                .thenReturn(sampleResponse);

        // Act
        BigDecimal result = accountService.getGeneralBalanceAmount("12345-6", "0001");

        // Assert
        assertEquals(new BigDecimal("10000.00"), result);
        verify(accountClient, times(1)).getAccountDetails(any(AccountDetailsRequest.class));
    }

    @Test
    void testGetGeneralBalanceAmount_NotFound_ReturnsZero() {
        // Arrange - Cria resposta sem saldo GENERAL
        List<CurrentBalance> balancesWithoutGeneral = Collections.singletonList(
                new CurrentBalance(BalanceType.AVAILABLE, new BigDecimal("8500.00"), "BRL")
        );
        
        AccountDetailsResponse responseWithoutGeneral = new AccountDetailsResponse(
                "12345-6",
                "0001",
                "João Silva",
                "CHECKING",
                balancesWithoutGeneral,
                "ACTIVE"
        );
        
        when(accountClient.getAccountDetails(any(AccountDetailsRequest.class)))
                .thenReturn(responseWithoutGeneral);

        // Act
        BigDecimal result = accountService.getGeneralBalanceAmount("12345-6", "0001");

        // Assert
        assertEquals(BigDecimal.ZERO, result);
        verify(accountClient, times(1)).getAccountDetails(any(AccountDetailsRequest.class));
    }

    @Test
    void testGetPayerBoletos_Success() {
        // Arrange
        when(accountClient.getPayerBoletos()).thenReturn(sampleBoletos);

        // Act
        List<BoletoDDA> result = accountService.getPayerBoletos();

        // Assert
        assertNotNull(result);
        assertEquals(3, result.size());
        verify(accountClient, times(1)).getPayerBoletos();
    }

    @Test
    void testGetPendingBoletos_FiltersCorrectly() {
        // Arrange
        when(accountClient.getPayerBoletos()).thenReturn(sampleBoletos);

        // Act
        List<BoletoDDA> result = accountService.getPendingBoletos();

        // Assert
        assertNotNull(result);
        assertEquals(2, result.size()); // Apenas BOL001 e BOL002 são PENDING
        assertTrue(result.stream().allMatch(b -> "PENDING".equals(b.status())));
        verify(accountClient, times(1)).getPayerBoletos();
    }

    @Test
    void testGetTotalPendingBoletosAmount_CalculatesCorrectly() {
        // Arrange
        when(accountClient.getPayerBoletos()).thenReturn(sampleBoletos);

        // Act
        BigDecimal result = accountService.getTotalPendingBoletosAmount();

        // Assert
        // BOL001 (150.00) + BOL002 (300.00) = 450.00
        assertEquals(new BigDecimal("450.00"), result);
        verify(accountClient, times(1)).getPayerBoletos();
    }

    @Test
    void testHasSufficientBalanceForBoletos_True() {
        // Arrange
        when(accountClient.getAccountDetails(any(AccountDetailsRequest.class)))
                .thenReturn(sampleResponse); // Saldo GENERAL: 10000.00
        when(accountClient.getPayerBoletos())
                .thenReturn(sampleBoletos); // Total boletos pendentes: 450.00

        // Act
        boolean result = accountService.hasSufficientBalanceForBoletos("12345-6", "0001");

        // Assert
        assertTrue(result); // 10000.00 >= 450.00
        verify(accountClient, times(1)).getAccountDetails(any(AccountDetailsRequest.class));
        verify(accountClient, times(1)).getPayerBoletos();
    }

    @Test
    void testHasSufficientBalanceForBoletos_False() {
        // Arrange - Cria conta com saldo baixo
        List<CurrentBalance> lowBalance = Collections.singletonList(
                new CurrentBalance(BalanceType.GENERAL, new BigDecimal("100.00"), "BRL")
        );
        
        AccountDetailsResponse lowBalanceResponse = new AccountDetailsResponse(
                "12345-6",
                "0001",
                "João Silva",
                "CHECKING",
                lowBalance,
                "ACTIVE"
        );
        
        when(accountClient.getAccountDetails(any(AccountDetailsRequest.class)))
                .thenReturn(lowBalanceResponse); // Saldo GENERAL: 100.00
        when(accountClient.getPayerBoletos())
                .thenReturn(sampleBoletos); // Total boletos pendentes: 450.00

        // Act
        boolean result = accountService.hasSufficientBalanceForBoletos("12345-6", "0001");

        // Assert
        assertFalse(result); // 100.00 < 450.00
        verify(accountClient, times(1)).getAccountDetails(any(AccountDetailsRequest.class));
        verify(accountClient, times(1)).getPayerBoletos();
    }

    @Test
    void testGetPayerBoletos_EmptyList() {
        // Arrange
        when(accountClient.getPayerBoletos()).thenReturn(Collections.emptyList());

        // Act
        List<BoletoDDA> result = accountService.getPayerBoletos();

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(accountClient, times(1)).getPayerBoletos();
    }

    @Test
    void testGetTotalPendingBoletosAmount_NoPendingBoletos() {
        // Arrange - Todos os boletos já pagos
        List<BoletoDDA> paidBoletos = Collections.singletonList(
                new BoletoDDA(
                        "BOL003",
                        "11111111111111111111111111111111111111111111111",
                        LocalDate.now().minusDays(1),
                        new BigDecimal("200.00"),
                        "Empresa DEF",
                        "12345678900",
                        "PAID",
                        LocalDate.now().minusDays(10)
                )
        );
        
        when(accountClient.getPayerBoletos()).thenReturn(paidBoletos);

        // Act
        BigDecimal result = accountService.getTotalPendingBoletosAmount();

        // Assert
        assertEquals(BigDecimal.ZERO, result);
        verify(accountClient, times(1)).getPayerBoletos();
    }
}

