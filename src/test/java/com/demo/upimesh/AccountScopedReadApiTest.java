package com.demo.upimesh;

import com.demo.upimesh.model.AccountRepository;
import com.demo.upimesh.model.Transaction;
import com.demo.upimesh.model.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:account-scoped-api;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "upi.security.account-credentials={\"alice-demo-token-32-bytes-minimum\":\"alice@demo\",\"bob-demo-token-is-also-32-bytes-long\":\"bob@demo\"}"
})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class AccountScopedReadApiTest {
    private static final String ALICE_TOKEN = "alice-demo-token-32-bytes-minimum";
    @Autowired private MockMvc mvc;
    @Autowired private AccountRepository accounts;
    @Autowired private TransactionRepository transactions;

    @BeforeEach
    void seedTransactions() {
        transactions.deleteAll();
        transactions.save(tx("alice@demo", "bob@demo", "12.50", "alice-private-nonce"));
        transactions.save(tx("carol@demo", "dave@demo", "4.00", "unrelated-private-nonce"));
    }

    @Test
    void accountCredentialReadsOnlyItsSafeAccountSummary() throws Exception {
        mvc.perform(get("/api/me/account").header("X-Demo-Account-Token", ALICE_TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.vpa").value("alice@demo"))
                .andExpect(jsonPath("$.balance").value(5000.0))
                .andExpect(jsonPath("$.publicKeyBase64").doesNotExist())
                .andExpect(jsonPath("$.version").doesNotExist());
    }

    @Test
    void accountCredentialReadsOnlyTransactionsInvolvingItsVpaAndOmitsSecrets() throws Exception {
        mvc.perform(get("/api/me/transactions").header("X-Demo-Account-Token", ALICE_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].counterpartyVpa").value("bob@demo"))
                .andExpect(jsonPath("$[0].direction").value("SENT"))
                .andExpect(jsonPath("$[1]").doesNotExist())
                .andExpect(jsonPath("$[0].nonce").doesNotExist())
                .andExpect(jsonPath("$[0].packetHash").doesNotExist())
                .andExpect(jsonPath("$[0].bridgeNodeId").doesNotExist());
    }

    @Test
    void operatorCredentialDoesNotAuthenticateAsAnAccount() throws Exception {
        mvc.perform(get("/api/me/account").header("X-Demo-Operator-Key",
                        "local-demo-only-change-this-token-32-chars"))
                .andExpect(status().isUnauthorized());
    }

    private static Transaction tx(String sender, String receiver, String amount, String nonce) {
        Transaction tx = new Transaction();
        tx.setPacketHash((sender.startsWith("alice") ? "a" : "b").repeat(64));
        tx.setNonce(nonce);
        tx.setSenderVpa(sender);
        tx.setReceiverVpa(receiver);
        tx.setAmount(new BigDecimal(amount));
        tx.setSignedAt(Instant.parse("2026-01-01T00:00:00Z"));
        tx.setSettledAt(Instant.parse("2026-01-01T00:00:01Z"));
        tx.setBridgeNodeId("bridge-1");
        tx.setHopCount(1);
        tx.setStatus(Transaction.Status.SETTLED);
        return tx;
    }
}
