package com.interviewdeck.dto;

import java.time.Instant;

public record QAPairResponse(
        Long id,
        String question,
        String answer,
        Integer score,
        String strengths,
        String weaknesses,
        String improvements,
        String idealAnswer,
        Instant createdAt
) {}
