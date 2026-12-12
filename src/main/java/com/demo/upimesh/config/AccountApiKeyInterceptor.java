package com.demo.upimesh.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Applies read-only, VPA-scoped demo credentials to /api/me routes. */
public final class AccountApiKeyInterceptor implements HandlerInterceptor {
    public static final String AUTHENTICATED_VPA = AccountApiKeyInterceptor.class.getName() + ".vpa";
    private final AccountCredentialVerifier verifier;

    public AccountApiKeyInterceptor(AccountCredentialVerifier verifier) {
        this.verifier = verifier;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (!"GET".equals(request.getMethod())) {
            writeError(response, HttpServletResponse.SC_METHOD_NOT_ALLOWED, "Account demo access is read-only");
            return false;
        }
        if (!verifier.isConfigured()) {
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Account demo credentials are not configured");
            return false;
        }
        Optional<String> vpa = verifier.authenticate(request.getHeader("X-Demo-Account-Token"));
        if (vpa.isEmpty()) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "Missing or invalid account token");
            return false;
        }
        request.setAttribute(AUTHENTICATED_VPA, vpa.get());
        return true;
    }

    private static void writeError(HttpServletResponse response, int status, String detail) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"detail\":\"" + detail + "\"}");
    }
}
