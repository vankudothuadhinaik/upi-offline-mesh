package com.demo.upimesh.controller;

import com.demo.upimesh.config.AccountApiKeyInterceptor;
import com.demo.upimesh.model.Account;
import com.demo.upimesh.model.AccountRepository;
import com.demo.upimesh.model.Transaction;
import com.demo.upimesh.model.TransactionRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Read-only account view for credentials explicitly mapped in the isolated dev profile. */
@RestController
@RequestMapping("/api/me")
@Profile("dev")
public class MeController {
    private final AccountRepository accounts;
    private final TransactionRepository transactions;

    public MeController(AccountRepository accounts, TransactionRepository transactions) {
        this.accounts = accounts;
        this.transactions = transactions;
    }

    @GetMapping("/account")
    public ResponseEntity<AccountSummary> account(HttpServletRequest request) {
        String vpa = authenticatedVpa(request);
        return accounts.findById(vpa)
                .map(account -> ResponseEntity.ok(new AccountSummary(
                        account.getVpa(), account.getHolderName(), account.getBalance())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionSummary>> transactions(HttpServletRequest request) {
        String vpa = authenticatedVpa(request);
        if (!accounts.existsById(vpa)) return ResponseEntity.notFound().build();
        List<TransactionSummary> result = transactions.findTop20BySenderVpaOrReceiverVpaOrderByIdDesc(vpa, vpa)
                .stream().map(tx -> toSummary(vpa, tx)).toList();
        return ResponseEntity.ok(result);
    }

    private static String authenticatedVpa(HttpServletRequest request) {
        return (String) request.getAttribute(AccountApiKeyInterceptor.AUTHENTICATED_VPA);
    }

    private static TransactionSummary toSummary(String ownerVpa, Transaction tx) {
        boolean sent = ownerVpa.equals(tx.getSenderVpa());
        return new TransactionSummary(tx.getId(), sent ? "SENT" : "RECEIVED",
                sent ? tx.getReceiverVpa() : tx.getSenderVpa(), tx.getAmount(), tx.getSignedAt(),
                tx.getSettledAt(), tx.getStatus());
    }

    public record AccountSummary(String vpa, String holderName, BigDecimal balance) { }
    public record TransactionSummary(long id, String direction, String counterpartyVpa, BigDecimal amount,
                                     Instant signedAt, Instant settledAt, Transaction.Status status) { }
}
