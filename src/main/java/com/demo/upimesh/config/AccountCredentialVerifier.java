package com.demo.upimesh.config;

import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Resolves local demo credentials to one VPA; this is not production account authentication. */
@Component
@Profile("dev")
public final class AccountCredentialVerifier {
    private final Map<String, String> credentials;

    @Autowired
    public AccountCredentialVerifier(
            @org.springframework.beans.factory.annotation.Value("${upi.security.account-credentials:}")
            String configuredCredentials) {
        this.credentials = parse(configuredCredentials);
    }

    AccountCredentialVerifier(Map<String, String> credentials) {
        this.credentials = Collections.unmodifiableMap(new LinkedHashMap<>(credentials));
    }

    public boolean isConfigured() {
        return !credentials.isEmpty();
    }

    public Optional<String> authenticate(String suppliedToken) {
        if (suppliedToken == null || suppliedToken.isEmpty()) return Optional.empty();
        byte[] supplied = suppliedToken.getBytes(StandardCharsets.UTF_8);
        String match = null;
        for (Map.Entry<String, String> credential : credentials.entrySet()) {
            boolean equal = MessageDigest.isEqual(
                    credential.getKey().getBytes(StandardCharsets.UTF_8), supplied);
            if (equal) match = credential.getValue();
        }
        return Optional.ofNullable(match);
    }

    private static Map<String, String> parse(String raw) {
        if (raw == null || raw.isBlank()) return Map.of();
        try {
            var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, String> values = mapper.readValue(raw,
                    new com.fasterxml.jackson.core.type.TypeReference<>() { });
            if (values.isEmpty()) throw new IllegalArgumentException("Account credentials cannot be empty");
            for (Map.Entry<String, String> entry : values.entrySet()) {
                if (entry.getKey() == null || entry.getKey().getBytes(StandardCharsets.UTF_8).length < 32
                        || entry.getValue() == null || entry.getValue().isBlank()) {
                    throw new IllegalArgumentException("Each account token must be 32+ bytes and map to a VPA");
                }
            }
            return Collections.unmodifiableMap(new LinkedHashMap<>(values));
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new IllegalArgumentException("upi.security.account-credentials must be a JSON object of token-to-VPA entries", ex);
        }
    }
}
