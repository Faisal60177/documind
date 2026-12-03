package com.documind.rag;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.rag")
public record RagProperties(
        @Positive @Max(20) int topK,
        @Positive @Max(20) int fallbackTopK,
        @Positive int snippetLength) {}
