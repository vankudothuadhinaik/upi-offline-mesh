package com.demo.upimesh;

import com.demo.upimesh.config.AccountApiKeyInterceptor;
import com.demo.upimesh.config.AccountCredentialVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class AccountApiKeyInterceptorTest {
    private static final String TOKEN = "alice-demo-token-32-bytes-minimum";

    @Test
    void rejectsWhenNoAccountCredentialsAreConfigured() throws Exception {
        var response = new MockHttpServletResponse();
        boolean accepted = new AccountApiKeyInterceptor(new AccountCredentialVerifier("")).preHandle(
                new MockHttpServletRequest("GET", "/api/me/account"), response, new Object());
        assertFalse(accepted);
        assertEquals(503, response.getStatus());
    }

    @Test
    void rejectsMissingAndInvalidTokens() throws Exception {
        var interceptor = new AccountApiKeyInterceptor(new AccountCredentialVerifier(
                "{\"" + TOKEN + "\":\"alice@demo\"}"));
        var missingResponse = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(new MockHttpServletRequest("GET", "/api/me/account"),
                missingResponse, new Object()));
        assertEquals(401, missingResponse.getStatus());

        var invalidRequest = new MockHttpServletRequest("GET", "/api/me/account");
        invalidRequest.addHeader("X-Demo-Account-Token", "wrong-token-value");
        var invalidResponse = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(invalidRequest, invalidResponse, new Object()));
        assertEquals(401, invalidResponse.getStatus());
    }

    @Test
    void allowsOnlyGetAndSetsTheMappedVpa() throws Exception {
        var interceptor = new AccountApiKeyInterceptor(new AccountCredentialVerifier(
                "{\"" + TOKEN + "\":\"alice@demo\"}"));
        var post = new MockHttpServletRequest("POST", "/api/me/account");
        post.addHeader("X-Demo-Account-Token", TOKEN);
        var postResponse = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(post, postResponse, new Object()));
        assertEquals(405, postResponse.getStatus());

        var get = new MockHttpServletRequest("GET", "/api/me/account");
        get.addHeader("X-Demo-Account-Token", TOKEN);
        assertTrue(interceptor.preHandle(get, new MockHttpServletResponse(), new Object()));
        assertEquals("alice@demo", get.getAttribute(AccountApiKeyInterceptor.AUTHENTICATED_VPA));
    }
}
