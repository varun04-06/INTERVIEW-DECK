package com.interviewdeck.dto;

public record FeedbackResponse(
        Long qaId,
        Integer score,
        String strengths,
        String weaknesses,
        String improvements,
        String idealAnswer
) {}
