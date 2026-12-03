package com.documind.chat;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.chat")
public record ChatProperties(
        @Positive int historyMessages,
        @Positive int titleLength,
        @Positive int followUpMaxLength,
        @NotNull Duration streamTimeout) {}
