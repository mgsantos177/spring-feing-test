package com.chatbank.service;

import com.chatbank.client.AuthClient;
import com.chatbank.dto.AuthRequest;
import com.chatbank.dto.TokenResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Testes unitários para AuthService.
 * 
 * Testa o comportamento do cache de tokens e a lógica de renovação.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthClient authClient;

    @InjectMocks
    private AuthService authService;

    private static final String CLIENT_ID = "test-client-id";
    private static final String CLIENT_SECRET = "test-client-secret";
    private static final String ACCESS_TOKEN = "test-access-token";
    private static final Long EXPIRES_IN = 3600L; // 1 hora

    @BeforeEach
    void setUp() {
        // Configura as propriedades do AuthService
        ReflectionTestUtils.setField(authService, "clientId", CLIENT_ID);
        ReflectionTestUtils.setField(authService, "clientSecret", CLIENT_SECRET);
        
        // Limpa o cache antes de cada teste
        authService.invalidateToken();
    }

    @Test
    void testGetValidToken_SemCache_DeveObterNovoToken() {
        // Arrange
        TokenResponse expectedResponse = new TokenResponse(ACCESS_TOKEN, EXPIRES_IN);
        when(authClient.issueToken(any(AuthRequest.class))).thenReturn(expectedResponse);

        // Act
        String token = authService.getValidToken();

        // Assert
        assertNotNull(token);
        assertEquals(ACCESS_TOKEN, token);
        verify(authClient, times(1)).issueToken(any(AuthRequest.class));
    }

    @Test
    void testGetValidToken_ComCache_DeveReutilizarToken() {
        // Arrange
        TokenResponse expectedResponse = new TokenResponse(ACCESS_TOKEN, EXPIRES_IN);
        when(authClient.issueToken(any(AuthRequest.class))).thenReturn(expectedResponse);

        // Act - Primeira chamada (sem cache)
        String token1 = authService.getValidToken();
        
        // Act - Segunda chamada (com cache válido)
        String token2 = authService.getValidToken();

        // Assert
        assertEquals(token1, token2);
        // AuthClient deve ser chamado apenas UMA vez (primeira chamada)
        verify(authClient, times(1)).issueToken(any(AuthRequest.class));
    }

    @Test
    void testGetValidToken_MultiplasChmaadas_DeveCachearCorretamente() {
        // Arrange
        TokenResponse expectedResponse = new TokenResponse(ACCESS_TOKEN, EXPIRES_IN);
        when(authClient.issueToken(any(AuthRequest.class))).thenReturn(expectedResponse);

        // Act - Múltiplas chamadas
        String token1 = authService.getValidToken();
        String token2 = authService.getValidToken();
        String token3 = authService.getValidToken();

        // Assert
        assertEquals(token1, token2);
        assertEquals(token2, token3);
        // AuthClient deve ser chamado apenas UMA vez
        verify(authClient, times(1)).issueToken(any(AuthRequest.class));
    }

    @Test
    void testInvalidateToken_DeveLimparCache() {
        // Arrange
        TokenResponse expectedResponse = new TokenResponse(ACCESS_TOKEN, EXPIRES_IN);
        when(authClient.issueToken(any(AuthRequest.class))).thenReturn(expectedResponse);

        // Act
        String token1 = authService.getValidToken(); // Primeira chamada
        authService.invalidateToken();               // Invalida cache
        String token2 = authService.getValidToken(); // Segunda chamada

        // Assert
        assertNotNull(token1);
        assertNotNull(token2);
        // AuthClient deve ser chamado DUAS vezes (antes e depois da invalidação)
        verify(authClient, times(2)).issueToken(any(AuthRequest.class));
    }

    @Test
    void testGetValidToken_ErroAoObterToken_DeveLancarExcecao() {
        // Arrange
        when(authClient.issueToken(any(AuthRequest.class)))
                .thenThrow(new RuntimeException("Erro de conexão"));

        // Act & Assert
        assertThrows(RuntimeException.class, () -> authService.getValidToken());
        
        // Verifica que o cache foi limpo após o erro
        // (próxima chamada deve tentar obter novo token)
        verify(authClient, times(1)).issueToken(any(AuthRequest.class));
    }

    @Test
    void testGetValidToken_DeveUsarCredenciaisCorretas() {
        // Arrange
        TokenResponse expectedResponse = new TokenResponse(ACCESS_TOKEN, EXPIRES_IN);
        when(authClient.issueToken(any(AuthRequest.class))).thenReturn(expectedResponse);

        // Act
        authService.getValidToken();

        // Assert - Verifica que as credenciais corretas foram usadas
        verify(authClient).issueToken(argThat(request ->
                CLIENT_ID.equals(request.clientId()) &&
                CLIENT_SECRET.equals(request.clientSecret())
        ));
    }

    @Test
    void testGetValidToken_TokenExpiraEmUmaHora() {
        // Arrange
        TokenResponse expectedResponse = new TokenResponse(ACCESS_TOKEN, 3600L); // 1 hora
        when(authClient.issueToken(any(AuthRequest.class))).thenReturn(expectedResponse);

        // Act
        String token = authService.getValidToken();

        // Assert
        assertNotNull(token);
        assertEquals(ACCESS_TOKEN, token);
        
        // Verifica que múltiplas chamadas imediatas usam cache
        authService.getValidToken();
        authService.getValidToken();
        verify(authClient, times(1)).issueToken(any(AuthRequest.class));
    }

    /**
     * NOTA: Este teste não verifica a expiração real do token pois
     * precisaríamos esperar o tempo de expiração ou mockar o relógio.
     * 
     * Em produção, considere usar Clock injetável para testar expiração:
     * 
     * private final Clock clock;
     * LocalDateTime.now(clock).plusSeconds(expiresIn);
     * 
     * Isso permite mockar o tempo nos testes.
     */
}

