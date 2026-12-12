package com.demo.upimesh;

import com.demo.upimesh.config.AccountCredentialVerifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountCredentialVerifierTest {
    private static final String ALICE_TOKEN = "alice-demo-token-32-bytes-minimum";
    private static final String BOB_TOKEN = "bob-demo-token-is-also-32-bytes-long";

    @Test
    void mapsConfiguredTokensToExactlyOneVpa() {
        var verifier = new AccountCredentialVerifier("{\"" + ALICE_TOKEN + "\":\"alice@demo\",\""
                + BOB_TOKEN + "\":\"bob@demo\"}");

        assertEquals("alice@demo", verifier.authenticate(ALICE_TOKEN).orElseThrow());
        assertEquals("bob@demo", verifier.authenticate(BOB_TOKEN).orElseThrow());
        assertTrue(verifier.authenticate("unknown-token-that-is-not-configured").isEmpty());
        assertTrue(verifier.authenticate(null).isEmpty());
    }

    @Test
    void rejectsShortConfiguredTokensAndMalformedConfiguration() {
        assertThrows(IllegalArgumentException.class,
                () -> new AccountCredentialVerifier("{\"short\":\"alice@demo\"}"));
        assertThrows(IllegalArgumentException.class,
                () -> new AccountCredentialVerifier("not-json"));
    }
}
