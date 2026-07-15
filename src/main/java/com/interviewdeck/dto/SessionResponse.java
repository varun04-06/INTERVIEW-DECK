package com.interviewdeck.dto;

import java.time.Instant;
import java.util.List;

public record SessionResponse(
        Long id,
        String role,
        Integer experience,
        String category,
        String difficulty,
        boolean hasResume,
        boolean hasJobDescription,
        Instant createdAt
) {}
