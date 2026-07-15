package com.interviewdeck.dto;

import java.time.Instant;
import java.util.List;

public record SessionDetailResponse(
        Long id,
        String role,
        Integer experience,
        String category,
        String difficulty,
        Instant createdAt,
        List<QAPairResponse> qaPairs
) {}
