package com.interviewdeck.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record SessionCreateRequest(
        @NotBlank String role,
        @NotNull @PositiveOrZero Integer experience,
        String category,
        String difficulty
) {}
