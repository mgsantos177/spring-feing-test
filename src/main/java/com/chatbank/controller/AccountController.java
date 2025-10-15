package com.chatbank.controller;

import com.chatbank.dto.AccountDetailsResponse;
import com.chatbank.dto.BoletoDDA;
import com.chatbank.dto.CurrentBalance;
import com.chatbank.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Controller REST para operações relacionadas a contas bancárias.
 * 
 * Este controller expõe endpoints para:
 * - Consultar detalhes de contas
 * - Consultar saldos
 * - Consultar boletos DDA
 */
@Slf4j
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    /**
     * Busca os detalhes completos de uma conta bancária.
     * 
     * Exemplo de chamada:
     * GET http://localhost:8080/api/accounts/12345-6/0001
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return Detalhes completos da conta incluindo todos os saldos
     */
    @GetMapping("/{accountNumber}/{branchCode}")
    public ResponseEntity<AccountDetailsResponse> getAccountDetails(
            @PathVariable String accountNumber,
            @PathVariable String branchCode) {
        
        log.info("GET /api/accounts/{}/{}", accountNumber, branchCode);
        
        AccountDetailsResponse response = accountService.getAccountDetails(accountNumber, branchCode);
        return ResponseEntity.ok(response);
    }

    /**
     * Busca apenas o saldo GENERAL de uma conta.
     * 
     * Exemplo de chamada:
     * GET http://localhost:8080/api/accounts/12345-6/0001/balance/general
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return Saldo GENERAL ou 404 se não encontrado
     */
    @GetMapping("/{accountNumber}/{branchCode}/balance/general")
    public ResponseEntity<CurrentBalance> getGeneralBalance(
            @PathVariable String accountNumber,
            @PathVariable String branchCode) {
        
        log.info("GET /api/accounts/{}/{}/balance/general", accountNumber, branchCode);
        
        Optional<CurrentBalance> balance = accountService.getGeneralBalance(accountNumber, branchCode);
        
        return balance
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Busca apenas o valor do saldo GENERAL (sem metadados).
     * 
     * Exemplo de chamada:
     * GET http://localhost:8080/api/accounts/12345-6/0001/balance/general/amount
     * 
     * Retorna JSON: { "amount": 10000.00 }
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return Objeto contendo apenas o valor do saldo
     */
    @GetMapping("/{accountNumber}/{branchCode}/balance/general/amount")
    public ResponseEntity<Map<String, BigDecimal>> getGeneralBalanceAmount(
            @PathVariable String accountNumber,
            @PathVariable String branchCode) {
        
        log.info("GET /api/accounts/{}/{}/balance/general/amount", accountNumber, branchCode);
        
        BigDecimal amount = accountService.getGeneralBalanceAmount(accountNumber, branchCode);
        
        Map<String, BigDecimal> response = new HashMap<>();
        response.put("amount", amount);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Busca todos os boletos DDA do pagador autenticado.
     * 
     * Exemplo de chamada:
     * GET http://localhost:8080/api/accounts/boletos
     * 
     * @return Lista de todos os boletos DDA
     */
    @GetMapping("/boletos")
    public ResponseEntity<List<BoletoDDA>> getPayerBoletos() {
        log.info("GET /api/accounts/boletos");
        
        List<BoletoDDA> boletos = accountService.getPayerBoletos();
        return ResponseEntity.ok(boletos);
    }

    /**
     * Busca apenas boletos DDA pendentes de pagamento.
     * 
     * Exemplo de chamada:
     * GET http://localhost:8080/api/accounts/boletos/pending
     * 
     * @return Lista de boletos DDA pendentes
     */
    @GetMapping("/boletos/pending")
    public ResponseEntity<List<BoletoDDA>> getPendingBoletos() {
        log.info("GET /api/accounts/boletos/pending");
        
        List<BoletoDDA> boletos = accountService.getPendingBoletos();
        return ResponseEntity.ok(boletos);
    }

    /**
     * Calcula o valor total dos boletos DDA pendentes.
     * 
     * Exemplo de chamada:
     * GET http://localhost:8080/api/accounts/boletos/pending/total
     * 
     * Retorna JSON: { "total": 450.00 }
     * 
     * @return Objeto contendo o valor total
     */
    @GetMapping("/boletos/pending/total")
    public ResponseEntity<Map<String, BigDecimal>> getTotalPendingBoletosAmount() {
        log.info("GET /api/accounts/boletos/pending/total");
        
        BigDecimal total = accountService.getTotalPendingBoletosAmount();
        
        Map<String, BigDecimal> response = new HashMap<>();
        response.put("total", total);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Verifica se uma conta tem saldo suficiente para pagar todos os boletos DDA pendentes.
     * 
     * Exemplo de chamada:
     * GET http://localhost:8080/api/accounts/12345-6/0001/balance/sufficient
     * 
     * Retorna JSON: 
     * {
     *   "sufficient": true,
     *   "balance": 10000.00,
     *   "totalBoletos": 450.00,
     *   "remaining": 9550.00
     * }
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return Objeto com informações sobre suficiência de saldo
     */
    @GetMapping("/{accountNumber}/{branchCode}/balance/sufficient")
    public ResponseEntity<Map<String, Object>> checkSufficientBalance(
            @PathVariable String accountNumber,
            @PathVariable String branchCode) {
        
        log.info("GET /api/accounts/{}/{}/balance/sufficient", accountNumber, branchCode);
        
        boolean sufficient = accountService.hasSufficientBalanceForBoletos(accountNumber, branchCode);
        BigDecimal balance = accountService.getGeneralBalanceAmount(accountNumber, branchCode);
        BigDecimal totalBoletos = accountService.getTotalPendingBoletosAmount();
        
        Map<String, Object> response = new HashMap<>();
        response.put("sufficient", sufficient);
        response.put("balance", balance);
        response.put("totalBoletos", totalBoletos);
        response.put("remaining", balance.subtract(totalBoletos));
        
        return ResponseEntity.ok(response);
    }
}

