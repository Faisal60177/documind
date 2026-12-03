package com.documind.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameRequest(
        @NotBlank(message = "The title cannot be empty")
        @Size(max = 200, message = "The title must be at most 200 characters")
        String title) {}
