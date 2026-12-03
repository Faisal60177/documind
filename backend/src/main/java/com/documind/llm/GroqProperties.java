package com.documind.llm;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.groq")
public record GroqProperties(
        String apiKey,
        @NotBlank String baseUrl,
        @NotBlank String model,
        String reasoningEffort,
        @Positive int maxTokens) {}
