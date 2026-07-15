package com.interviewdeck.dto;

import java.time.Instant;

public record SessionSummaryResponse(
        Long id,
        String role,
        Integer experience,
        String category,
        String difficulty,
        Instant createdAt,
        int questionCount,
        Double averageScore
) {}
