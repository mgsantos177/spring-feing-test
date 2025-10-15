package com.chatbank.service;

import com.chatbank.dto.BoletoDDA;
import com.chatbank.dto.CreateBoletoPaymentResponse;
import com.chatbank.dto.CreatePixPaymentResponse;
import com.chatbank.dto.CurrentBalance;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Camada de abstração para integração com IA (Spring AI).
 * 
 * Esta classe fornece ferramentas (tools) de alto nível que podem ser
 * chamadas por um assistente de IA para realizar operações bancárias.
 * 
 * Cada método é anotado com @Tool para que a IA entenda sua função
 * e possa decidir quando chamá-lo baseado na solicitação do usuário.
 * 
 * IMPORTANTE: Todos os métodos desta classe devem:
 * - Ter descrições claras e completas via @Tool
 * - Retornar strings ou tipos simples que a IA possa interpretar
 * - Tratar exceções e retornar mensagens amigáveis
 * - Logar as operações para auditoria
 */
@Slf4j
@Component("bankingTools")
@RequiredArgsConstructor
public class BankingTools {

    private final AccountService accountService;
    private final BoletoService boletoService;
    private final PixService pixService;

    /**
     * Consulta o saldo disponível na conta do cliente.
     * 
     * Este método busca especificamente o saldo do tipo GENERAL,
     * que representa o saldo total da conta.
     * 
     * @param accountNumber Número da conta no formato "12345-6"
     * @param branchCode    Código da agência (ex: "0001")
     * @return String descritiva com o valor do saldo ou mensagem de erro
     */
    @Tool(description = "Consulta o saldo GERAL disponível na conta bancária do cliente. " +
            "Retorna o valor total disponível para uso. " +
            "Parâmetros necessários: accountNumber (número da conta no formato 12345-6) e branchCode (código da agência com 4 dígitos)")
    public String consultarSaldo(String accountNumber, String branchCode) {
        log.info("IA solicitou consulta de saldo para conta: {} - {}", accountNumber, branchCode);
        
        try {
            Optional<CurrentBalance> balance = accountService.getGeneralBalance(accountNumber, branchCode);
            
            if (balance.isPresent()) {
                BigDecimal amount = balance.get().amount();
                String currency = balance.get().currency();
                
                log.info("Saldo consultado com sucesso: {} {}", amount, currency);
                return String.format("Saldo disponível: %s %s", currency, amount);
            } else {
                log.warn("Saldo GENERAL não encontrado para conta {} - {}", accountNumber, branchCode);
                return "Não foi possível consultar o saldo. Tipo de saldo GENERAL não encontrado.";
            }
            
        } catch (Exception e) {
            log.error("Erro ao consultar saldo via IA: {}", e.getMessage(), e);
            return "Erro ao consultar saldo: " + e.getMessage();
        }
    }

    /**
     * Consulta apenas o valor numérico do saldo, sem formatação.
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return Valor do saldo ou zero se não encontrado
     */
    @Tool(description = "Consulta apenas o valor numérico do saldo GERAL da conta, sem formatação. " +
            "Útil quando a IA precisa do valor para cálculos ou comparações. " +
            "Retorna um BigDecimal com o valor exato.")
    public BigDecimal consultarSaldoNumerico(String accountNumber, String branchCode) {
        log.info("IA solicitou valor numérico do saldo para conta: {} - {}", accountNumber, branchCode);
        
        try {
            return accountService.getGeneralBalanceAmount(accountNumber, branchCode);
        } catch (Exception e) {
            log.error("Erro ao consultar saldo numérico via IA: {}", e.getMessage(), e);
            return BigDecimal.ZERO;
        }
    }

    /**
     * Paga um boleto bancário usando a linha digitável e a senha transacional.
     * 
     * Este método orquestra o fluxo completo:
     * 1. Valida o código de barras
     * 2. Valida a senha transacional
     * 3. Cria o pagamento
     * 
     * @param linhaDigitavel Código de barras do boleto (47 ou 48 dígitos)
     * @param accountNumber  Número da conta debitante
     * @param branchCode     Código da agência
     * @param cardId         ID do cartão para validação de senha
     * @param senhaTransacional Senha de 4 dígitos
     * @return String com confirmação do pagamento ou mensagem de erro
     */
    @Tool(description = "Paga um boleto bancário usando o código de barras (linha digitável) e valida com a senha transacional. " +
            "Valida o boleto, verifica a senha do usuário e processa o pagamento. " +
            "Retorna o ID do pagamento, status e código de autenticação se bem-sucedido. " +
            "Parâmetros: linhaDigitavel (47-48 dígitos), accountNumber, branchCode, cardId, senhaTransacional (4 dígitos)")
    public String pagarBoleto(
            String linhaDigitavel,
            String accountNumber,
            String branchCode,
            String cardId,
            String senhaTransacional) {
        
        log.info("IA solicitou pagamento de boleto para conta: {} - {}", accountNumber, branchCode);
        
        try {
            CreateBoletoPaymentResponse response = boletoService.pagarBoleto(
                    linhaDigitavel,
                    accountNumber,
                    branchCode,
                    cardId,
                    senhaTransacional,
                    "Pagamento via assistente IA"
            );
            
            String resultado = String.format(
                    "Pagamento realizado com sucesso!\n" +
                    "ID do Pagamento: %s\n" +
                    "Status: %s\n" +
                    "Valor: R$ %s\n" +
                    "Código de Autenticação: %s",
                    response.paymentId(),
                    response.status(),
                    response.amount(),
                    response.authenticationCode()
            );
            
            log.info("Boleto pago com sucesso via IA. Payment ID: {}", response.paymentId());
            return resultado;
            
        } catch (Exception e) {
            log.error("Erro ao pagar boleto via IA: {}", e.getMessage(), e);
            return "Erro ao pagar boleto: " + e.getMessage();
        }
    }

    /**
     * Realiza um pagamento Pix para uma chave Pix com um valor e senha transacional.
     * 
     * Tipos de chave suportados:
     * - CPF (11 dígitos)
     * - CNPJ (14 dígitos)
     * - EMAIL (email válido)
     * - PHONE (telefone com DDD)
     * - EVP (chave aleatória)
     * 
     * @param chavePix          Chave Pix do destinatário
     * @param tipoChave         Tipo da chave (CPF, CNPJ, EMAIL, PHONE, EVP)
     * @param valor             Valor do pagamento
     * @param accountNumber     Número da conta debitante
     * @param branchCode        Código da agência
     * @param cardId            ID do cartão para validação
     * @param senhaTransacional Senha de 4 dígitos
     * @return String com confirmação do Pix ou mensagem de erro
     */
    @Tool(description = "Realiza um pagamento Pix para uma chave Pix (CPF, CNPJ, email, telefone ou chave aleatória). " +
            "Valida a chave no DICT do Banco Central, verifica a senha transacional e processa o pagamento em tempo real. " +
            "Retorna o ID do pagamento, End-to-End ID e status. " +
            "Parâmetros: chavePix (a chave do destinatário), tipoChave (CPF/CNPJ/EMAIL/PHONE/EVP), valor (BigDecimal), accountNumber, branchCode, cardId, senhaTransacional (4 dígitos)")
    public String pagarPixComChave(
            String chavePix,
            String tipoChave,
            BigDecimal valor,
            String accountNumber,
            String branchCode,
            String cardId,
            String senhaTransacional) {
        
        log.info("IA solicitou pagamento Pix via chave: {} (tipo: {})", chavePix, tipoChave);
        
        try {
            CreatePixPaymentResponse response = pixService.pagarPix(
                    chavePix,
                    tipoChave,
                    valor,
                    accountNumber,
                    branchCode,
                    cardId,
                    senhaTransacional,
                    "Pagamento Pix via assistente IA"
            );
            
            String resultado = String.format(
                    "Pix enviado com sucesso!\n" +
                    "ID do Pagamento: %s\n" +
                    "End-to-End ID: %s\n" +
                    "Status: %s\n" +
                    "Valor: R$ %s\n" +
                    "Chave do destinatário: %s",
                    response.paymentId(),
                    response.endToEndId(),
                    response.status(),
                    response.amount(),
                    response.pixKey()
            );
            
            log.info("Pix enviado com sucesso via IA. Payment ID: {}, E2E: {}", 
                    response.paymentId(), response.endToEndId());
            return resultado;
            
        } catch (Exception e) {
            log.error("Erro ao enviar Pix via IA: {}", e.getMessage(), e);
            return "Erro ao enviar Pix: " + e.getMessage();
        }
    }

    /**
     * Realiza um pagamento Pix usando código Copia e Cola (QR Code).
     * 
     * O código Pix Copia e Cola já contém todas as informações necessárias
     * (destinatário, valor, descrição).
     * 
     * @param codigoCopiaCola   Código Pix Copia e Cola completo
     * @param accountNumber     Número da conta debitante
     * @param branchCode        Código da agência
     * @param cardId            ID do cartão para validação
     * @param senhaTransacional Senha de 4 dígitos
     * @return String com confirmação do Pix ou mensagem de erro
     */
    @Tool(description = "Realiza um pagamento Pix usando um código Copia e Cola (QR Code Pix). " +
            "O código já contém todas as informações do pagamento (destinatário, valor, descrição). " +
            "Decodifica o código, valida a senha e processa o Pix. " +
            "Retorna o ID do pagamento, End-to-End ID e confirmação. " +
            "Parâmetros: codigoCopiaCola (string longa com código QR), accountNumber, branchCode, cardId, senhaTransacional (4 dígitos)")
    public String pagarPixCopiaCola(
            String codigoCopiaCola,
            String accountNumber,
            String branchCode,
            String cardId,
            String senhaTransacional) {
        
        log.info("IA solicitou pagamento Pix via Copia e Cola");
        
        try {
            CreatePixPaymentResponse response = pixService.pagarPixCopiaCola(
                    codigoCopiaCola,
                    accountNumber,
                    branchCode,
                    cardId,
                    senhaTransacional
            );
            
            String resultado = String.format(
                    "Pix enviado com sucesso!\n" +
                    "ID do Pagamento: %s\n" +
                    "End-to-End ID: %s\n" +
                    "Status: %s\n" +
                    "Valor: R$ %s",
                    response.paymentId(),
                    response.endToEndId(),
                    response.status(),
                    response.amount()
            );
            
            log.info("Pix via Copia e Cola enviado com sucesso via IA. Payment ID: {}", response.paymentId());
            return resultado;
            
        } catch (Exception e) {
            log.error("Erro ao enviar Pix via Copia e Cola (IA): {}", e.getMessage(), e);
            return "Erro ao enviar Pix via Copia e Cola: " + e.getMessage();
        }
    }

    /**
     * Consulta os últimos boletos registrados no DDA - Débito Direto Autorizado.
     * 
     * DDA é um serviço que permite ao cliente autorizar o banco a receber
     * automaticamente os boletos de cobrança registrados em seu CPF/CNPJ.
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência (não usado atualmente, mas mantido para consistência)
     * @return String formatada com a lista de boletos ou mensagem se vazio
     */
    @Tool(description = "Consulta os boletos registrados no DDA (Débito Direto Autorizado) do cliente. " +
            "DDA permite receber automaticamente boletos de cobrança registrados no CPF/CNPJ. " +
            "Retorna uma lista formatada dos boletos disponíveis com ID, beneficiário, valor, vencimento, status e código de barras. " +
            "Parâmetros: accountNumber, branchCode")
    public String consultarBoletosDDA(String accountNumber, String branchCode) {
        log.info("IA solicitou consulta de boletos DDA");
        
        try {
            List<BoletoDDA> boletos = accountService.getPayerBoletos();
            
            if (boletos.isEmpty()) {
                return "Nenhum boleto registrado no DDA no momento.";
            }
            
            StringBuilder resultado = new StringBuilder();
            resultado.append(String.format("Encontrados %d boleto(s) no DDA:\n\n", boletos.size()));
            
            int i = 1;
            for (BoletoDDA boleto : boletos) {
                resultado.append(String.format(
                        "%d. Boleto ID: %s\n" +
                        "   Beneficiário: %s\n" +
                        "   Valor: R$ %s\n" +
                        "   Vencimento: %s\n" +
                        "   Status: %s\n" +
                        "   Código de Barras: %s\n\n",
                        i++,
                        boleto.boletoId(),
                        boleto.beneficiary(),
                        boleto.amount(),
                        boleto.dueDate(),
                        boleto.status(),
                        boleto.barcode()
                ));
            }
            
            log.info("Consultados {} boletos DDA via IA", boletos.size());
            return resultado.toString();
            
        } catch (Exception e) {
            log.error("Erro ao consultar boletos DDA via IA: {}", e.getMessage(), e);
            return "Erro ao consultar boletos DDA: " + e.getMessage();
        }
    }

    /**
     * Consulta apenas os boletos DDA que estão pendentes de pagamento.
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return String formatada com boletos pendentes
     */
    @Tool(description = "Consulta apenas os boletos DDA que estão PENDENTES de pagamento. " +
            "Filtra apenas boletos com status PENDING que ainda precisam ser pagos. " +
            "Retorna lista formatada com beneficiário, valor, vencimento, código de barras e valor total pendente. " +
            "Útil para saber quais contas o cliente precisa pagar.")
    public String consultarBoletosDDAPendentes(String accountNumber, String branchCode) {
        log.info("IA solicitou consulta de boletos DDA pendentes");
        
        try {
            List<BoletoDDA> boletos = accountService.getPendingBoletos();
            
            if (boletos.isEmpty()) {
                return "Nenhum boleto pendente no DDA no momento.";
            }
            
            StringBuilder resultado = new StringBuilder();
            resultado.append(String.format("Encontrados %d boleto(s) PENDENTE(S):\n\n", boletos.size()));
            
            int i = 1;
            for (BoletoDDA boleto : boletos) {
                resultado.append(String.format(
                        "%d. %s - R$ %s - Vencimento: %s\n" +
                        "   Código de Barras: %s\n",
                        i++,
                        boleto.beneficiary(),
                        boleto.amount(),
                        boleto.dueDate(),
                        boleto.barcode()
                ));
            }
            
            BigDecimal total = accountService.getTotalPendingBoletosAmount();
            resultado.append(String.format("\nValor total pendente: R$ %s", total));
            
            log.info("Consultados {} boletos DDA pendentes via IA. Total: R$ {}", boletos.size(), total);
            return resultado.toString();
            
        } catch (Exception e) {
            log.error("Erro ao consultar boletos DDA pendentes via IA: {}", e.getMessage(), e);
            return "Erro ao consultar boletos pendentes: " + e.getMessage();
        }
    }

    /**
     * Verifica se a conta tem saldo suficiente para pagar todos os boletos DDA pendentes.
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return String descritiva informando se há saldo suficiente
     */
    @Tool(description = "Verifica se a conta bancária tem saldo suficiente para pagar todos os boletos DDA pendentes. " +
            "Compara o saldo GERAL atual com o valor total de todos os boletos pendentes. " +
            "Retorna se o saldo é suficiente ou não, mostrando saldo atual, total de boletos e diferença. " +
            "Útil antes de iniciar pagamentos em lote.")
    public String verificarSaldoParaBoletos(String accountNumber, String branchCode) {
        log.info("IA solicitou verificação de saldo para boletos DDA");
        
        try {
            boolean suficiente = accountService.hasSufficientBalanceForBoletos(accountNumber, branchCode);
            BigDecimal saldo = accountService.getGeneralBalanceAmount(accountNumber, branchCode);
            BigDecimal totalBoletos = accountService.getTotalPendingBoletosAmount();
            
            String resultado;
            if (suficiente) {
                BigDecimal sobra = saldo.subtract(totalBoletos);
                resultado = String.format(
                        "✓ Saldo SUFICIENTE para pagar todos os boletos!\n" +
                        "Saldo atual: R$ %s\n" +
                        "Total de boletos: R$ %s\n" +
                        "Saldo restante após pagamentos: R$ %s",
                        saldo, totalBoletos, sobra
                );
            } else {
                BigDecimal falta = totalBoletos.subtract(saldo);
                resultado = String.format(
                        "✗ Saldo INSUFICIENTE para pagar todos os boletos.\n" +
                        "Saldo atual: R$ %s\n" +
                        "Total de boletos: R$ %s\n" +
                        "Faltam: R$ %s",
                        saldo, totalBoletos, falta
                );
            }
            
            log.info("Verificação de saldo via IA: suficiente={}", suficiente);
            return resultado;
            
        } catch (Exception e) {
            log.error("Erro ao verificar saldo para boletos via IA: {}", e.getMessage(), e);
            return "Erro ao verificar saldo: " + e.getMessage();
        }
    }

    /**
     * Obtém os detalhes completos da conta bancária.
     * 
     * @param accountNumber Número da conta
     * @param branchCode    Código da agência
     * @return String formatada com os dados da conta
     */
    @Tool(description = "Consulta os detalhes completos da conta bancária do cliente. " +
            "Retorna informações como titular, número da conta, agência, tipo de conta (CHECKING/SAVINGS), " +
            "todos os tipos de saldo (GERAL, DISPONÍVEL, BLOQUEADO, RESERVADO) e status da conta (ACTIVE/BLOCKED/CLOSED). " +
            "Útil para obter visão completa da conta.")
    public String consultarDetalhesdaConta(String accountNumber, String branchCode) {
        log.info("IA solicitou detalhes da conta: {} - {}", accountNumber, branchCode);
        
        try {
            var detalhes = accountService.getAccountDetails(accountNumber, branchCode);
            
            StringBuilder resultado = new StringBuilder();
            resultado.append("DETALHES DA CONTA\n");
            resultado.append("================\n\n");
            resultado.append(String.format("Titular: %s\n", detalhes.accountHolder()));
            resultado.append(String.format("Conta: %s\n", detalhes.accountNumber()));
            resultado.append(String.format("Agência: %s\n", detalhes.branchCode()));
            resultado.append(String.format("Tipo: %s\n", detalhes.accountType()));
            resultado.append(String.format("Status: %s\n\n", detalhes.status()));
            
            resultado.append("SALDOS:\n");
            for (CurrentBalance balance : detalhes.currentBalance()) {
                resultado.append(String.format("  %s: %s %s\n", 
                        balance.type(), 
                        balance.currency(), 
                        balance.amount()));
            }
            
            log.info("Detalhes da conta consultados via IA");
            return resultado.toString();
            
        } catch (Exception e) {
            log.error("Erro ao consultar detalhes da conta via IA: {}", e.getMessage(), e);
            return "Erro ao consultar detalhes da conta: " + e.getMessage();
        }
    }
}

