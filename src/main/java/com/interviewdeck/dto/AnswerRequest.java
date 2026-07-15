package com.interviewdeck.dto;

import jakarta.validation.constraints.NotBlank;

public record AnswerRequest(@NotBlank String answer) {}
