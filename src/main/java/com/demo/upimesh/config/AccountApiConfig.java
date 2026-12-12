package com.demo.upimesh.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@Profile("dev")
public class AccountApiConfig implements WebMvcConfigurer {
    private final AccountCredentialVerifier verifier;

    public AccountApiConfig(AccountCredentialVerifier verifier) {
        this.verifier = verifier;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AccountApiKeyInterceptor(verifier)).addPathPatterns("/api/me/**");
    }
}
