package com.chatbank.service;

import com.chatbank.client.AccountClient;
import com.chatbank.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Serviço para operações relacionadas a contas bancárias.
 * 
 * Este serviço encapsula a lógica de negócio para:
 * - Consulta de detalhes de contas
 * - Filtragem de saldos por tipo
 * - Consulta de boletos DDA
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountClient accountClient;

    /**
     * Busca os detalhes completos de uma conta bancária.
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return Detalhes completos da conta incluindo todos os tipos de saldo
     */
    public AccountDetailsResponse getAccountDetails(String accountNumber, String branchCode) {
        log.info("Buscando detalhes da conta: {} - Agência: {}", accountNumber, branchCode);
        
        try {
            AccountDetailsRequest request = new AccountDetailsRequest(accountNumber, branchCode);
            AccountDetailsResponse response = accountClient.getAccountDetails(request);
            
            log.info("Detalhes da conta obtidos com sucesso. Titular: {}, Status: {}", 
                    response.accountHolder(), response.status());
            
            return response;
            
        } catch (Exception e) {
            log.error("Erro ao buscar detalhes da conta {} - {}: {}", 
                    accountNumber, branchCode, e.getMessage(), e);
            throw new RuntimeException("Falha ao buscar detalhes da conta", e);
        }
    }

    /**
     * Busca apenas o saldo do tipo GENERAL de uma conta.
     * 
     * O saldo GENERAL representa o saldo total da conta, incluindo valores
     * bloqueados e reservados. É o saldo "bruto" antes de aplicar restrições.
     * 
     * Lógica implementada:
     * 1. Busca todos os detalhes da conta (incluindo todos os tipos de saldo)
     * 2. Filtra apenas o saldo do tipo GENERAL
     * 3. Retorna o valor do saldo GENERAL ou vazio se não encontrado
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return Optional contendo o saldo GENERAL, ou empty se não encontrado
     */
    public Optional<CurrentBalance> getGeneralBalance(String accountNumber, String branchCode) {
        log.info("Buscando saldo GENERAL da conta: {} - Agência: {}", accountNumber, branchCode);
        
        try {
            // Busca os detalhes completos da conta
            AccountDetailsResponse accountDetails = getAccountDetails(accountNumber, branchCode);
            
            // Filtra apenas o saldo do tipo GENERAL
            Optional<CurrentBalance> generalBalance = accountDetails.currentBalance().stream()
                    .filter(balance -> balance.type() == BalanceType.GENERAL)
                    .findFirst();
            
            if (generalBalance.isPresent()) {
                CurrentBalance balance = generalBalance.get();
                log.info("Saldo GENERAL encontrado: {} {}", 
                        balance.amount(), balance.currency());
            } else {
                log.warn("Saldo GENERAL não encontrado para a conta {} - {}", 
                        accountNumber, branchCode);
            }
            
            return generalBalance;
            
        } catch (Exception e) {
            log.error("Erro ao buscar saldo GENERAL da conta {} - {}: {}", 
                    accountNumber, branchCode, e.getMessage(), e);
            throw new RuntimeException("Falha ao buscar saldo GENERAL", e);
        }
    }

    /**
     * Busca apenas o valor do saldo GENERAL, sem os metadados.
     * 
     * Método de conveniência para quando você só precisa do valor numérico.
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return Valor do saldo GENERAL, ou BigDecimal.ZERO se não encontrado
     */
    public BigDecimal getGeneralBalanceAmount(String accountNumber, String branchCode) {
        log.debug("Buscando apenas o valor do saldo GENERAL: {} - {}", accountNumber, branchCode);
        
        return getGeneralBalance(accountNumber, branchCode)
                .map(CurrentBalance::amount)
                .orElse(BigDecimal.ZERO);
    }

    /**
     * Busca todos os boletos DDA disponíveis para o pagador autenticado.
     * 
     * DDA (Débito Direto Autorizado) é um serviço que permite ao cliente
     * autorizar o banco a receber automaticamente os boletos de cobrança
     * registrados em seu CPF/CNPJ.
     * 
     * Os boletos retornados são aqueles:
     * - Registrados no DDA do pagador
     * - Pendentes de pagamento
     * - Ainda não vencidos (ou dentro do prazo de tolerância)
     * 
     * @return Lista de boletos DDA disponíveis
     */
    public List<BoletoDDA> getPayerBoletos() {
        log.info("Buscando boletos DDA do pagador");
        
        try {
            List<BoletoDDA> boletos = accountClient.getPayerBoletos();
            
            log.info("Encontrados {} boletos DDA", boletos.size());
            
            if (log.isDebugEnabled() && !boletos.isEmpty()) {
                boletos.forEach(boleto -> 
                    log.debug("Boleto DDA: ID={}, Vencimento={}, Valor={}, Status={}", 
                            boleto.boletoId(), boleto.dueDate(), boleto.amount(), boleto.status())
                );
            }
            
            return boletos;
            
        } catch (Exception e) {
            log.error("Erro ao buscar boletos DDA: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao buscar boletos DDA", e);
        }
    }

    /**
     * Busca apenas boletos DDA pendentes de pagamento.
     * 
     * Filtra os boletos para retornar apenas aqueles com status "PENDING".
     * 
     * @return Lista de boletos DDA pendentes
     */
    public List<BoletoDDA> getPendingBoletos() {
        log.info("Buscando apenas boletos DDA pendentes");
        
        List<BoletoDDA> allBoletos = getPayerBoletos();
        
        List<BoletoDDA> pendingBoletos = allBoletos.stream()
                .filter(boleto -> "PENDING".equals(boleto.status()))
                .toList();
        
        log.info("Encontrados {} boletos DDA pendentes de {} total", 
                pendingBoletos.size(), allBoletos.size());
        
        return pendingBoletos;
    }

    /**
     * Calcula o valor total dos boletos DDA pendentes.
     * 
     * Útil para exibir ao usuário o total de dívidas pendentes no DDA.
     * 
     * @return Valor total dos boletos pendentes
     */
    public BigDecimal getTotalPendingBoletosAmount() {
        log.info("Calculando valor total de boletos DDA pendentes");
        
        List<BoletoDDA> pendingBoletos = getPendingBoletos();
        
        BigDecimal total = pendingBoletos.stream()
                .map(BoletoDDA::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        log.info("Valor total de boletos pendentes: {}", total);
        
        return total;
    }

    /**
     * Verifica se uma conta tem saldo suficiente para pagar todos os boletos DDA pendentes.
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return true se o saldo GENERAL é suficiente para pagar todos os boletos
     */
    public boolean hasSufficientBalanceForBoletos(String accountNumber, String branchCode) {
        log.info("Verificando se conta {} - {} tem saldo suficiente para boletos DDA", 
                accountNumber, branchCode);
        
        BigDecimal balance = getGeneralBalanceAmount(accountNumber, branchCode);
        BigDecimal totalBoletos = getTotalPendingBoletosAmount();
        
        boolean sufficient = balance.compareTo(totalBoletos) >= 0;
        
        log.info("Saldo: {}, Total boletos: {}, Suficiente: {}", 
                balance, totalBoletos, sufficient);
        
        return sufficient;
    }
}

