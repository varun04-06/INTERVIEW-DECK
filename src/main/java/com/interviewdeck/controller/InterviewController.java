package com.interviewdeck.controller;

import com.interviewdeck.dto.*;
import com.interviewdeck.model.User;
import com.interviewdeck.service.InterviewService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    // Multipart so the optional resume PDF can travel alongside the form
    // fields in a single request.
    @PostMapping(value = "/sessions", consumes = "multipart/form-data")
    public SessionResponse createSession(
            @AuthenticationPrincipal User user,
            @RequestParam String role,
            @RequestParam Integer experience,
            @RequestParam(defaultValue = "Technical") String category,
            @RequestParam(defaultValue = "Intermediate") String difficulty,
            @RequestParam(required = false) String jobDescription,
            @RequestParam(required = false) MultipartFile resume
    ) {
        SessionCreateRequest request = new SessionCreateRequest(role, experience, category, difficulty);
        return interviewService.createSession(user, request, resume, jobDescription);
    }

    @PostMapping("/sessions/{sessionId}/question")
    public QuestionResponse nextQuestion(@AuthenticationPrincipal User user, @PathVariable Long sessionId) {
        return interviewService.generateQuestion(user, sessionId);
    }

    @PostMapping("/qa/{qaId}/evaluate")
    public FeedbackResponse evaluate(
            @AuthenticationPrincipal User user, @PathVariable Long qaId, @Valid @RequestBody AnswerRequest request
    ) {
        return interviewService.evaluateAnswer(user, qaId, request);
    }
}
